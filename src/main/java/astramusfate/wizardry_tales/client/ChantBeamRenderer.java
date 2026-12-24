package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.WizardryTales;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;


/** Draws an extra, translucent beam layer. Blocks and entities keep their ordinary renderers. */
public final class ChantBeamRenderer {
    private static final Logger LOGGER = LogManager.getLogger(WizardryTales.MODID);
    private static boolean warnedRenderFailure;

    @SubscribeEvent public void render(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.getRenderViewEntity() == null) return;
        for (ChantBeamClientManager.BeamState state : ChantBeamClientManager.states()) {
            Entity entity = mc.world.getEntityByID(state.casterEntityId);
            if (!(entity instanceof EntityPlayer) || entity.isDead || entity.isInvisible()) continue;
            EntityPlayer caster = (EntityPlayer) entity;
            if (mc.getRenderViewEntity().getDistance(caster) > Tales.chanting.beamVisualTrackingDistance) continue;
            Vec3d endpoint = state.getEndpoint(event.getPartialTicks());
            if (endpoint == null) continue;
            float fade = state.getWidthFade(event.getPartialTicks());
            if (fade <= 0.002F) continue;
            Vec3d start = getBeamHandPosition(caster, event.getPartialTicks(), mc);
            if (start == null) continue;
            net.minecraft.util.math.RayTraceResult obstruction =
                    mc.world.rayTraceBlocks(start, endpoint, false, true, false);
            if (obstruction != null && obstruction.hitVec != null) endpoint = obstruction.hitVec;
            try {
                draw(start, endpoint, state, fade, caster.ticksExisted + event.getPartialTicks(),
                        mc.getRenderManager().viewerPosX, mc.getRenderManager().viewerPosY,
                        mc.getRenderManager().viewerPosZ);
            } catch (RuntimeException failure) {
                warnRenderFailure(failure);
            }
        }
    }

    /**
     * The remote player's model is rotated around body yaw and then the casting arm
     * is rotated at its shoulder. Reconstruct that arm endpoint so the world-space
     * beam begins at the visible palm instead of the head/look-vector approximation.
     */
    private static Vec3d getBeamHandPosition(EntityPlayer player, float partialTicks, Minecraft mc) {
        if (player == mc.player && mc.gameSettings.thirdPersonView == 0) {
            Vec3d circle = VoiceChantCircleRenderer.getCastingHandPosition(player, partialTicks);
            return circle == null ? null : circle.subtract(player.getLook(partialTicks).normalize()
                    .scale(VoiceChantSettings.circleDistance));
        }

        float progress = VoiceChantVisualManager.armProgress(player, partialTicks);
        float yaw = interpolateAngle(player.prevRenderYawOffset, player.renderYawOffset, partialTicks);
        float headYaw = interpolateAngle(player.prevRotationYawHead, player.rotationYawHead, partialTicks);
        float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * partialTicks;
        float yawDelta = MathHelper.wrapDegrees(headYaw - yaw);
        float breathing = MathHelper.sin(player.ticksExisted * 0.13F + partialTicks * 0.13F) * 0.018F;
        boolean rightHand = player.getPrimaryHand() == EnumHandSide.RIGHT;
        float side = rightHand ? 1.0F : -1.0F;

        float armX = -1.20F + pitch * ((float) Math.PI / 180.0F) * 0.72F + breathing;
        float armY = MathHelper.clamp(yawDelta * ((float) Math.PI / 180.0F) * 0.55F, -0.75F, 0.75F);
        float armZ = -side * 0.10F;
        armX *= progress;
        armY *= progress;
        armZ *= progress;

        // ModelBiped hand endpoint: 10 pixels down from the shoulder pivot.
        double vx = 0.0D, vy = 10.0D / 16.0D, vz = 0.0D;
        double cosX = Math.cos(armX), sinX = Math.sin(armX);
        double nextY = vy * cosX - vz * sinX;
        double nextZ = vy * sinX + vz * cosX;
        vy = nextY; vz = nextZ;
        double cosY = Math.cos(armY), sinY = Math.sin(armY);
        double nextX = vx * cosY + vz * sinY;
        nextZ = -vx * sinY + vz * cosY;
        vx = nextX; vz = nextZ;
        double cosZ = Math.cos(armZ), sinZ = Math.sin(armZ);
        nextX = vx * cosZ - vy * sinZ;
        nextY = vx * sinZ + vy * cosZ;
        vx = nextX; vy = nextY;

        // RenderLivingBase mirrors the biped model with scale(-1, -1, 1) and
        // offsets its 24-pixel model origin by 1.5 blocks. Convert the model
        // endpoint and shoulder pivot through that same transform before body yaw.
        double pivotX = rightHand ? -5.0D / 16.0D : 5.0D / 16.0D;
        vx = -(vx + pivotX);
        vy = 1.5D - (2.0D / 16.0D + vy);
        double bodyRadians = Math.toRadians(180.0F - yaw);
        double cosBody = Math.cos(bodyRadians), sinBody = Math.sin(bodyRadians);
        double worldX = vx * cosBody + vz * sinBody;
        double worldZ = -vx * sinBody + vz * cosBody;

        double x = player.lastTickPosX + (player.posX - player.lastTickPosX) * partialTicks;
        double y = player.lastTickPosY + (player.posY - player.lastTickPosY) * partialTicks;
        double z = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partialTicks;
        return new Vec3d(x + worldX, y + vy, z + worldZ);
    }

    private static float interpolateAngle(float previous, float current, float partialTicks) {
        return previous + MathHelper.wrapDegrees(current - previous) * partialTicks;
    }

    private static void draw(Vec3d worldStart, Vec3d worldEnd, ChantBeamClientManager.BeamState state,
                             float fade, float ticks, double viewX, double viewY, double viewZ) {
        Vec3d delta = worldEnd.subtract(worldStart);
        double length = delta.lengthVector();
        if (length < 0.05D) return;
        Vec3d direction = delta.scale(1.0D / length);
        // Stop just short of the hit surface to avoid drawing translucent
        // ribbons coplanar with the block face and washing it out.
        double surfaceGap = Math.min(0.035D, length * 0.05D);
        Vec3d clippedEnd = worldEnd.subtract(direction.scale(surfaceGap));
        length = worldStart.distanceTo(clippedEnd);
        if (length < 0.05D) return;
        Vec3d basisA = direction.crossProduct(new Vec3d(0.0D, 1.0D, 0.0D));
        if (basisA.lengthVector() < 0.001D) basisA = direction.crossProduct(new Vec3d(1.0D, 0.0D, 0.0D));
        basisA = basisA.normalize();
        Vec3d basisB = direction.crossProduct(basisA).normalize();
        Vec3d start = worldStart.subtract(viewX, viewY, viewZ);
        Vec3d end = clippedEnd.subtract(viewX, viewY, viewZ);

        float base = (float) Math.max(0.012D, Math.min(0.12D, Tales.chanting.beamVisualThickness))
                * state.getVisualScale();
        float[] color = color(state.getPower());
        // Raw GL calls only inside this scope: do not desynchronize GlStateManager's
        // cached state, borrow the world tessellator, or change the depth buffer.
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE,
                    GL11.GL_ZERO, GL11.GL_ONE);
            // Preserve framebuffer alpha, including when a shader uses it.
            GL11.glColorMask(true, true, true, false);
            GL11.glBegin(GL11.GL_QUADS);
            try {
                drawRibbon(start, end, basisA, base * 2.2F * fade, color, 0.10F * fade);
                drawRibbon(start, end, basisB, base * 2.2F * fade, color, 0.10F * fade);
                drawRibbon(start, end, basisA, base * fade, color, 0.30F * fade);
                drawRibbon(start, end, basisB, base * fade, color, 0.30F * fade);
                drawRibbon(start, end, basisA, base * 0.38F * fade,
                        new float[]{1.0F, 0.91F, 0.58F}, 0.65F * fade);
                drawRibbon(start, end, basisB, base * 0.38F * fade,
                        new float[]{1.0F, 0.91F, 0.58F}, 0.65F * fade);
            } finally {
                GL11.glEnd();
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static void warnRenderFailure(RuntimeException failure) {
        if (!warnedRenderFailure) {
            warnedRenderFailure = true;
            LOGGER.warn("The Chanting Beam render pass failed; skipped its cosmetic beam.", failure);
        }
    }

    private static void drawRibbon(Vec3d start, Vec3d end, Vec3d side, float halfWidth,
                                   float[] rgb, float alpha) {
        if (halfWidth <= 0.0001F || alpha <= 0.001F) return;
        Vec3d offset = side.scale(halfWidth);
        vertex(start.add(offset), rgb, alpha);
        vertex(start.subtract(offset), rgb, alpha);
        vertex(end.subtract(offset), rgb, alpha);
        vertex(end.add(offset), rgb, alpha);
    }

    private static void vertex(Vec3d p, float[] rgb, float alpha) {
        GL11.glColor4f(rgb[0], rgb[1], rgb[2], Math.max(0.0F, Math.min(1.0F, alpha)));
        GL11.glVertex3d(p.x, p.y, p.z);
    }

    private static float[] color(String power) {
        if ("freeze".equals(power)) return new float[]{0.47F, 0.84F, 1.0F};
        if ("heal".equals(power) || "grow".equals(power) || "saturate".equals(power)) return new float[]{0.72F, 1.0F, 0.42F};
        if ("rust".equals(power)) return new float[]{0.82F, 0.39F, 0.16F};
        if ("extinguish".equals(power)) return new float[]{0.42F, 0.93F, 1.0F};
        if ("undo_magic".equals(power) || "vaporize".equals(power)) return new float[]{0.77F, 0.66F, 1.0F};
        if ("light".equals(power) || "illuminate".equals(power) || "thunder".equals(power)) return new float[]{1.0F, 0.96F, 0.68F};
        return ChantClientColor.components();
    }

}
