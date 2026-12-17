package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldSettings;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Owns the bounded client-side WorldClient contexts used by Chanting portal previews.
 *
 * Minecraft 1.12.2 still has one authoritative gameplay world. These contexts are
 * remote preview worlds, and only a validated Respawn may promote one into the
 * vanilla active-world lifecycle. They are scoped to one network connection so a
 * server reconnect can never reuse another server's chunks.
 */
public final class PortalClientWorldManager {
    private static final long CONTEXT_RETENTION_MILLIS = 45000L;
    private static final int DEFAULT_CONTEXT_LIMIT = 3;
    private static final Map<ContextKey, WorldContext> CONTEXTS =
            new LinkedHashMap<>(4, 0.75F, true);
    private static NetHandlerPlayClient connection;

    private PortalClientWorldManager() { }

    /** Returns an existing portal preview world or creates one on the client thread. */
    public static WorldClient getOrCreatePreviewWorld(Minecraft mc, int dimension, int portalEntityId) {
        if (!isClientThread(mc) || mc.world == null || mc.getConnection() == null) return null;
        synchronizeConnection(mc.getConnection());

        // The entity ID can change when a linked endpoint is reloaded. Bind the new
        // subscription to the previous gameplay world before allocating another renderer.
        WorldContext context = previewContext(mc, dimension, portalEntityId);
        if (context == null) {
            if (!makeRoom(mc)) return null;
            WorldClient world = new PortalClientWorld(mc.getConnection(),
                    new WorldSettings(mc.world.getWorldInfo()), dimension,
                    mc.world.getDifficulty(), mc.mcProfiler);
            context = new WorldContext(dimension, portalEntityId, world, State.PREVIEW);
            CONTEXTS.put(new ContextKey(dimension, portalEntityId), context);
        } else {
            context.state = State.PREVIEW;
            context.expiresAtMillis = System.currentTimeMillis() + CONTEXT_RETENTION_MILLIS;
        }
        context.lastUsedAtMillis = System.currentTimeMillis();
        return context.world;
    }

    private static WorldContext previewContext(Minecraft mc, int dimension, int portalEntityId) {
        ContextKey key = new ContextKey(dimension, portalEntityId);
        WorldContext context = CONTEXTS.get(key);
        if (context == null && mc.world != null && mc.world.provider.getDimension() != dimension) {
            WorldContext retained = CONTEXTS.get(new ContextKey(dimension, -1));
            if (retained != null && retained.state == State.RETAINED && retained.world != mc.world) {
                CONTEXTS.remove(retained.key);
                retained.key = key;
                retained.portalEntityId = portalEntityId;
                CONTEXTS.put(key, retained);
                context = retained;
            }
        }
        if (context == null || context.world == mc.world || context.state == State.PROMOTED
                || context.state == State.ACTIVE) return null;
        context.state = State.PREVIEW;
        return context;
    }

    /** Resolves only a currently requested remote subscription. Never exposes the active world. */
    public static WorldClient findPreviewWorld(Minecraft mc, int dimension, int portalEntityId) {
        if (!isClientThread(mc) || mc.getConnection() == null) return null;
        synchronizeConnection(mc.getConnection());
        WorldContext context = previewContext(mc, dimension, portalEntityId);
        if (context == null) return null;
        context.lastUsedAtMillis = System.currentTimeMillis();
        context.expiresAtMillis = context.lastUsedAtMillis + CONTEXT_RETENTION_MILLIS;
        return context.world;
    }

    /** Claims only an isolated preview whose exit area is already loaded for the validated Respawn. */
    public static WorldClient claimPreparedWorld(Minecraft mc, int dimension, int portalEntityId,
                                                  BlockPos exitPosition) {
        if (!isClientThread(mc) || mc.getConnection() == null) return null;
        synchronizeConnection(mc.getConnection());
        if (exitPosition == null) return null;
        WorldContext context = CONTEXTS.get(new ContextKey(dimension, portalEntityId));
        if (context == null || context.world == mc.world || context.state != State.PREVIEW
                || context.world.provider.getDimension() != dimension
                || !hasPreparedExitArea(context.world, exitPosition)) return null;
        context.state = State.PROMOTED;
        context.expiresAtMillis = System.currentTimeMillis() + CONTEXT_RETENTION_MILLIS;
        context.lastUsedAtMillis = System.currentTimeMillis();
        return context.world;
    }

    static boolean hasChunk(WorldClient world, BlockPos pos) {
        // WorldClient.isBlockLoaded(pos) accepts EmptyChunk even with no packet received.
        return world != null && pos != null
                && world.getChunkProvider().getLoadedChunk(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }

    /** Requires a 3x3 chunk area around the authoritative exit without loading chunks here. */
    static boolean hasPreparedExitArea(WorldClient world, BlockPos exit) {
        if (world == null || exit.getY() < 0 || exit.getY() >= world.getActualHeight()) return false;
        int y = Math.max(0, Math.min(world.getActualHeight() - 1, exit.getY()));
        for (int dx = -16; dx <= 16; dx += 16) {
            for (int dz = -16; dz <= 16; dz += 16) {
                BlockPos sample = new BlockPos(exit.getX() + dx, y, exit.getZ() + dz);
                if (world.getWorldBorder().contains(sample) && !hasChunk(world, sample)) return false;
            }
        }
        return true;
    }

    /** Retains the old active world as a bounded return-portal preview context. */
    public static void retainSourceWorld(int dimension, WorldClient world) {
        if (world == null || world.provider.getDimension() != dimension) return;
        WorldContext existing = findByWorld(world);
        if (existing != null) {
            CONTEXTS.remove(existing.key);
            WorldContext oldSource = CONTEXTS.remove(new ContextKey(dimension, -1));
            if (oldSource != null && oldSource != existing) releaseRenderer(oldSource.world);
            existing.key = new ContextKey(dimension, -1);
            existing.dimension = dimension;
            existing.portalEntityId = -1;
            existing.state = State.RETAINED;
            existing.expiresAtMillis = System.currentTimeMillis() + CONTEXT_RETENTION_MILLIS;
            existing.lastUsedAtMillis = System.currentTimeMillis();
            CONTEXTS.put(existing.key, existing);
            return;
        }

        removeContext(new ContextKey(dimension, -1));
        Minecraft mc = Minecraft.getMinecraft();
        if (makeRoom(mc)) {
            CONTEXTS.put(new ContextKey(dimension, -1), new WorldContext(dimension, -1, world, State.RETAINED));
        } else {
            releaseRenderer(world);
        }
    }

    /** Updates context roles after vanilla has completed the authoritative world switch. */
    public static void finishDimensionTransition(int sourceDimension, WorldClient sourceWorld,
                                                 int destinationDimension, WorldClient destinationWorld) {
        long now = System.currentTimeMillis();
        if (sourceWorld != null && sourceDimension != destinationDimension) {
            retainSourceWorld(sourceDimension, sourceWorld);
        }
        for (WorldContext context : CONTEXTS.values()) {
            if (context.dimension == destinationDimension && context.world == destinationWorld) {
                context.state = State.ACTIVE;
                context.expiresAtMillis = now + CONTEXT_RETENTION_MILLIS;
                context.lastUsedAtMillis = now;
            } else if (context.world == sourceWorld) {
                context.state = State.RETAINED;
                context.expiresAtMillis = now + CONTEXT_RETENTION_MILLIS;
            }
        }
    }

    /** Lets the current preview alias go idle without destroying useful cached chunks. */
    public static void releasePreviewWorld(WorldClient world) {
        WorldContext context = findByWorld(world);
        if (context == null || context.state != State.PREVIEW || world == Minecraft.getMinecraft().world) return;
        context.state = State.RETAINED;
        context.expiresAtMillis = System.currentTimeMillis() + CONTEXT_RETENTION_MILLIS;
    }

    static void forgetUnloadedWorld(WorldClient world) {
        WorldContext context = findByWorld(world);
        if (context != null) CONTEXTS.remove(context.key);
    }

    /** Discards a context after corrupt or failed chunk decoding. */
    public static void discardWorld(WorldClient world) {
        WorldContext context = findByWorld(world);
        if (context != null && world != Minecraft.getMinecraft().world) removeContext(context.key);
    }

    /** Called once per client tick; expires stale contexts and enforces the memory bound. */
    public static void tick(Minecraft mc) {
        if (mc == null || !mc.isCallingFromMinecraftThread()) return;
        NetHandlerPlayClient currentConnection = mc.getConnection();
        if (currentConnection != connection) {
            clear();
            connection = currentConnection;
        }
        if (currentConnection == null) return;

        long now = System.currentTimeMillis();
        Iterator<Map.Entry<ContextKey, WorldContext>> iterator = CONTEXTS.entrySet().iterator();
        List<WorldClient> expired = new ArrayList<>();
        while (iterator.hasNext()) {
            WorldContext context = iterator.next().getValue();
            if (context.world == mc.world) {
                context.state = State.ACTIVE;
                continue;
            }
            if (context.state == State.ACTIVE) {
                context.state = State.RETAINED;
                context.expiresAtMillis = now + CONTEXT_RETENTION_MILLIS;
            }
            if (context.expiresAtMillis > 0L && now >= context.expiresAtMillis) {
                expired.add(context.world);
                iterator.remove();
            }
        }
        for (WorldClient world : expired) releaseRenderer(world);
    }

    /** Drops all remote worlds when a connection ends or the client session changes. */
    public static void clear() {
        List<WorldClient> worlds = new ArrayList<>();
        for (WorldContext context : CONTEXTS.values()) worlds.add(context.world);
        CONTEXTS.clear();
        connection = null;
        for (WorldClient world : worlds) releaseRenderer(world);
    }

    private static WorldContext findByWorld(WorldClient world) {
        if (world == null) return null;
        for (WorldContext context : CONTEXTS.values()) {
            if (context.world == world) return context;
        }
        return null;
    }

    private static boolean makeRoom(Minecraft mc) {
        int configuredLimit = Tales.chanting == null ? DEFAULT_CONTEXT_LIMIT
                : Tales.chanting.portalRetainedClientWorldLimit;
        int limit = Math.max(1, Math.min(4, configuredLimit));
        // The configurable bound covers off-screen worlds. Active gameplay is never an eviction candidate.
        while (CONTEXTS.size() - (findByWorld(mc.world) == null ? 0 : 1) >= limit) {
            WorldContext candidate = null;
            for (WorldContext context : CONTEXTS.values()) {
                if (mc != null && context.world == mc.world) continue;
                if (context.state == State.PROMOTED) continue;
                if (candidate == null || context.lastUsedAtMillis < candidate.lastUsedAtMillis) candidate = context;
            }
            if (candidate == null) return false;
            removeContext(candidate.key);
        }
        return true;
    }

    private static void removeContext(ContextKey key) {
        WorldContext context = CONTEXTS.remove(key);
        if (context != null) releaseRenderer(context.world);
    }

    private static void synchronizeConnection(NetHandlerPlayClient currentConnection) {
        if (connection != currentConnection) {
            clear();
            connection = currentConnection;
        }
    }

    private static boolean isClientThread(Minecraft mc) {
        return mc != null && mc.isCallingFromMinecraftThread();
    }

    private static void releaseRenderer(WorldClient world) {
        PortalViewRenderer.onWorldContextEvicted(world);
        if (world != null && world != Minecraft.getMinecraft().world) {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
                    new net.minecraftforge.event.world.WorldEvent.Unload(world));
        }
    }

    private enum State { PREVIEW, PROMOTED, ACTIVE, RETAINED }

    private static final class ContextKey {
        private final int dimension;
        private final int portalEntityId;

        private ContextKey(int dimension, int portalEntityId) {
            this.dimension = dimension;
            this.portalEntityId = portalEntityId;
        }

        @Override public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof ContextKey)) return false;
            ContextKey that = (ContextKey) other;
            return dimension == that.dimension && portalEntityId == that.portalEntityId;
        }

        @Override public int hashCode() {
            return 31 * dimension + portalEntityId;
        }
    }

    private static final class WorldContext {
        private ContextKey key;
        private int dimension;
        private int portalEntityId;
        private final WorldClient world;
        private State state;
        private long lastUsedAtMillis;
        private long expiresAtMillis;

        private WorldContext(int dimension, int portalEntityId, WorldClient world, State state) {
            this.key = new ContextKey(dimension, portalEntityId);
            this.dimension = dimension;
            this.portalEntityId = portalEntityId;
            this.world = world;
            this.state = state;
            this.lastUsedAtMillis = System.currentTimeMillis();
            this.expiresAtMillis = this.lastUsedAtMillis + CONTEXT_RETENTION_MILLIS;
        }
    }
}
