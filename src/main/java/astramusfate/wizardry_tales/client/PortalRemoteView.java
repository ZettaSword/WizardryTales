package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.packets.PacketPortalViewState;
import astramusfate.wizardry_tales.entity.construct.EntityChantPortal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ChunkProviderClient;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** The single currently visible view. Cached WorldClients outlive this
 * subscription, but no cached membership grants permission for a later switch. */
final class PortalRemoteView {
    private static final Field COLUMNS = columns();
    private final Set<Long> allowed = new HashSet<>(), received = new HashSet<>();
    private final UUID uuid;
    private final WorldClient source;
    final WorldClient world;
    final net.minecraft.client.particle.ParticleManager particles;
    final int portal;
    final long lease;
    private long refreshed;
    private boolean eligible;

    private static Field columns() {
        try {
            return ReflectionHelper.findField(ChunkProviderClient.class, "chunkMapping", "field_73236_b");
        } catch (RuntimeException missing) {
            WizardryTales.log.warn("Cannot inspect the portal chunk provider. Using the conventional transfer.");
            return null;
        }
    }

    PortalRemoteView(WorldClient source, WorldClient world, PacketPortalViewState state) {
        this.source = source;
        this.world = world;
        particles = new net.minecraft.client.particle.ParticleManager(world, Minecraft.getMinecraft().getTextureManager());
        portal = state.portalId;
        uuid = state.portalUuid;
        lease = state.lease;
        for (long column : state.region) allowed.add(column);
        // A retained world can have the same dimension but a completely different
        // portal endpoint. Never carry unowned chunks into the playable world.
        if (COLUMNS != null) {
            Map<?, ?> loaded;
            try {
                loaded = (Map<?, ?>) COLUMNS.get(world.getChunkProvider());
            } catch (IllegalAccessException incompatible) {
                throw new IllegalStateException(incompatible);
            }
            for (Object value : new ArrayList<>(loaded.values())) {
                Chunk chunk = (Chunk) value;
                if (!includes(chunk.x, chunk.z)) world.doPreChunk(chunk.x, chunk.z, false);
            }
        }
        // A new lease receives fresh spawns even for a reused WorldClient.
        for (Entity actor : new ArrayList<>(world.loadedEntityList)) {
            if (actor.world == world && actor != Minecraft.getMinecraft().player) {
                world.removeEntityFromWorld(actor.getEntityId());
            }
        }
        world.removeAllEntities();
    }

    void update(PacketPortalViewState state) {
        if (lease != state.lease || !uuid.equals(state.portalUuid)) return;
        world.setTotalWorldTime(state.time);
        world.setWorldTime(state.day);
        world.setRainStrength(state.rain);
        world.setThunderStrength(state.thunder);
        world.getWorldInfo().setRaining(state.rain > 0);
        state.border.apply(world.getWorldBorder());
        eligible = state.eligible;
        refreshed = System.nanoTime();
    }

    boolean accepts(Minecraft mc, long token, int id, int dimension) {
        return source == mc.world && world != mc.world && token == lease && portal == id
                && world.provider.getDimension() == dimension;
    }

    boolean includes(int x, int z) {
        return allowed.contains(ChunkPos.asLong(x, z));
    }

    void received(int x, int z) {
        received.add(ChunkPos.asLong(x, z));
    }

    boolean hasReceived(int x, int z) {
        return received.contains(ChunkPos.asLong(x, z));
    }

    boolean eligible(EntityChantPortal endpoint) {
        return eligible && endpoint.getUniqueID().equals(uuid) && endpoint.world == source
                && endpoint.getEntityId() == portal && !endpoint.isDead && !endpoint.isClosing()
                && endpoint.getDestinationDimension() == world.provider.getDimension();
    }

    boolean isSourceWorld(WorldClient candidate) {
        return source == candidate;
    }

    boolean freshAt(WorldClient candidate, BlockPos exit) {
        if (candidate == null || candidate != world || COLUMNS == null
                || source != Minecraft.getMinecraft().world || exit == null
                || System.nanoTime() - refreshed > 3_000_000_000L) return false;
        int x = exit.getX() >> 4, z = exit.getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (!hasReceived(x + dx, z + dz)) return false;
        }
        return true;
    }
}
