package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.ViewFrustum;
import net.minecraft.client.renderer.chunk.CompiledChunk;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Set;

/** One authorized client-thread transfer. The ordinary network handler still owns the
 * world assignment, teleport confirmation, scoreboard, abilities and game type. */
final class PortalWorldSwitch {
    private static final Field RENDER_WORLD = field(RenderGlobal.class, "world", "field_72769_h");
    private static final Field FRUSTUM = field(RenderGlobal.class, "viewFrustum", "field_175008_n");
    private static final Field ENTITIES = field(WorldClient.class, "entityList", "field_73032_d");
    private static final Field SPAWN_QUEUE = field(WorldClient.class, "entitySpawnQueue", "field_73036_L");
    final long id;
    final WorldClient source, destination;
    private final EntityPlayerSP player;
    private final Set<?> tracked, queued, destinationTracked, destinationQueued;
    private boolean installed;
    private double motionX, motionY, motionZ;
    private final PortalFrameTraversal.ExpectedPosition expectedPosition;

    private static Field field(Class<?> owner, String name, String srg) {
        try {
            return ReflectionHelper.findField(owner, name, srg);
        } catch (RuntimeException incompatible) {
            WizardryTales.log.warn("Portal world switching unavailable for {}.{}", owner.getName(), name);
            return null;
        }
    }

    private PortalWorldSwitch(Minecraft mc, WorldClient target, long id) throws IllegalAccessException {
        this.id = id;
        source = mc.world;
        destination = target;
        player = mc.player;
        expectedPosition = PortalFrameTraversal.captureExpectedPosition(mc, target, id);
        tracked = (Set<?>) ENTITIES.get(source);
        queued = (Set<?>) SPAWN_QUEUE.get(source);
        destinationTracked = (Set<?>) ENTITIES.get(target);
        destinationQueued = (Set<?>) SPAWN_QUEUE.get(target);
    }

    static boolean compatible(Minecraft mc) {
        return Tales.chanting.portalPreparedWorldSwitching && !mc.entityRenderer.isShaderActive()
                && !net.minecraftforge.fml.client.FMLClientHandler.instance().hasOptifine();
    }

    static PortalWorldSwitch prepare(Minecraft mc, WorldClient target, long id, BlockPos exit) {
        if (!compatible(mc) || target == null || id <= 0L
                || mc.world == null || mc.world == target || mc.player == null
                || mc.getRenderViewEntity() != mc.player || mc.player.world != mc.world
                || mc.player.isRiding() || mc.player.isBeingRidden() || !mc.player.isEntityAlive()
                || mc.player.isPlayerSleeping() || mc.currentScreen != null || mc.playerController == null
                || mc.player.openContainer != mc.player.inventoryContainer
                || mc.playerController.getIsHittingBlock()
                || ENTITIES == null || SPAWN_QUEUE == null || RENDER_WORLD == null
                || !PortalClientWorldManager.hasPreparedExitArea(target, exit)
                || !target.getWorldBorder().contains(exit)
                || !hasGeometry(PortalViewRenderer.rendererFor(target), target, exit)) return null;
        try {
            if (RENDER_WORLD.get(mc.renderGlobal) != mc.world) return null;
            PortalWorldSwitch switcher = new PortalWorldSwitch(mc, target, id);
            if (!mc.world.playerEntities.contains(mc.player) || !mc.world.loadedEntityList.contains(mc.player)
                    || target.playerEntities.contains(mc.player) || switcher.tracked == null
                    || switcher.queued == null || switcher.destinationTracked == null
                    || switcher.destinationQueued == null) return null;
            return switcher;
        } catch (IllegalAccessException | RuntimeException incompatible) {
            return null;
        }
    }

    // A real, uploaded section close to the exit is needed. A loaded Chunk or an
    // EmptyChunk placeholder alone cannot tell us whether any mesh is drawable.
    static boolean hasGeometry(RenderGlobal renderer, WorldClient world, BlockPos exit) {
        if (renderer == null || world == null || FRUSTUM == null || RENDER_WORLD == null) return false;
        try {
            if (RENDER_WORLD.get(renderer) != world) return false;
            ViewFrustum frustum = (ViewFrustum) FRUSTUM.get(renderer);
            if (frustum == null || frustum.renderChunks == null) return false;
            int x = exit.getX() >> 4, y = (exit.getY() - 1) >> 4, z = exit.getZ() >> 4;
            for (RenderChunk section : frustum.renderChunks) {
                if (section == null) continue;
                BlockPos origin = section.getPosition();
                if (Math.abs((origin.getX() >> 4) - x) > 1 || Math.abs((origin.getZ() >> 4) - z) > 1
                        || Math.abs((origin.getY() >> 4) - y) > 1) continue;
                CompiledChunk mesh = section.getCompiledChunk();
                if (mesh != null && mesh != CompiledChunk.DUMMY && !mesh.isEmpty()) return true;
            }
        } catch (IllegalAccessException | RuntimeException incompatible) {
            return false;
        }
        return false;
    }

    boolean installed(Minecraft mc, long transition) {
        return installed && transition == id && mc.player == player && mc.world == destination
                && player.world == destination && mc.getRenderViewEntity() == player;
    }

    boolean install(Minecraft mc, double x, double y, double z, float yaw, float pitch) {
        if (installed || mc.world != source || mc.player != player
                || !PortalViewRenderer.activatePreparedRendererForWorld(destination)) return false;
        PortalViewRenderer.retainDepartingWorld(source);
        if (destination instanceof PortalClientWorld) ((PortalClientWorld) destination).activate();
        // Entity.hashCode is its mutable ID. handleJoinGame sets the server ID
        // AFTER insertion into WorldClient.entityList, so remove(player) can miss.
        // Drain the retiring tracker as a unit and protect the player by identity.
        ArrayList<?> departing = new ArrayList<>(tracked);
        tracked.clear();
        queued.clear();
        source.playerEntities.remove(player);
        source.loadedEntityList.remove(player);
        if (player.addedToChunk) {
            Chunk chunk = source.getChunkProvider().getLoadedChunk(player.chunkCoordX, player.chunkCoordZ);
            if (chunk != null) chunk.removeEntity(player);
            player.addedToChunk = false;
        }
        source.onEntityRemoved(player);
        // Remote entities have no authority after a switch. Vanilla's tracker sends
        // fresh spawns. Keep terrain, lighting, tile entities and compiled sections.
        clearActors(source, departing);
        ArrayList<?> arriving = new ArrayList<>(destinationTracked);
        destinationTracked.clear();
        destinationQueued.clear();
        clearActors(destination, arriving);
        double turn = Math.toRadians(MathHelper.wrapDegrees(yaw - player.rotationYaw));
        motionX = player.motionX * Math.cos(turn) - player.motionZ * Math.sin(turn);
        motionY = player.motionY;
        motionZ = player.motionX * Math.sin(turn) + player.motionZ * Math.cos(turn);
        mc.getSoundHandler().stopSounds();
        mc.world = destination;
        player.setWorld(destination);
        player.dimension = destination.provider.getDimension();
        player.setPositionAndRotation(x, y, z, yaw, pitch);
        resetInterpolation();
        mc.objectMouseOver = null;
        mc.pointedEntity = null;
        mc.getRenderManager().setWorld(destination);
        TileEntityRendererDispatcher.instance.setWorld(destination);
        mc.effectRenderer.clearEffects(destination);
        MinecraftForgeClient.clearRenderCache();
        destination.spawnEntity(player);
        mc.setRenderViewEntity(player);
        installed = true;
        return true;
    }

    private void clearActors(WorldClient world, ArrayList<?> actors) {
        for (Object actor : actors) {
            Entity entity = (Entity) actor;
            if (entity == player || entity.world != world) continue;
            world.removeEntityFromWorld(entity.getEntityId());
            if (!entity.isDead) world.removeEntity(entity);
        }
        world.removeAllEntities();
    }

    private void resetInterpolation() {
        player.prevPosX = player.lastTickPosX = player.posX;
        player.prevPosY = player.lastTickPosY = player.posY;
        player.prevPosZ = player.lastTickPosZ = player.posZ;
        player.prevRotationYaw = player.prevRenderArmYaw = player.renderArmYaw = player.rotationYaw;
        player.prevRotationPitch = player.prevRenderArmPitch = player.renderArmPitch = player.rotationPitch;
        player.prevRotationYawHead = player.rotationYawHead = player.rotationYaw;
        player.prevRenderYawOffset = player.renderYawOffset = player.rotationYaw;
    }

    void confirmed(double x, double y, double z) {
        // Vanilla zeroes velocity for absolute position packets. Only the matching
        // first authoritative exit gets the portal-relative velocity back.
        if (player.getDistanceSq(x, y, z) > 0.0001D) return;
        resetInterpolation();
        player.motionX = motionX;
        player.motionY = motionY;
        player.motionZ = motionZ;
        retainSafeClientProgress(x, y, z);
    }

    /** Keeps only the small amount of already-rendered, collision-free motion
     * that the local player made while the server transfer packet was in flight. */
    private void retainSafeClientProgress(double x, double y, double z) {
        if (expectedPosition == null) return;
        double dx = expectedPosition.x - x;
        double dy = expectedPosition.y - y;
        double dz = expectedPosition.z - z;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!Double.isFinite(distance) || distance < 0.05D || distance > 1.25D
                || !Float.isFinite(expectedPosition.yaw) || !Float.isFinite(expectedPosition.pitch)
                || Math.abs(MathHelper.wrapDegrees(expectedPosition.yaw - player.rotationYaw)) > 120.0F
                || Math.abs(expectedPosition.pitch) > 90.0F) return;

        AxisAlignedBB startingBox = player.getEntityBoundingBox();
        int steps = Math.max(1, (int) Math.ceil(distance / 0.08D));
        double reached = 0.0D;
        for (int step = 1; step <= steps; step++) {
            double fraction = (double) step / steps;
            double px = x + dx * fraction;
            double py = y + dy * fraction;
            double pz = z + dz * fraction;
            AxisAlignedBB box = startingBox.offset(px - x, py - y, pz - z);
            if (!destination.getWorldBorder().contains(new BlockPos(px, py, pz))
                    || !hasLoadedFootprint(box)
                    || !destination.getCollisionBoxes(player, box).isEmpty()) break;
            reached = fraction;
        }
        if (reached <= 0.0D) return;

        double px = x + dx * reached;
        double py = y + dy * reached;
        double pz = z + dz * reached;
        player.setPosition(px, py, pz);
        player.rotationYaw = expectedPosition.yaw;
        player.rotationPitch = expectedPosition.pitch;
        // The authorized view has already shown this exact destination motion.
        // Avoid interpolating the camera back through the server's earlier sample.
        player.prevPosX = player.lastTickPosX = px;
        player.prevPosY = player.lastTickPosY = py;
        player.prevPosZ = player.lastTickPosZ = pz;
        player.prevRotationYaw = player.prevRenderArmYaw = player.renderArmYaw = player.rotationYaw;
        player.prevRotationPitch = player.prevRenderArmPitch = player.renderArmPitch = player.rotationPitch;
        player.prevRotationYawHead = player.rotationYawHead = player.rotationYaw;
        player.prevRenderYawOffset = player.renderYawOffset = player.rotationYaw;
    }

    private boolean hasLoadedFootprint(AxisAlignedBB box) {
        int minX = MathHelper.floor(box.minX + 1.0E-4D) >> 4;
        int maxX = MathHelper.floor(box.maxX - 1.0E-4D) >> 4;
        int minZ = MathHelper.floor(box.minZ + 1.0E-4D) >> 4;
        int maxZ = MathHelper.floor(box.maxZ - 1.0E-4D) >> 4;
        for (int chunkX = minX; chunkX <= maxX; chunkX++) {
            for (int chunkZ = minZ; chunkZ <= maxZ; chunkZ++) {
                if (destination.getChunkProvider().getLoadedChunk(chunkX, chunkZ) == null) return false;
            }
        }
        return true;
    }
}
