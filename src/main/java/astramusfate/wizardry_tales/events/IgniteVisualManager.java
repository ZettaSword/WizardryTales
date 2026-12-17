package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.blocks.BlockChantFire;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.packets.PacketChantVisual;
import net.minecraft.entity.Entity;
import net.minecraft.network.play.server.SPacketChunkData;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Tracks successful Chanting Ignite targets while preserving fire damage, spread, and extinguishing. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public final class IgniteVisualManager {
    private static final int CLIENT_LEASE_TICKS = 120;
    private static final int RESEND_TICKS = 40;
    private static final int FADE_TICKS = 8;
    private static final int LIGHT_REFRESHES_PER_TICK = 128;
    private static final Map<World, WorldFlames> FLAMES = new WeakHashMap<>();

    private IgniteVisualManager() { }

    public static void igniteEntity(Entity entity, int durationTicks, int potency) {
        igniteEntity(entity, durationTicks, potency, true);
    }

    public static void igniteEntity(Entity entity, int durationTicks, int potency, boolean playCue) {
        if (entity == null || entity.world == null || entity.world.isRemote || !enabled()) return;
        WorldFlames flames = state(entity.world);
        long now = entity.world.getTotalWorldTime();
        int lifetime = Math.max(1, Math.min(12000, durationTicks));
        FlameState existing = flames.entities.get(entity.getEntityId());
        if (existing == null) {
            trim(entity.world, flames);
            if (flames.entities.size() + flames.blocks.size() >= maximum()) return;
            existing = new FlameState(Math.min(10, Math.max(1, potency)), now + lifetime, now);
            flames.entities.put(entity.getEntityId(), existing);
        } else {
            existing.expiration = Math.max(existing.expiration, now + lifetime);
            existing.potency = Math.max(existing.potency, Math.min(10, Math.max(1, potency)));
            existing.lastSent = now;
        }
        if (playCue) playIgnitionSound(entity.world, entity.getPosition());
        sendEntity(entity, "ignite", Math.min(CLIENT_LEASE_TICKS, (int) (existing.expiration - now)),
                existing.potency, false);
    }

    public static void igniteBlock(World world, BlockPos pos, int potency) {
        igniteBlock(world, pos, potency, true);
    }

    public static void igniteBlock(World world, BlockPos pos, int potency, boolean playCue) {
        if (world == null || pos == null || world.isRemote || !enabled() || !world.isBlockLoaded(pos)
                || !BlockChantFire.isChantFire(world.getBlockState(pos))) return;
        WorldFlames flames = state(world);
        long now = world.getTotalWorldTime();
        FlameState existing = flames.blocks.get(pos);
        if (existing == null) {
            trim(world, flames);
            if (flames.entities.size() + flames.blocks.size() >= maximum()) {
                fallBackToVisibleFire(world, pos);
                return;
            }
            existing = new FlameState(Math.min(10, Math.max(1, potency)), Long.MAX_VALUE, now);
            flames.blocks.put(pos.toImmutable(), existing);
        } else {
            existing.potency = Math.max(existing.potency, Math.min(10, Math.max(1, potency)));
            existing.lastSent = now;
        }
        if (playCue) playIgnitionSound(world, pos);
        sendBlock(world, pos, "ignite", CLIENT_LEASE_TICKS, existing.potency, false);
    }

    /** Rebuilds the client visual for persistent custom fire after a server restart. */
    public static void ensureBlockVisual(World world, BlockPos pos, int potency) {
        if (world == null || pos == null || world.isRemote || !enabled() || !world.isBlockLoaded(pos)
                || !BlockChantFire.isChantFire(world.getBlockState(pos))) return;
        WorldFlames flames = state(world);
        if (flames.blocks.containsKey(pos)) return;
        trim(world, flames);
        if (flames.entities.size() + flames.blocks.size() >= maximum()) {
            fallBackToVisibleFire(world, pos);
            return;
        }
        long now = world.getTotalWorldTime();
        FlameState fresh = new FlameState(Math.min(10, Math.max(1, potency)), Long.MAX_VALUE, now);
        flames.blocks.put(pos.toImmutable(), fresh);
        sendBlock(world, pos, "ignite", CLIENT_LEASE_TICKS, fresh.potency, false);
    }

    /**
     * Queues a block-light recomputation after a custom fire source is
     * removed. Minecraft's normal state-change check cannot update lighting
     * when the required neighboring chunks are not loaded, so retry later
     * without forcing any chunks to load.
     */
    public static void requestBlockLightRefresh(World world, BlockPos pos) {
        if (world == null || pos == null || world.isRemote) return;
        BlockPos immutable = pos.toImmutable();
        WorldFlames flames = state(world);
        if (flames.queuedLightPositions.add(immutable)) {
            flames.pendingLightRefreshes.addLast(immutable);
            recordLightSections(flames, immutable);
        }
    }

    @SubscribeEvent
    public static void tickWorld(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world == null || event.world.isRemote) return;
        World world = event.world;
        WorldFlames flames;
        synchronized (FLAMES) { flames = FLAMES.get(world); }
        if (flames == null) return;
        long now = world.getTotalWorldTime();

        Iterator<Map.Entry<Integer, FlameState>> entities = flames.entities.entrySet().iterator();
        while (entities.hasNext()) {
            Map.Entry<Integer, FlameState> entry = entities.next();
            FlameState state = entry.getValue();
            Entity entity = world.getEntityByID(entry.getKey());
            if (entity == null || entity.isDead || !entity.isBurning() || now >= state.expiration) {
                if (entity != null) sendFade(entity, state.potency);
                entities.remove();
            } else if (now - state.lastSent >= RESEND_TICKS) {
                state.lastSent = now;
                sendEntity(entity, "ignite", (int) Math.min(CLIENT_LEASE_TICKS, state.expiration - now),
                        state.potency, false);
            }
        }

        Iterator<Map.Entry<BlockPos, FlameState>> blocks = flames.blocks.entrySet().iterator();
        while (blocks.hasNext()) {
            Map.Entry<BlockPos, FlameState> entry = blocks.next();
            BlockPos pos = entry.getKey();
            FlameState state = entry.getValue();
            if (world.isBlockLoaded(pos) && !BlockChantFire.isChantFire(world.getBlockState(pos))) {
                sendFade(world, pos, state.potency);
                requestBlockLightRefresh(world, pos);
                blocks.remove();
            } else if (world.isBlockLoaded(pos) && now - state.lastSent >= RESEND_TICKS) {
                state.lastSent = now;
                sendBlock(world, pos, "ignite", CLIENT_LEASE_TICKS, state.potency, false);
            }
        }

        processPendingLightRefreshes(world, flames);

        if (flames.entities.isEmpty() && flames.blocks.isEmpty() && flames.pendingLightRefreshes.isEmpty()
                && flames.pendingLightChunkMasks.isEmpty()) {
            synchronized (FLAMES) { FLAMES.remove(world); }
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld() != null && !event.getWorld().isRemote) {
            synchronized (FLAMES) { FLAMES.remove(event.getWorld()); }
        }
    }

    public static boolean customFlamesEnabled() {
        return Tales.chanting.chantVisualsEnabled && Tales.chanting.igniteFlameVisualsEnabled;
    }

    private static boolean enabled() {
        // The animated flame is the persistent visual for Chanting fire, not a
        // decorative activation particle. `off fx` may silence its cue, but it
        // must never leave an invisible custom fire block in the world.
        return customFlamesEnabled();
    }

    private static WorldFlames state(World world) {
        synchronized (FLAMES) {
            WorldFlames state = FLAMES.get(world);
            if (state == null) { state = new WorldFlames(); FLAMES.put(world, state); }
            return state;
        }
    }

    private static void trim(World world, WorldFlames flames) {
        while (flames.entities.size() + flames.blocks.size() >= maximum() && !flames.entities.isEmpty()) {
            Iterator<Map.Entry<Integer, FlameState>> iterator = flames.entities.entrySet().iterator();
            Map.Entry<Integer, FlameState> oldest = iterator.next();
            iterator.remove();
            Entity entity = world.getEntityByID(oldest.getKey());
            if (entity != null) sendEntity(entity, "ignite", 1, oldest.getValue().potency, true);
        }
    }

    private static int maximum() {
        // Existing configs may still contain the old default (256). Reserve
        // enough entries for a maximum-sized single Zone before applying any
        // user-configured higher cap.
        return Math.max(8192, Math.min(32768, Tales.chanting.igniteFlameMaximumActive));
    }

    private static void fallBackToVisibleFire(World world, BlockPos pos) {
        if (world == null || pos == null || world.isRemote || !world.isBlockLoaded(pos)
                || !BlockChantFire.isChantFire(world.getBlockState(pos))) return;
        world.setBlockState(pos, Blocks.FIRE.getDefaultState(), 3);
        astramusfate.wizardry_tales.chanting.SecondVoiceWorldRules.releasePersistentFire(world, pos);
    }

    private static void processPendingLightRefreshes(World world, WorldFlames flames) {
        int attempts = Math.min(LIGHT_REFRESHES_PER_TICK, flames.pendingLightRefreshes.size());
        for (int i = 0; i < attempts; i++) {
            BlockPos pos = flames.pendingLightRefreshes.pollFirst();
            if (pos == null) return;
            if (!world.isBlockLoaded(pos) || !world.isAreaLoaded(pos, 16, false)) {
                // Keep it queued. The next loaded-area tick can safely perform
                // the relight; this never loads adjacent chunks itself.
                flames.pendingLightRefreshes.addLast(pos);
                continue;
            }
            world.checkLight(pos);
            flames.queuedLightPositions.remove(pos);
        }
        if (flames.pendingLightRefreshes.isEmpty() && !flames.pendingLightChunkMasks.isEmpty()) {
            synchronizeRecalculatedLight(world, flames);
        }
    }

    /** Records the chunk sections reached by a removed light source (15-block falloff). */
    private static void recordLightSections(WorldFlames flames, BlockPos source) {
        int minChunkX = (source.getX() - 15) >> 4;
        int maxChunkX = (source.getX() + 15) >> 4;
        int minChunkZ = (source.getZ() - 15) >> 4;
        int maxChunkZ = (source.getZ() + 15) >> 4;
        int minSection = Math.max(0, source.getY() - 15) >> 4;
        int maxSection = Math.min(255, source.getY() + 15) >> 4;
        int sectionMask = 0;
        for (int section = minSection; section <= maxSection; section++) sectionMask |= 1 << section;
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                long key = chunkKey(chunkX, chunkZ);
                Integer previous = flames.pendingLightChunkMasks.get(key);
                flames.pendingLightChunkMasks.put(key, previous == null ? sectionMask : previous | sectionMask);
            }
        }
    }

    /**
     * The server relight alone can leave clients with cached block-light
     * values after a dense Zone extinguish. Once the affected sources have
     * been recalculated, resend only the touched chunk sections so clients
     * receive the authoritative light nibble data. No chunks are loaded here.
     */
    private static void synchronizeRecalculatedLight(World world, WorldFlames flames) {
        if (!(world instanceof WorldServer)) {
            flames.pendingLightChunkMasks.clear();
            return;
        }
        WorldServer server = (WorldServer) world;
        for (Map.Entry<Long, Integer> entry : flames.pendingLightChunkMasks.entrySet()) {
            int chunkX = (int) (entry.getKey() >> 32);
            int chunkZ = (int) (long) entry.getKey();
            Chunk chunk = server.getChunkProvider().getLoadedChunk(chunkX, chunkZ);
            if (chunk == null) continue;
            PlayerChunkMapEntry watchers = server.getPlayerChunkMap().getEntry(chunkX, chunkZ);
            if (watchers != null) {
                watchers.sendPacket(new SPacketChunkData(chunk, entry.getValue()));
            }
        }
        flames.pendingLightChunkMasks.clear();
    }

    private static long chunkKey(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }

    private static void playIgnitionSound(World world, BlockPos pos) {
        if (world == null || pos == null || !(world instanceof WorldServer)) return;
        WorldFlames flames = state(world);
        long now = world.getTotalWorldTime();
        if (now - flames.lastSound < 4L) return;
        flames.lastSound = now;
        world.playSound(null, pos, SoundEvents.ITEM_FLINTANDSTEEL_USE, SoundCategory.BLOCKS,
                0.45F, 0.92F + world.rand.nextFloat() * 0.16F);
    }

    private static void sendEntity(Entity entity, String id, int duration, int potency, boolean removed) {
        if (entity == null || !(entity.world instanceof WorldServer)) return;
        send(entity.world, new PacketChantVisual(entity.world.provider.getDimension(), id, entity.getEntityId(),
                false, entity.posX, entity.posY, entity.posZ, Math.max(1, duration), potency, removed),
                entity.posX, entity.posY, entity.posZ);
    }

    private static void sendBlock(World world, BlockPos pos, String id, int duration, int potency, boolean removed) {
        if (world == null || pos == null || !(world instanceof WorldServer)) return;
        send(world, new PacketChantVisual(world.provider.getDimension(), id, -1, true,
                        pos.getX(), pos.getY(), pos.getZ(), Math.max(1, duration), potency, removed),
                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
    }

    private static void send(World world, PacketChantVisual packet, double x, double y, double z) {
        double radius = Math.max(8.0D, Math.min(128.0D, Tales.chanting.chantVisualRenderDistance));
        PacketMagic.net.sendToAllAround(packet,
                new NetworkRegistry.TargetPoint(world.provider.getDimension(), x, y, z, radius));
    }

    private static void sendFade(Entity entity, int potency) {
        if (entity == null || entity.world == null) return;
        sendEntity(entity, "ignite", 1, potency, true);
        sendEntity(entity, "ignite_fade", FADE_TICKS, potency, false);
    }

    private static void sendFade(World world, BlockPos pos, int potency) {
        sendBlock(world, pos, "ignite", 1, potency, true);
        sendBlock(world, pos, "ignite_fade", FADE_TICKS, potency, false);
    }

    private static final class WorldFlames {
        final Map<Integer, FlameState> entities = new HashMap<>();
        final Map<BlockPos, FlameState> blocks = new HashMap<>();
        final java.util.ArrayDeque<BlockPos> pendingLightRefreshes = new java.util.ArrayDeque<>();
        final Set<BlockPos> queuedLightPositions = new HashSet<>();
        final Map<Long, Integer> pendingLightChunkMasks = new HashMap<>();
        long lastSound = Long.MIN_VALUE / 2L;
    }

    private static final class FlameState {
        int potency;
        long expiration;
        long lastSent;
        FlameState(int potency, long expiration, long lastSent) {
            this.potency = potency; this.expiration = expiration; this.lastSent = lastSent;
        }
    }
}
