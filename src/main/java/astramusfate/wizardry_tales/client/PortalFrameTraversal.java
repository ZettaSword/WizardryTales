package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.chanting.PortalTransform;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.entity.construct.EntityChantPortal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.multiplayer.WorldClient;

/** Samples the actual player eye, never the offset third-person camera. Runs
 * once before the ordinary frame, never inside the portal's secondary pass. */
public final class PortalFrameTraversal {
    private static final long LIMIT = 300_000_000L;
    private static final long AUTHORIZED_LIMIT = 5_000_000_000L;
    private static long sampledLease, previousTime, crossedAt;
    private static long authorizedTransition;
    private static Vec3d previous;
    private static int side;
    private static boolean blocked;
    private static int frames;
    private static PortalTransform crossing;

    private PortalFrameTraversal() { }

    public static void renderWorldFrame(Object renderer, float partialTicks, long deadline) {
        EntityRenderer main = (EntityRenderer) renderer;
        Minecraft mc = Minecraft.getMinecraft();
        PortalRemoteView view = PortalViewRenderer.currentView();
        boolean authorized = view != null && authorizedTransition > 0L
                && System.nanoTime() - crossedAt <= AUTHORIZED_LIMIT
                && GuiDimensionTransition.isDepartingWorld(mc.world == null
                ? Integer.MIN_VALUE : mc.world.provider.getDimension())
                && view.isSourceWorld(mc.world) && mc.player != null && mc.player.world == mc.world;
        if (view == null || mc.world == null || mc.player == null || mc.entityRenderer != main
                || !Tales.chanting.portalFramePrediction || !PortalWorldSwitch.compatible(mc)
                || GuiDimensionTransition.isPortalTransitionArmed() && !authorized) {
            if (sampledLease != 0L) reset("view ended");
        } else {
            if (!authorized) sample(mc, view, partialTicks);
            if (side != 0) {
                if (canRender(mc, view, partialTicks)
                        && PortalViewRenderer.renderCrossingFrame(mc, view, crossing, partialTicks, deadline)) {
                    frames++;
                    return;
                }
                finish("exit obstructed or unavailable");
            }
        }
        main.renderWorld(partialTicks, deadline);
    }

    static boolean showingExit() {
        return side != 0 && frames > 0 && System.nanoTime() - crossedAt
                <= (authorizedTransition > 0L ? AUTHORIZED_LIMIT : LIMIT);
    }

    static ExpectedPosition captureExpectedPosition(Minecraft mc, WorldClient destination, long transition) {
        PortalRemoteView view = PortalViewRenderer.currentView();
        if (view == null || authorizedTransition != transition || sampledLease != view.lease
                || side == 0 || crossing == null || destination != view.world
                || mc.world == null || !view.isSourceWorld(mc.world)
                || mc.world.provider.getDimension() == destination.provider.getDimension()
                || mc.player == null || mc.player.world != mc.world
                || System.nanoTime() - crossedAt > AUTHORIZED_LIMIT) return null;
        EntityPlayerSP player = mc.player;
        PortalTransform.Vector mapped = crossing.mapEntityCenter(player.posX, player.posY, player.posZ,
                player.height, side).add(crossing.exitNormal.scale(side * (player.width * 0.5D + 0.25D)));
        float[] look = crossing.mapLook(player.rotationYaw, player.rotationPitch);
        return new ExpectedPosition(
                mapped.x, mapped.y - player.height * 0.5D, mapped.z, look[0], look[1]);
    }

    static final class ExpectedPosition {
        final double x, y, z;
        final float yaw, pitch;

        ExpectedPosition(double x, double y, double z, float yaw, float pitch) {
            this.x = x; this.y = y; this.z = z;
            this.yaw = yaw; this.pitch = pitch;
        }
    }

    private static boolean canRender(Minecraft mc, PortalRemoteView view, float partial) {
        Vec3d eye = mc.player.getPositionEyes(partial);
        PortalTransform.Vector mappedEye = crossing.mapPoint(eye.x, eye.y, eye.z);
        BlockPos position = new BlockPos(mappedEye.x, mappedEye.y, mappedEye.z);
        if (!view.hasReceived(position.getX() >> 4, position.getZ() >> 4)
                || !PortalClientWorldManager.hasChunk(view.world, position)
                || !view.world.getWorldBorder().contains(position)
                || view.world.getBlockState(position).isOpaqueCube()) return false;
        EntityPlayerSP p = mc.player;
        PortalTransform.Vector mappedCenter = crossing.mapEntityCenter(p.posX, p.posY, p.posZ, p.height, side)
                .add(crossing.exitNormal.scale(side * (p.width * 0.5D + 0.25D)));
        PortalTransform.Vector mappedFeet = new PortalTransform.Vector(mappedCenter.x,
                mappedCenter.y - p.height * 0.5D, mappedCenter.z);
        return view.world.getCollisionBoxes(null, p.getEntityBoundingBox()
                .offset(mappedFeet.x - p.posX, mappedFeet.y - p.posY, mappedFeet.z - p.posZ)).isEmpty();
    }

    private static void sample(Minecraft mc, PortalRemoteView view, float partial) {
        EntityPlayerSP player = mc.player;
        Entity entity = mc.world.getEntityByID(view.portal);
        if (view.lease != sampledLease) {
            reset("subscription changed");
            sampledLease = view.lease;
        }
        if (!(entity instanceof EntityChantPortal) || player.world != mc.world
                || player.dimension == view.world.provider.getDimension()
                || mc.getRenderViewEntity() != player || mc.currentScreen != null || mc.isGamePaused()
                || player.isRiding() || player.isBeingRidden() || player.isPlayerSleeping()
                || player.openContainer != player.inventoryContainer || mc.playerController == null
                || mc.playerController.getIsHittingBlock() || player.isHandActive()
                || player.timeUntilPortal > 0 || !player.isEntityAlive()
                || !view.eligible((EntityChantPortal) entity)) {
            reset("ineligible or rejected");
            return;
        }
        EntityChantPortal portal = (EntityChantPortal) entity;
        double range = 5.0D + Math.max(portal.width, portal.height);
        if (player.getDistanceSq(portal) > range * range) {
            reset("left portal");
            return;
        }
        long now = System.nanoTime();
        Vec3d eye = player.getPositionEyes(partial);
        Vec3d from = previous;
        long dt = now - previousTime;
        previous = eye;
        previousTime = now;
        if (from == null || dt > LIMIT || from.squareDistanceTo(eye) > 16.0D) {
            finish("movement discontinuity");
            return;
        }

        PortalTransform transform = portal.travelTransform();
        if (side != 0) {
            if (side * transform.side(eye.x, eye.y, eye.z) > 0.0D) finish("reversed");
            else if (now - crossedAt > LIMIT) finish("confirmation timeout");
            return;
        }
        if (blocked) {
            if (Math.abs(transform.side(eye.x, eye.y, eye.z)) > 1.0D) blocked = false;
            return;
        }
        int entry = transform.playerCrossing(from.x, from.y, from.z, eye.x, eye.y, eye.z,
                player.getEyeHeight() - player.height * 0.5D, portal.width, portal.height, portal.getOpenProgress(partial));
        if (entry == 0) return;
        BlockPos exit = portal.getDestinationPosition();
        if (!PortalViewRenderer.isPreparedWorldForPromotion(view.world, portal.getDestinationDimension(), view.portal, exit)
                || !PortalClientWorldManager.hasPreparedExitArea(view.world, exit)
                || !PortalWorldSwitch.hasGeometry(PortalViewRenderer.rendererFor(view.world), view.world, exit)) return;
        crossing = transform;
        side = entry;
        crossedAt = now;
        frames = 0;
    }

    static void confirm(int portal, int dimension, long transition) {
        PortalRemoteView view = PortalViewRenderer.currentView();
        boolean matches = view != null && sampledLease == view.lease && view.portal == portal
                && view.world.provider.getDimension() == dimension && side != 0 && crossing != null;
        if (matches) {
            authorizedTransition = transition;
        } else {
            reset("different transfer or no sampled crossing");
        }
    }

    private static void finish(String reason) {
        if (side == 0) return;
        side = 0;
        crossing = null;
        authorizedTransition = 0L;
        blocked = true;
        crossedAt = 0;
    }

    static void reset(String reason) {
        finish(reason);
        sampledLease = 0;
        previous = null;
        previousTime = 0L;
        blocked = false;
    }
}
