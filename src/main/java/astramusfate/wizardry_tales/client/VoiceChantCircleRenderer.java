package astramusfate.wizardry_tales.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.util.Collection;

/** Additional, transparent voice-circle geometry. It never replaces a world or entity model. */
public final class VoiceChantCircleRenderer {
    private static final ResourceLocation OUTER = texture("casting_circle_outer");
    private static final ResourceLocation INNER = texture("casting_circle_inner");
    private static final ResourceLocation RUNES = texture("casting_circle_runes");
    private static final ResourceLocation CORE = texture("casting_circle_core");
    private static final ResourceLocation RELEASE = texture("casting_release_ring");
    private static final ResourceLocation ENERGY = texture("casting_energy");

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("wizardry_tales", "textures/chanting/voice/" + name + ".png");
    }

    @SubscribeEvent
    public void renderWorld(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) return;
        VoiceChantSettings.load();
        if (!VoiceChantSettings.magicCircle) return;
        Collection<VoiceChantVisualManager.VisualState> states = VoiceChantVisualManager.renderableStates();
        for (VoiceChantVisualManager.VisualState state : states) {
            Entity entity = state.local ? mc.player : mc.world.getEntityByID(state.entityId);
            if (!(entity instanceof EntityPlayer) || entity.isDead || entity.isInvisible()) continue;
            EntityPlayer player = (EntityPlayer) entity;
            float distanceLimit = VoiceChantSettings.remoteVisualDistance;
            if (!state.local && (!VoiceChantSettings.thirdPersonAnimation
                    || mc.getRenderViewEntity() == null
                    || mc.getRenderViewEntity().getDistance(player) > distanceLimit)) continue;
            if (state.local && mc.gameSettings.thirdPersonView != 0 && !VoiceChantSettings.thirdPersonAnimation) continue;
            float progress = state.getCircleProgress(event.getPartialTicks());
            int pulseTicks = state.getPulseTicks();
            if (progress <= 0.002F && pulseTicks <= 0) continue;
            renderCircle(player, state, event.getPartialTicks(), mc.getRenderManager().viewerPosX,
                    mc.getRenderManager().viewerPosY, mc.getRenderManager().viewerPosZ);
        }
    }

    private void renderCircle(EntityPlayer player, VoiceChantVisualManager.VisualState state,
                              float partialTicks, double viewX, double viewY, double viewZ) {
        Minecraft mc = Minecraft.getMinecraft();
        float progress = state.getCircleProgress(partialTicks);
        float arm = state.getArmProgress(partialTicks);
        float ticks = player.ticksExisted + partialTicks;
        Vec3d look = player.getLook(partialTicks).normalize();
        Vec3d center = getCastingHandPosition(player, partialTicks);
        if (center == null) return;
        float yaw = (float) Math.toDegrees(Math.atan2(look.x, look.z));
        float pitch = (float) -Math.toDegrees(Math.asin(MathHelper.clamp((float) look.y, -1.0F, 1.0F)));
        float radius = VoiceChantSettings.circleDiameter * 0.5F;
        float pulse = state.getPulseTicks() > 0
                ? (1.0F - state.getPulseTicks() / (VoiceChantSettings.reducedFlashing ? 5.0F : 10.0F)) : 0.0F;
        float alpha = VoiceChantSettings.circleOpacity * Math.max(progress, pulse * 0.8F);
        float audio = state.getIntensity();
        float beamCharge = state.getBeamChargeProgress(partialTicks);
        float brightness = Math.min(1.0F, VoiceChantSettings.emissiveIntensity
                + audio * VoiceChantSettings.voiceReactiveBrightness + pulse * VoiceChantSettings.releaseIntensity
                + beamCharge * 0.22F);
        float reactiveScale = 1.0F + audio * VoiceChantSettings.voiceReactiveIntensity * 0.08F
                + beamCharge * 0.05F;
        int color = VoiceChantSettings.circleColor;
        float red = ((color >> 16) & 255) / 255.0F;
        float green = ((color >> 8) & 255) / 255.0F;
        float blue = (color & 255) / 255.0F;

        boolean wasBlend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean wasCull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean wasLighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean wasDepthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int oldSrcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        int oldDstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int oldSrcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        int oldDstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        float oldLightX = OpenGlHelper.lastBrightnessX;
        float oldLightY = OpenGlHelper.lastBrightnessY;

        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(center.x - viewX, center.y - viewY, center.z - viewZ);
            GlStateManager.rotate(yaw, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(pitch, 1.0F, 0.0F, 0.0F);
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE,
                    GL11.GL_ONE, GL11.GL_ONE);
            GlStateManager.depthMask(false);
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

            float grow = Math.max(0.03F, progress) * reactiveScale;
            float layerAlpha = alpha * brightness;
            float outerReveal = clamp(progress * 1.35F);
            float innerReveal = clamp((progress - 0.10F) / 0.90F);
            float runeReveal = clamp((progress - 0.27F) / 0.73F);
            float coreReveal = clamp((progress - 0.52F) / 0.48F);
            drawTexture(OUTER, radius * grow * Math.max(0.05F, outerReveal), layerAlpha * 0.58F * outerReveal,
                    red, green, blue, ticks * VoiceChantSettings.circleRotationSpeed);
            drawTexture(INNER, radius * grow * Math.max(0.05F, innerReveal), layerAlpha * 0.72F * innerReveal,
                    red, green, blue, -ticks * VoiceChantSettings.circleRotationSpeed * 0.62F);
            drawTexture(RUNES, radius * grow, layerAlpha * (0.62F + audio * 0.2F) * runeReveal,
                    red, green, blue, ticks * VoiceChantSettings.circleRotationSpeed * 0.32F);
            drawTexture(CORE, radius * grow, layerAlpha * 0.56F * coreReveal,
                    red, green, blue, -ticks * VoiceChantSettings.circleRotationSpeed * 0.18F);
            if (audio > 0.04F || beamCharge > 0.02F) drawTexture(ENERGY,
                    radius * grow * (0.32F + beamCharge * 0.12F),
                    layerAlpha * Math.max(audio * 0.55F, beamCharge * 0.78F), red, green, blue,
                    ticks * VoiceChantSettings.circleRotationSpeed * (1.2F + audio + beamCharge * 0.35F));
            // A concentrated golden core gathers at the palm while the partial transcript
            // identifies a Beam chant. The server casts only after B is released.
            if (beamCharge > 0.02F) {
                drawChargeOrb(radius, layerAlpha, beamCharge, ticks);
            }
            if (pulse > 0.0F) {
                float releaseScale = 1.0F + pulse * 0.85F;
                drawTexture(RELEASE, radius * releaseScale, VoiceChantSettings.releaseIntensity * (1.0F - pulse) * 0.9F,
                        red, green, blue, -ticks * 12.0F);
            }
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.tryBlendFuncSeparate(oldSrcRgb, oldDstRgb, oldSrcAlpha, oldDstAlpha);
            GlStateManager.depthMask(wasDepthMask);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, oldLightX, oldLightY);
            if (wasBlend) GlStateManager.enableBlend(); else GlStateManager.disableBlend();
            if (wasCull) GlStateManager.enableCull(); else GlStateManager.disableCull();
            if (wasLighting) GlStateManager.enableLighting(); else GlStateManager.disableLighting();
        }
    }

    /** Shared palm position for the hand-attached circle and the beam's visual origin. */
    public static Vec3d getCastingHandPosition(EntityPlayer player, float partialTicks) {
        if (player == null) return null;
        Minecraft mc = Minecraft.getMinecraft();
        float arm = VoiceChantVisualManager.armProgress(player, partialTicks);
        Vec3d look = player.getLook(partialTicks).normalize();
        Vec3d right = look.crossProduct(new Vec3d(0.0D, 1.0D, 0.0D)).normalize();
        double handSign = player.getPrimaryHand() == EnumHandSide.RIGHT ? 1.0D : -1.0D;
        double x = player.prevPosX + (player.posX - player.prevPosX) * partialTicks;
        double y = player.prevPosY + (player.posY - player.prevPosY) * partialTicks;
        double z = player.prevPosZ + (player.posZ - player.prevPosZ) * partialTicks;
        double palmHeight = player.getEyeHeight() - 0.38D + 0.16D * arm;
        double forward = 0.30D + 0.30D * arm + VoiceChantSettings.circleDistance;
        double side = 0.15D + 0.23D * arm;
        if (player == mc.player && mc.gameSettings.thirdPersonView == 0) {
            palmHeight = player.getEyeHeight() - 0.42D + 0.18D * arm;
            forward = 0.40D + 0.24D * arm + VoiceChantSettings.circleDistance;
            side = 0.26D + 0.13D * arm;
        }
        palmHeight -= 0.15D;
        return new Vec3d(x, y + palmHeight, z).add(look.scale(forward)).add(right.scale(side * handSign));
    }

    private static void drawTexture(ResourceLocation texture, float radius, float alpha,
                                    float red, float green, float blue, float rotation) {
        if (alpha <= 0.001F || radius <= 0.001F) return;
        GlStateManager.pushMatrix();
        try {
            GlStateManager.rotate(rotation, 0.0F, 0.0F, 1.0F);
            Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
            GlStateManager.color(Math.min(1.0F, red * 1.12F), Math.min(1.0F, green * 1.08F),
                    Math.min(1.0F, blue * 1.08F), Math.min(1.0F, alpha));
            BufferBuilder buffer = Tessellator.getInstance().getBuffer();
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            buffer.pos(-radius, -radius, 0.0008D).tex(0.0D, 1.0D).endVertex();
            buffer.pos(radius, -radius, 0.0008D).tex(1.0D, 1.0D).endVertex();
            buffer.pos(radius, radius, 0.0008D).tex(1.0D, 0.0D).endVertex();
            buffer.pos(-radius, radius, 0.0008D).tex(0.0D, 0.0D).endVertex();
            Tessellator.getInstance().draw();
        } finally {
            GlStateManager.popMatrix();
        }
    }

    /** Crossed translucent planes make the Beam's palm charge visible from any angle. */
    private static void drawChargeOrb(float radius, float alpha, float charge, float ticks) {
        float breathe = 0.94F + 0.06F * (float) Math.sin(ticks * 0.32F);
        float orbRadius = radius * (0.28F + charge * 0.20F) * breathe;
        float orbAlpha = alpha * (0.72F + charge * 0.28F);
        float spin = -ticks * VoiceChantSettings.circleRotationSpeed * 1.8F;

        drawTexture(CORE, orbRadius, orbAlpha, 1.0F, 0.91F, 0.57F, spin);
        GlStateManager.pushMatrix();
        try {
            GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
            drawTexture(ENERGY, orbRadius * 1.28F, orbAlpha * 0.78F,
                    1.0F, 0.74F, 0.24F, -spin * 0.72F);
        } finally {
            GlStateManager.popMatrix();
        }
        GlStateManager.pushMatrix();
        try {
            GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
            drawTexture(CORE, orbRadius * 0.92F, orbAlpha * 0.88F,
                    1.0F, 0.96F, 0.76F, spin * 0.55F);
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private static float clamp(float value) { return Math.max(0.0F, Math.min(1.0F, value)); }

    private static float lerp(float from, float to, float amount) {
        return from + (to - from) * Math.max(0.0F, Math.min(1.0F, amount));
    }
}
