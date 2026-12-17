package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.blocks.BlockChantFire;
import astramusfate.wizardry_tales.data.ExplosionRepairData;
import astramusfate.wizardry_tales.data.FrostCoatingData;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.packets.PacketFrostCoating;
import astramusfate.wizardry_tales.data.chanting.SpellParams;
import astramusfate.wizardry_tales.events.RacialMechanics;
import astramusfate.wizardry_tales.suppression.AntiMagicFieldRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.ChunkWatchEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/** Server-owned frost state, block-change cleanup, expiry and bounded network updates. */
public final class FrostCoatingManager {
    private static final int NETWORK_BATCH_SIZE = 256;
    private static final Map<World, Map<Long, LinkedHashMap<Long, PacketFrostCoating.Entry>>> PENDING
            = new WeakHashMap<>();
    private static final Map<World, LinkedHashMap<Long, Long>> VALIDATE_NEXT_TICK = new WeakHashMap<>();
    private static final Map<World, List<BlockPos>> PARTICLES = new WeakHashMap<>();
    private static final Map<World, Long> LAST_SOUND_TICK = new WeakHashMap<>();
    private static final Map<World, Map<UUID, Set<Long>>> WATCHING_CHUNKS = new WeakHashMap<>();
    private static final Map<World, List<PendingChunkSnapshot>> PENDING_SNAPSHOTS = new WeakHashMap<>();

    public static boolean isLiquidTarget(World world, BlockPos pos) {
        return world != null && pos != null && world.isBlockLoaded(pos)
                && (world.getBlockState(pos).getMaterial() == Material.WATER
                || world.getBlockState(pos).getMaterial() == Material.LAVA);
    }

    /** Returns true for existing water/lava Freeze behavior or a valid solid frost target. */
    public static boolean isEligibleFreezeTarget(World world, BlockPos pos) {
        if (world == null || world.isRemote || pos == null || !world.isBlockLoaded(pos)
                || AntiMagicFieldRegistry.blocksChanting(world, pos)) return false;
        if (isLiquidTarget(world, pos)) return true;
        return canApply(world, pos);
    }

    public static boolean isEligibleFreezeTarget(World world, BlockPos pos, EntityLivingBase caster) {
        if (!isEligibleFreezeTarget(world, pos)) return false;
        if (!(caster instanceof EntityPlayer) || world == null || world.isRemote) return true;
        EntityPlayer player = (EntityPlayer) caster;
        return ChantBlockPermissions.canTargetBlock(player, world, pos);
    }

    public static boolean canApply(World world, BlockPos pos) {
        if (!Tales.chanting.frostCoatingEnabled || world == null || world.isRemote
                || pos == null || !world.isBlockLoaded(pos)) return false;
        if (AntiMagicFieldRegistry.blocksChanting(world, pos)) return false;
        Block block = world.getBlockState(pos).getBlock();
        if (!isCompatibleBlock(world, pos, block)) return false;
        FrostCoatingData data = FrostCoatingData.get(world);
        return data.get(pos) != null || data.size() < Math.max(100, Tales.chanting.frostMaximumActiveRecords);
    }

    public static boolean isCompatibleBlock(World world, BlockPos pos, Block block) {
        if (block == null || block == Blocks.AIR || block == Blocks.FIRE || block instanceof BlockChantFire
                || block == Blocks.FLOWING_LAVA
                || block == Blocks.FLOWING_WATER || block == Blocks.WEB || block == Blocks.PORTAL
                || block == Blocks.END_PORTAL || block == Blocks.END_GATEWAY) return false;
        Material material = world.getBlockState(pos).getMaterial();
        if (material == Material.AIR || material.isLiquid()) return false;
        ResourceLocation id = block.getRegistryName();
        if (id == null) return false;
        String normalized = id.toString().toLowerCase(Locale.ROOT);
        String[] blacklist = Tales.chanting.frostBlockBlacklist;
        if (blacklist != null) {
            for (String raw : blacklist) {
                if (raw != null && normalized.equals(raw.trim().toLowerCase(Locale.ROOT))) return false;
            }
        }
        return true;
    }

    public static FrostCoatingData.Record apply(World world, BlockPos pos, float potency,
                                                int durationTicks, boolean effects) {
        return apply(world, pos, potency, durationTicks, effects, false);
    }

    /** Refreshes a Beam coating without replaying the initial frost burst on every interval. */
    public static FrostCoatingData.Record applyBeam(World world, BlockPos pos, float potency,
                                                    int durationTicks, boolean effects) {
        return apply(world, pos, potency, durationTicks, effects, true);
    }

    private static FrostCoatingData.Record apply(World world, BlockPos pos, float potency,
                                                 int durationTicks, boolean effects, boolean sustained) {
        if (!canApply(world, pos)) return null;
        FrostCoatingData data = FrostCoatingData.get(world);
        ResourceLocation id = world.getBlockState(pos).getBlock().getRegistryName();
        if (id == null) return null;
        long now = world.getTotalWorldTime();
        FrostCoatingData.Record existing = data.get(pos);
        if (existing != null && (existing.expiresAt <= now || !id.toString().equals(existing.blockId))) {
            data.remove(pos);
            queueRemoval(world, pos);
            existing = null;
        }
        boolean firstApplication = existing == null;
        long appliedAt = sustained && existing != null ? existing.appliedAt : now;
        boolean recordEffects = sustained && existing != null ? existing.effects : effects;
        FrostCoatingData.Record record = data.put(pos, id.toString(), Math.max(1.0F, potency), appliedAt,
                now + Math.max(1, durationTicks), world.provider.getDimension(), recordEffects,
                Math.max(100, Tales.chanting.frostMaximumActiveRecords));
        if (record == null) return null;
        queueUpdate(world, pos, record);
        if (effects && (firstApplication || !sustained)) queueApplyEffects(world, pos);
        return record;
    }

    public static FrostCoatingData.Record getActive(World world, BlockPos pos) {
        if (world == null || world.isRemote || pos == null || !world.isBlockLoaded(pos)) return null;
        FrostCoatingData data = FrostCoatingData.get(world);
        FrostCoatingData.Record record = data.get(pos);
        if (record == null) return null;
        if (record.expiresAt <= world.getTotalWorldTime() || !matchesBlock(world, pos, record)) {
            if (data.remove(pos)) queueRemoval(world, pos);
            return null;
        }
        return record;
    }

    public static boolean remove(World world, BlockPos pos) {
        if (world == null || world.isRemote || pos == null) return false;
        boolean removed = FrostCoatingData.get(world).remove(pos);
        if (removed) queueRemoval(world, pos);
        return removed;
    }

    public static double hardnessReduction(float potency) {
        double perLevel = Math.max(0.0D, Tales.chanting.frostHardnessReductionPerPotency);
        double maximum = Math.max(0.0D, Math.min(0.90D, Tales.chanting.frostMaximumHardnessReduction));
        return Math.min(maximum, Math.max(0.0D, potency) * perLevel);
    }

    public static double miningSpeedMultiplier(float potency) {
        return 1.0D / (1.0D - hardnessReduction(potency));
    }

    /** Returns the current blast-resistance reduction for a live frost record, or zero. */
    public static double blastResistanceReduction(World world, BlockPos pos) {
        if (!Tales.chanting.frostCoatingEnabled) return 0.0D;
        FrostCoatingData.Record record = getActive(world, pos);
        if (record == null) return 0.0D;
        double perLevel = Math.max(0.0D, Tales.chanting.frostBlastResistanceReductionPerPotency);
        double maximum = Math.max(0.0D,
                Math.min(0.90D, Tales.chanting.frostMaximumBlastResistanceReduction));
        return Math.min(maximum, Math.max(0.0D, record.potency) * perLevel);
    }

    public static float visualIntensity(float potency) {
        double max = Math.max(0.0D, Math.min(1.0D, Tales.chanting.frostMaximumVisualIntensity));
        // Keep the first potency level clearly visible through the particle
        // atlas' own alpha while leaving transparent parts of the frost art
        // open so the original block texture remains recognizable.
        double intensity = 0.48D + Math.max(0.0D, potency - 1.0D) * 0.07D;
        return (float) Math.max(0.0D, Math.min(max, intensity));
    }

    public static int countEligibleFreezeTargets(SpellParams spell) {
        if (spell == null || spell.world == null || spell.castingTargeting != 1) return 0;
        int maximum = Math.max(1, Math.min(32768, Tales.chanting.frostMaximumBlocksPerCast));
        int count = 0;
        if (spell.targetedBlocks != null) {
            FrostCoatingData data = !spell.world.isRemote && Tales.chanting.frostCoatingEnabled
                    ? FrostCoatingData.get(spell.world) : null;
            int recordLimit = Math.max(100, Tales.chanting.frostMaximumActiveRecords);
            int availableNewRecords = data == null ? Integer.MAX_VALUE : Math.max(0, recordLimit - data.size());
            java.util.HashSet<Long> visited = new java.util.HashSet<>();
            for (BlockPos pos : spell.targetedBlocks) {
                if (pos == null || !visited.add(pos.toLong())
                        || !isEligibleFreezeTarget(spell.world, pos, spell.playerCaster)) continue;
                boolean liquid = isLiquidTarget(spell.world, pos);
                FrostCoatingData.Record existing = data == null ? null : data.get(pos);
                if (!liquid && existing == null) {
                    if (availableNewRecords <= 0) continue;
                    availableNewRecords--;
                }
                if (++count >= maximum) break;
            }
        } else if (spell.ray != null && spell.ray.typeOfHit == net.minecraft.util.math.RayTraceResult.Type.BLOCK
                && isEligibleFreezeTarget(spell.world, spell.ray.getBlockPos())) {
            count = 1;
        }
        return count;
    }

    public static float resolvePotency(SpellParams spell, net.minecraft.entity.EntityLivingBase caster) {
        if (spell == null) return 1.0F;
        float resolved = spell.potency.num();
        float raw = Float.NaN;
        List<String> words = spell.originalWords;
        if (words != null) {
            for (int i = 0; i + 1 < words.size(); i++) {
                String parameter = words.get(i);
                if (!("power".equalsIgnoreCase(parameter) || "potency".equalsIgnoreCase(parameter)
                        || "damage".equalsIgnoreCase(parameter))) continue;
                try { raw = Float.parseFloat(words.get(i + 1)); }
                catch (NumberFormatException ignored) { }
            }
        }
        if (!Float.isNaN(raw) && raw >= 1.0F) {
            resolved = raw;
            if (caster instanceof net.minecraft.entity.player.EntityPlayer
                    && Tales.chanting.skillTreeEnabled) {
                resolved *= ChantSkillTree.getChantPotencyMultiplier((net.minecraft.entity.player.EntityPlayer) caster);
            }
            resolved *= Math.max(0.1F, spell.racialPotencyFactor);
        }
        return Math.max(1.0F, resolved);
    }

    public static int resolveDurationTicks(SpellParams spell) {
        float seconds = spell != null && spell.durationSpecified
                ? spell.duration.num() : Tales.chanting.frostDefaultDurationSeconds;
        seconds = Math.max(1.0F, Math.min(3600.0F, seconds));
        return Math.max(1, Math.round(seconds * 20.0F));
    }

    private static boolean matchesBlock(World world, BlockPos pos, FrostCoatingData.Record record) {
        ResourceLocation current = world.getBlockState(pos).getBlock().getRegistryName();
        return current != null && current.toString().equals(record.blockId);
    }

    private static void queueApplyEffects(World world, BlockPos pos) {
        synchronized (PARTICLES) {
            PARTICLES.computeIfAbsent(world, ignored -> new ArrayList<BlockPos>()).add(pos.toImmutable());
        }
        long now = world.getTotalWorldTime();
        Long lastSound = LAST_SOUND_TICK.get(world);
        if (lastSound == null || lastSound != now) {
            world.playSound(null, pos, SoundEvents.BLOCK_GLASS_PLACE, SoundCategory.PLAYERS, 0.35F, 1.6F);
            LAST_SOUND_TICK.put(world, now);
        }
    }

    private static void queueUpdate(World world, BlockPos pos, FrostCoatingData.Record record) {
        float reduction = (float) hardnessReduction(record.potency);
        PacketFrostCoating.Entry entry = new PacketFrostCoating.Entry(pos, false, record.blockId,
                record.potency, record.appliedAt, record.expiresAt, reduction, visualIntensity(record.potency),
                record.effects);
        queueDelta(world, pos, entry);
    }

    private static void queueRemoval(World world, BlockPos pos) {
        ResourceLocation currentId = world != null && pos != null && world.isBlockLoaded(pos)
                ? world.getBlockState(pos).getBlock().getRegistryName() : null;
        queueDelta(world, pos, PacketFrostCoating.Entry.removed(pos,
                currentId == null ? "minecraft:air" : currentId.toString()));
    }

    private static void queueDelta(World world, BlockPos pos, PacketFrostCoating.Entry entry) {
        long chunk = chunkKey(pos.getX() >> 4, pos.getZ() >> 4);
        synchronized (PENDING) {
            PENDING.computeIfAbsent(world, ignored -> new LinkedHashMap<Long, LinkedHashMap<Long, PacketFrostCoating.Entry>>())
                    .computeIfAbsent(chunk, ignored -> new LinkedHashMap<Long, PacketFrostCoating.Entry>())
                    .put(pos.toLong(), entry);
        }
    }

    private static void queueValidation(World world, BlockPos pos) {
        if (world == null || world.isRemote || pos == null) return;
        synchronized (VALIDATE_NEXT_TICK) {
            VALIDATE_NEXT_TICK.computeIfAbsent(world, ignored -> new LinkedHashMap<Long, Long>())
                    .put(pos.toLong(), world.getTotalWorldTime() + 1L);
        }
    }

    private static void tickWorld(World world) {
        if (world == null || world.isRemote) return;
        FrostCoatingData data = FrostCoatingData.get(world);
        int budget = Math.max(16, Tales.chanting.frostProcessingBudgetPerTick);
        processPendingSnapshots(world);
        for (BlockPos expired : data.expire(world.getTotalWorldTime(), budget)) queueRemoval(world, expired);
        budget = processValidation(world, data, budget);
        processParticles(world, budget);
        flushNetwork(world, Math.max(16, Tales.chanting.frostProcessingBudgetPerTick));
    }

    private static int processValidation(World world, FrostCoatingData data, int budget) {
        synchronized (VALIDATE_NEXT_TICK) {
            LinkedHashMap<Long, Long> pending = VALIDATE_NEXT_TICK.get(world);
            if (pending == null) return budget;
            Iterator<Map.Entry<Long, Long>> iterator = pending.entrySet().iterator();
            while (iterator.hasNext() && budget > 0) {
                Map.Entry<Long, Long> entry = iterator.next();
                if (entry.getValue() > world.getTotalWorldTime()) continue;
                BlockPos pos = BlockPos.fromLong(entry.getKey());
                FrostCoatingData.Record record = data.get(pos);
                if (record != null && world.isBlockLoaded(pos) && !matchesBlock(world, pos, record)) {
                    if (data.remove(pos)) queueRemoval(world, pos);
                }
                iterator.remove();
                budget--;
            }
            if (pending.isEmpty()) VALIDATE_NEXT_TICK.remove(world);
        }
        return budget;
    }

    private static void processParticles(World world, int availableBudget) {
        if (!(world instanceof WorldServer) || Tales.chanting.frostParticleIntensity <= 0) return;
        int budget = Math.max(0, Math.min(32, availableBudget));
        synchronized (PARTICLES) {
            List<BlockPos> pending = PARTICLES.get(world);
            if (pending == null) return;
            int emitted = 0;
            Iterator<BlockPos> iterator = pending.iterator();
            while (iterator.hasNext() && emitted < budget) {
                BlockPos pos = iterator.next();
                if (world.isBlockLoaded(pos)) {
                    ((WorldServer) world).spawnParticle(EnumParticleTypes.SNOW_SHOVEL, true,
                            pos.getX() + 0.5D, pos.getY() + 0.65D, pos.getZ() + 0.5D,
                            Tales.chanting.frostParticleIntensity, 0.35D, 0.35D, 0.35D, 0.01D);
                }
                iterator.remove();
                emitted++;
            }
            if (pending.isEmpty()) PARTICLES.remove(world);
        }
    }

    private static void flushNetwork(World world, int budget) {
        if (!(world instanceof WorldServer)) return;
        synchronized (PENDING) {
            Map<Long, LinkedHashMap<Long, PacketFrostCoating.Entry>> chunks = PENDING.get(world);
            if (chunks == null) return;
            Iterator<Map.Entry<Long, LinkedHashMap<Long, PacketFrostCoating.Entry>>> chunkIterator = chunks.entrySet().iterator();
            while (chunkIterator.hasNext() && budget > 0) {
                Map.Entry<Long, LinkedHashMap<Long, PacketFrostCoating.Entry>> chunkEntry = chunkIterator.next();
                long key = chunkEntry.getKey();
                int chunkX = (int) (key >> 32);
                int chunkZ = (int) key;
                List<PacketFrostCoating.Entry> batch = new ArrayList<>();
                Iterator<PacketFrostCoating.Entry> updates = chunkEntry.getValue().values().iterator();
                while (updates.hasNext() && batch.size() < Math.min(NETWORK_BATCH_SIZE, budget)) {
                    batch.add(updates.next());
                    updates.remove();
                }
                if (chunkEntry.getValue().isEmpty()) chunkIterator.remove();
                if (!batch.isEmpty()) sendToNearbyPlayers(world, chunkX, chunkZ,
                        new PacketFrostCoating(world.provider.getDimension(), chunkX, chunkZ, false, batch));
                budget -= batch.size();
            }
            if (chunks.isEmpty()) PENDING.remove(world);
        }
    }

    private static void sendToNearbyPlayers(World world, int chunkX, int chunkZ, PacketFrostCoating packet) {
        double range = Math.max(16.0D, Tales.chanting.frostRenderingDistance + 16.0D);
        double rangeSq = range * range;
        for (net.minecraft.entity.player.EntityPlayer player : world.playerEntities) {
            if (!(player instanceof EntityPlayerMP)
                    || !isPlayerWatchingChunk((EntityPlayerMP) player, chunkX, chunkZ)
                    || player.getDistanceSq(chunkX * 16.0D + 8.0D, player.posY, chunkZ * 16.0D + 8.0D) > rangeSq) continue;
            EntityPlayerMP playerMP = (EntityPlayerMP) player;
            // Only send frost data after vanilla has begun tracking the target
            // chunk. Nearby-but-untracked chunks read as air on the client and
            // can otherwise look like the frost cast removed their blocks.
            PacketMagic.net.sendTo(packet, playerMP);
        }
    }

    public static boolean isPlayerWatchingChunk(EntityPlayerMP player, int chunkX, int chunkZ) {
        if (player == null || player.world == null) return false;
        Map<UUID, Set<Long>> watchers = WATCHING_CHUNKS.get(player.world);
        Set<Long> chunks = watchers == null ? null : watchers.get(player.getUniqueID());
        return chunks != null && chunks.contains(chunkKey(chunkX, chunkZ));
    }

    private static void processPendingSnapshots(World world) {
        if (!(world instanceof WorldServer)) return;
        List<PendingChunkSnapshot> pending = PENDING_SNAPSHOTS.get(world);
        if (pending == null || pending.isEmpty()) return;
        Iterator<PendingChunkSnapshot> iterator = pending.iterator();
        while (iterator.hasNext()) {
            PendingChunkSnapshot request = iterator.next();
            if (request.sendAtTick > world.getTotalWorldTime()) continue;
            iterator.remove();
            if (request.player.isDead || request.player.world != world
                    || !isPlayerWatchingChunk(request.player, request.chunkX, request.chunkZ)) continue;
            Chunk chunk = ((WorldServer) world).getChunkProvider()
                    .getLoadedChunk(request.chunkX, request.chunkZ);
            if (chunk != null) sendChunkSnapshot(request.player, chunk);
        }
        if (pending.isEmpty()) PENDING_SNAPSHOTS.remove(world);
    }

    private static void sendChunkSnapshot(EntityPlayerMP player, Chunk chunk) {
        if (player == null || chunk == null || player.world != chunk.getWorld()) return;
        FrostCoatingData data = FrostCoatingData.get(chunk.getWorld());
        List<PacketFrostCoating.Entry> entries = new ArrayList<>();
        for (Map.Entry<BlockPos, FrostCoatingData.Record> entry : data.getChunkRecords(chunk.x, chunk.z)) {
            BlockPos pos = entry.getKey();
            FrostCoatingData.Record record = getActive(chunk.getWorld(), pos);
            if (record != null) entries.add(toPacketEntry(pos, record));
        }
        if (entries.isEmpty()) {
            PacketMagic.net.sendTo(new PacketFrostCoating(chunk.getWorld().provider.getDimension(), chunk.x,
                    chunk.z, true, entries), player);
            return;
        }
        for (int start = 0; start < entries.size(); start += NETWORK_BATCH_SIZE) {
            int end = Math.min(entries.size(), start + NETWORK_BATCH_SIZE);
            PacketMagic.net.sendTo(new PacketFrostCoating(chunk.getWorld().provider.getDimension(), chunk.x,
                    chunk.z, start == 0, entries.subList(start, end)), player);
        }
    }

    private static PacketFrostCoating.Entry toPacketEntry(BlockPos pos, FrostCoatingData.Record record) {
        return new PacketFrostCoating.Entry(pos, false, record.blockId, record.potency, record.appliedAt,
                record.expiresAt, (float) hardnessReduction(record.potency), visualIntensity(record.potency),
                record.effects);
    }

    private static final class PendingChunkSnapshot {
        final EntityPlayerMP player;
        final int chunkX;
        final int chunkZ;
        final long sendAtTick;

        PendingChunkSnapshot(EntityPlayerMP player, int chunkX, int chunkZ, long sendAtTick) {
            this.player = player;
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            this.sendAtTick = sendAtTick;
        }
    }

    private static long chunkKey(int x, int z) { return ((long) x << 32) ^ (z & 0xffffffffL); }

    @SubscribeEvent public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END) tickWorld(event.world);
    }

    @SubscribeEvent public void onChunkWatch(ChunkWatchEvent.Watch event) {
        if (!(event.getPlayer() instanceof EntityPlayerMP) || event.getChunk() == null
                || !(event.getPlayer().world instanceof WorldServer)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.getPlayer();
        net.minecraft.util.math.ChunkPos chunkPos = event.getChunk();
        WATCHING_CHUNKS.computeIfAbsent(player.world, ignored -> new HashMap<UUID, Set<Long>>())
                .computeIfAbsent(player.getUniqueID(), ignored -> new HashSet<Long>())
                .add(chunkKey(chunkPos.x, chunkPos.z));
        // Watch is fired during vanilla chunk tracking. Send the frost snapshot
        // after the chunk data packet has had a tick to reach the client.
        PENDING_SNAPSHOTS.computeIfAbsent(player.world, ignored -> new ArrayList<PendingChunkSnapshot>())
                .add(new PendingChunkSnapshot(player, chunkPos.x, chunkPos.z,
                        player.world.getTotalWorldTime() + 1L));
    }

    @SubscribeEvent public void onChunkUnWatch(ChunkWatchEvent.UnWatch event) {
        if (!(event.getPlayer() instanceof EntityPlayerMP) || event.getChunk() == null) return;
        EntityPlayerMP player = (EntityPlayerMP) event.getPlayer();
        net.minecraft.util.math.ChunkPos chunkPos = event.getChunk();
        long key = chunkKey(chunkPos.x, chunkPos.z);
        Map<UUID, Set<Long>> watchers = WATCHING_CHUNKS.get(player.world);
        if (watchers != null) {
            Set<Long> chunks = watchers.get(player.getUniqueID());
            if (chunks != null) {
                chunks.remove(key);
                if (chunks.isEmpty()) watchers.remove(player.getUniqueID());
            }
            if (watchers.isEmpty()) WATCHING_CHUNKS.remove(player.world);
        }
        List<PendingChunkSnapshot> pending = PENDING_SNAPSHOTS.get(player.world);
        if (pending != null) {
            pending.removeIf(snapshot -> snapshot.player == player
                    && snapshot.chunkX == chunkPos.x && snapshot.chunkZ == chunkPos.z);
            if (pending.isEmpty()) PENDING_SNAPSHOTS.remove(player.world);
        }
    }

    @SubscribeEvent public void onPlayerLogout(PlayerLoggedOutEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        Map<UUID, Set<Long>> watchers = WATCHING_CHUNKS.get(player.world);
        if (watchers != null) {
            watchers.remove(player.getUniqueID());
            if (watchers.isEmpty()) WATCHING_CHUNKS.remove(player.world);
        }
        List<PendingChunkSnapshot> pending = PENDING_SNAPSHOTS.get(player.world);
        if (pending != null) {
            pending.removeIf(snapshot -> snapshot.player == player);
            if (pending.isEmpty()) PENDING_SNAPSHOTS.remove(player.world);
        }
    }

    @SubscribeEvent public void onWorldUnload(WorldEvent.Unload event) {
        World world = event.getWorld();
        if (world == null || world.isRemote) return;
        WATCHING_CHUNKS.remove(world);
        PENDING_SNAPSHOTS.remove(world);
    }

    @SubscribeEvent public void onChunkLoad(ChunkEvent.Load event) {
        if (event.getWorld() == null || event.getWorld().isRemote) return;
        Chunk chunk = event.getChunk();
        for (Map.Entry<BlockPos, FrostCoatingData.Record> entry : FrostCoatingData.get(event.getWorld())
                .getChunkRecords(chunk.x, chunk.z)) queueValidation(event.getWorld(), entry.getKey());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST) public void onBreak(BlockEvent.BreakEvent event) {
        if (!event.getWorld().isRemote && !event.isCanceled()) queueValidation(event.getWorld(), event.getPos());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST) public void onPlace(BlockEvent.PlaceEvent event) {
        if (!event.getWorld().isRemote && !event.isCanceled()) queueValidation(event.getWorld(), event.getPos());
    }

    @SubscribeEvent public void onHarvest(BlockEvent.HarvestDropsEvent event) {
        if (event.getWorld().isRemote) return;
        FrostCoatingData.Record record = FrostCoatingData.get(event.getWorld()).get(event.getPos());
        if (record != null && record.effects && event.getWorld() instanceof WorldServer
                && Tales.chanting.frostParticleIntensity > 0) {
            net.minecraft.block.state.IBlockState state = event.getState();
            int amount = Math.max(2, Math.min(20, Tales.chanting.frostParticleIntensity * 6));
            ((WorldServer) event.getWorld()).spawnParticle(EnumParticleTypes.BLOCK_CRACK, true,
                    event.getPos().getX() + 0.5D, event.getPos().getY() + 0.5D, event.getPos().getZ() + 0.5D,
                    amount, 0.35D, 0.35D, 0.35D, 0.1D, Block.getStateId(state));
            event.getWorld().playSound(null, event.getPos(), SoundEvents.BLOCK_GLASS_BREAK,
                    SoundCategory.BLOCKS, 0.4F, 1.5F);
        }
        remove(event.getWorld(), event.getPos());
    }

    /** Piston movement has no Forge movement event in 1.12.2; neighbor changes cover its moved cells. */
    @SubscribeEvent public void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (event.getWorld().isRemote) return;
        BlockPos center = event.getPos();
        queueValidation(event.getWorld(), center);
        for (net.minecraft.util.EnumFacing facing : net.minecraft.util.EnumFacing.values()) {
            queueValidation(event.getWorld(), center.offset(facing));
        }
    }

    @SubscribeEvent public void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getWorld().isRemote) return;
        for (BlockPos pos : event.getAffectedBlocks()) queueValidation(event.getWorld(), pos);
    }

    @SubscribeEvent public void onBreakSpeed(net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed event) {
        World world = event.getEntityPlayer().world;
        if (world.isRemote || !Tales.chanting.frostCoatingEnabled) return;
        BlockPos pos = event.getPos();
        FrostCoatingData.Record record = getActive(world, pos);
        if (record == null || AntiMagicFieldRegistry.blocksChanting(world, pos)) return;
        if (ExplosionRepairData.get(world).isFortified(pos, world.getTotalWorldTime())) return;
        float hardness = world.getBlockState(pos).getBlock().getBlockHardness(world.getBlockState(pos), world, pos);
        if (hardness <= 0.0F) return;
        double multiplier = miningSpeedMultiplier(record.potency);
        if (multiplier > 1.0D) event.setNewSpeed((float) (event.getNewSpeed() * multiplier));
    }
}
