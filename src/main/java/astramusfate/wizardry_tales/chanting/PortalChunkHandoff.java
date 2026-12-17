package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.PlayerChunkMap;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.server.management.PlayerList;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Portal-only ramp into vanilla chunk watching. Vanilla still owns all entries,
 * watches, unloads, entity tracking, and chunk packets. Never change a shared
 * world's view distance, even temporarily.
 */
public final class PortalChunkHandoff {
    private static final Map<EntityPlayerMP, PortalChunkHandoff> PENDING = new IdentityHashMap<>();
    private static PortalChunkHandoff registering;
    private static Method createEntry;
    private static Field viewRadius;
    private static boolean unsupported;
    private final EntityPlayerMP player;
    private final WorldServer destination;
    private final PlayerChunkMap map;
    private final int x, z;
    private final long started = System.nanoTime();
    private int radius, ring = 2, offset, watches, ticks;

    private PortalChunkHandoff(EntityPlayerMP player) {
        this.player = player;
        destination = player.getServerWorld();
        map = destination.getPlayerChunkMap();
        // 1.12 PlayerChunkMap.addPlayer casts to int before shifting.
        x = (int) player.posX >> 4;
        z = (int) player.posZ >> 4;
    }

    private static boolean supported() {
        if (unsupported) return false;
        if (createEntry != null && viewRadius != null) return true;
        try {
            createEntry = ReflectionHelper.findMethod(PlayerChunkMap.class, "getOrCreateEntry",
                    "func_187302_c", int.class, int.class);
            viewRadius = ReflectionHelper.findField(PlayerChunkMap.class, "playerViewRadius", "field_72698_e");
            return true;
        } catch (RuntimeException incompatible) {
            unsupported = true;
            WizardryTales.log.warn("Portal chunk watch pacing unavailable, using vanilla registration.", incompatible);
            return false;
        }
    }

    public static void register(PlayerList players, EntityPlayerMP player, WorldServer source) {
        PENDING.remove(player);
        if (!Tales.chanting.portalPreparedWorldSwitching || registering != null || !supported()
                || player.getServerWorld().getPlayerChunkMap().getClass() != PlayerChunkMap.class) {
            players.preparePlayer(player, source);
            return;
        }
        PortalChunkHandoff transfer = new PortalChunkHandoff(player);
        registering = transfer;
        try {
            players.preparePlayer(player, source);
        } finally {
            registering = null;
        }
        // Unmodified or conflicting coremods leave radius at zero. Vanilla then
        // performed the full registration and there is nothing to finish.
        if (transfer.radius > 1) PENDING.put(player, transfer);
    }

    /** Called only on radius reads in PlayerChunkMap.addPlayer. */
    public static int initialRadius(int vanilla, Object map, Object player) {
        PortalChunkHandoff transfer = registering;
        if (transfer == null || transfer.player != player || transfer.map != map || vanilla < 3 || vanilla > 32) {
            return vanilla;
        }
        transfer.radius = vanilla;
        return 1;
    }

    public static void tick() {
        if (PENDING.isEmpty()) return;
        for (PortalChunkHandoff transfer : new ArrayList<>(PENDING.values())) {
            EntityPlayerMP player = transfer.player;
            if (PENDING.get(player) != transfer) continue;
            if (!transfer.active()) {
                PENDING.remove(player);
                continue;
            }
            try {
                if (transfer.advance()) PENDING.remove(player, transfer);
            } catch (ReflectiveOperationException | IllegalArgumentException incompatible) {
                PENDING.remove(player, transfer);
                unsupported = true;
                WizardryTales.log.warn("Restoring vanilla chunk registration after portal handoff failure.", incompatible);
                if (transfer.active()) {
                    transfer.map.removePlayer(player);
                    transfer.map.addPlayer(player);
                }
            }
        }
    }

    private boolean active() {
        return !player.isDead && player.world == destination && player.connection != null
                && player.connection.netManager.isChannelOpen()
                && destination.getMinecraftServer().getPlayerList().getPlayerByUUID(player.getUniqueID()) == player;
    }

    private boolean advance() throws ReflectiveOperationException {
        int currentRadius = viewRadius.getInt(map);
        int currentX = (int) player.managedPosX >> 4;
        int currentZ = (int) player.managedPosZ >> 4;
        long start = System.nanoTime();
        int remaining = Math.max(1, Math.min(32, Tales.chanting.portalWatchChunksPerTick));
        ticks++;
        while (ring <= radius && remaining > 0) {
            // Visit each square perimeter once, clockwise, without allocating a list of positions.
            int side = offset / (2 * ring), step = offset % (2 * ring);
            int cx = x + (side == 0 ? -ring + step : side == 1 ? ring : side == 2 ? ring - step : -ring);
            int cz = z + (side == 0 ? -ring : side == 1 ? -ring + step : side == 2 ? ring : ring - step);
            if (++offset == 8 * ring) {
                ring++;
                offset = 0;
            }
            // Movement and view-distance changes are handled by vanilla for all
            // newly exposed columns. Never resurrect an obsolete subscription.
            if (Math.abs(cx - currentX) > currentRadius || Math.abs(cz - currentZ) > currentRadius) continue;
            PlayerChunkMapEntry entry = map.getEntry(cx, cz);
            if (entry != null && entry.containsPlayer(player)) continue;
            boolean cold = entry == null && destination.getChunkProvider().getLoadedChunk(cx, cz) == null;
            if (entry == null) entry = (PlayerChunkMapEntry) createEntry.invoke(map, cx, cz);
            entry.addPlayer(player);
            watches++;
            remaining--;
            if (cold || System.nanoTime() - start > 2_000_000L || !active()) break;
        }
        if (ring <= radius) return false;
        return true;
    }

    public static void cancel(EntityPlayerMP player) { PENDING.remove(player); }

    public static void clear() {
        PENDING.clear();
        registering = null;
    }
}
