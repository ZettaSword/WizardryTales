package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.entity.construct.EntityChantPortal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

import java.nio.FloatBuffer;

/** Freeze-textured portal frame used during opening and closing, without particles or decorative shapes. */
public final class PortalTransitionRenderer {
    private static final ResourceLocation VEIL_TEXTURE = new ResourceLocation(WizardryTales.MODID,
            "textures/misc/frost_coating.png");
    private static final double APERTURE_SCALE = 0.87D;
    private static final int SEGMENTS = 96;

    private PortalTransitionRenderer() { }

    public static void render(EntityChantPortal portal, double radiusX, double radiusY, float partialTicks) {
        if (portal == null || radiusX <= 0.0D || radiusY <= 0.0D) return;
        float opening = clamp(portal.getOpenProgress(partialTicks));
        float transition = portal.isClosing() ? clamp(portal.getCloseProgress(partialTicks)) : 1.0F - opening;
        boolean reduced = astramusfate.wizardry_tales.data.Tales.chanting.chantVisualReducedFlashing;
        float alpha = (reduced ? 0.34F : 0.44F) + transition * (reduced ? 0.18F : 0.30F);
        if (alpha <= 0.005F) return;
        float tintRed = portal.isPending() ? 0.58F : 1.0F;
        float tintGreen = portal.isPending() ? 0.78F : 1.0F;
        float tintBlue = 1.0F;

        // Render outside the aperture edge. The old full-surface fan tinted the
        // destination view and exposed its triangular UV seams as red wedges.
        double outerRadiusX = radiusX / APERTURE_SCALE;
        double outerRadiusY = radiusY / APERTURE_SCALE;

        int previousActiveTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        int previousBinding = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        boolean textureEnabled = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean blendEnabled = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean cullEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean lightingEnabled = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean alphaEnabled = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean depthEnabled = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        FloatBuffer previousColor = BufferUtils.createFloatBuffer(16);
        GL11.glGetFloat(GL11.GL_CURRENT_COLOR, previousColor);
        float oldRed = previousColor.get(0);
        float oldGreen = previousColor.get(1);
        float oldBlue = previousColor.get(2);
        float oldAlpha = previousColor.get(3);
        BufferBuilder buffer = null;
        boolean drawing = false;

        try {
            GlStateManager.enableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                    GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.enableDepth();
            GlStateManager.depthMask(false);
            GlStateManager.disableCull();
            GlStateManager.disableLighting();
            GlStateManager.disableAlpha();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            Minecraft.getMinecraft().getTextureManager().bindTexture(VEIL_TEXTURE);

            buffer = Tessellator.getInstance().getBuffer();
            buffer.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_TEX_COLOR);
            drawing = true;
            for (int i = 0; i <= SEGMENTS; i++) {
                double angle = Math.PI * 2.0D * i / SEGMENTS;
                double nx = Math.cos(angle);
                double ny = Math.sin(angle);
                double u = (double) i / SEGMENTS * 8.0D;
                buffer.pos(nx * outerRadiusX, ny * outerRadiusY, -0.018D).tex(u, 0.0D)
                        .color(tintRed, tintGreen, tintBlue, alpha).endVertex();
                buffer.pos(nx * radiusX, ny * radiusY, -0.018D).tex(u, 1.0D)
                        .color(tintRed, tintGreen, tintBlue, alpha).endVertex();
            }
            Tessellator.getInstance().draw();
            drawing = false;
        } catch (RuntimeException ignored) {
            // This optional textured overlay must not interfere with world rendering.
        } finally {
            if (drawing && buffer != null) {
                try { buffer.finishDrawing(); } catch (RuntimeException ignored) { }
                try { buffer.reset(); } catch (RuntimeException ignored) { }
            }
            GlStateManager.bindTexture(previousBinding);
            GL13.glActiveTexture(previousActiveTexture);
            GlStateManager.setActiveTexture(previousActiveTexture);
            GlStateManager.tryBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            GlStateManager.depthMask(depthWrite);
            if (depthEnabled) GlStateManager.enableDepth(); else GlStateManager.disableDepth();
            if (lightingEnabled) GlStateManager.enableLighting(); else GlStateManager.disableLighting();
            if (cullEnabled) GlStateManager.enableCull(); else GlStateManager.disableCull();
            if (alphaEnabled) GlStateManager.enableAlpha(); else GlStateManager.disableAlpha();
            if (blendEnabled) GlStateManager.enableBlend(); else GlStateManager.disableBlend();
            if (textureEnabled) GlStateManager.enableTexture2D(); else GlStateManager.disableTexture2D();
            GlStateManager.color(oldRed, oldGreen, oldBlue, oldAlpha);
        }
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
