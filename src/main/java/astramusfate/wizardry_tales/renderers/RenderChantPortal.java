package astramusfate.wizardry_tales.renderers;

import astramusfate.wizardry_tales.client.ChantClientColor;
import astramusfate.wizardry_tales.client.PortalViewRenderer;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.entity.construct.EntityChantPortal;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

/** Thin, animated Chanting gateway frame. The opening itself remains unobstructed. */
public class RenderChantPortal extends Render<EntityChantPortal> {
    private static final int RING_SEGMENTS = 96;

    public RenderChantPortal(RenderManager manager) { super(manager); }

    @Override
    public void doRender(EntityChantPortal portal, double x, double y, double z,
                         float entityYaw, float partialTicks) {
        PortalViewRenderer.markPortalRendererCallback(portal);
        boolean nestedPortalView = PortalViewRenderer.isRenderingPortalView();
        boolean visualsEnabled = Tales.chanting.chantVisualsEnabled && Tales.chanting.chantVisualConstructs;
        if (nestedPortalView) return;
        if (!visualsEnabled) {
            super.doRender(portal, x, y, z, entityYaw, partialTicks);
            return;
        }

        boolean texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean depthWrite = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x, y + portal.height * 0.5D, z);
            GlStateManager.rotate(-entityYaw, 0.0F, 1.0F, 0.0F);
            GlStateManager.disableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                    GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.disableCull();
            GlStateManager.disableLighting();
            GlStateManager.depthMask(false);

            float opening = portal.getOpenProgress(partialTicks);
            float closing = portal.getCloseProgress(partialTicks);
            float scale = opening * (portal.isClosing() ? 1.0F - closing : 1.0F);
            if (scale <= 0.001F) return;

            float alpha = scale;
            double time = portal.ticksExisted + partialTicks;
            boolean reduced = Tales.chanting.chantVisualReducedFlashing;
            double pulse = reduced ? 1.0D : 0.94D + 0.06D * Math.sin(time * 0.10D);
            double phase = time * (reduced ? 0.018D : 0.035D);
            float[] color = ChantClientColor.components();
            double radiusX = Math.max(0.05D, portal.width * 0.47D * scale);
            double radiusY = Math.max(0.05D, portal.height * 0.47D * scale);

            // The cached secondary camera view is drawn inside the opening first;
            // the golden filaments and sparks remain in front as the portal rim.
            PortalViewRenderer.renderOpening(portal, x, y, z, entityYaw,
                    radiusX * 0.87D, radiusY * 0.87D);

            // Layer a readable gold core with a restrained halo, instead of relying on hairline outlines.
            drawArc(radiusX, radiusY, 1.035D, 0.105D, 0.0D, Math.PI * 2.0D,
                    RING_SEGMENTS, color, alpha * 0.31F, -0.004D);
            drawArc(radiusX, radiusY, 1.0D, 0.052D, 0.0D, Math.PI * 2.0D,
                    RING_SEGMENTS, color, (float) (alpha * pulse * 0.96D), 0.0D);
            drawArc(radiusX, radiusY, 0.972D, 0.021D, 0.0D, Math.PI * 2.0D,
                    RING_SEGMENTS, color, alpha * 0.82F, 0.002D);

            // Broken inner filaments rotate at different speeds; the portal aperture stays clear.
            drawArc(radiusX, radiusY, 0.91D, 0.020D, phase, Math.PI * 1.27D,
                    54, color, alpha * 0.77F, 0.004D);
            drawArc(radiusX, radiusY, 0.94D, 0.017D, -phase * 0.67D + 2.1D, Math.PI * 0.92D,
                    40, color, alpha * 0.68F, 0.006D);
            drawArc(radiusX, radiusY, 0.87D, 0.014D, phase * 0.42D + 4.2D, Math.PI * 0.58D,
                    28, color, alpha * 0.58F, 0.008D);
            drawRimMarks(radiusX, radiusY, phase, color, alpha);
            drawSparks(radiusX, radiusY, phase, time, color, alpha);
        } finally {
            GlStateManager.depthMask(depthWrite);
            GlStateManager.tryBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            if (lighting) GlStateManager.enableLighting(); else GlStateManager.disableLighting();
            if (cull) GlStateManager.enableCull(); else GlStateManager.disableCull();
            if (blend) GlStateManager.enableBlend(); else GlStateManager.disableBlend();
            if (texture) GlStateManager.enableTexture2D(); else GlStateManager.disableTexture2D();
            GlStateManager.popMatrix();
        }
        super.doRender(portal, x, y, z, entityYaw, partialTicks);
    }

    /** Small radial engravings add structure without placing geometry across the portal opening. */
    private static void drawRimMarks(double radiusX, double radiusY, double phase,
                                     float[] color, float alpha) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        int marks = Tales.chanting.chantVisualReducedFlashing ? 16
                : 16 + Math.max(0, Math.min(4, Tales.chanting.chantVisualQuality)) * 4;
        for (int i = 0; i < marks; i++) {
            double angle = Math.PI * 2.0D * i / marks + phase * 0.12D;
            double dx = Math.cos(angle) * radiusX;
            double dy = Math.sin(angle) * radiusY;
            double length = (i % 4 == 0 ? 0.105D : 0.052D);
            double radialX = Math.cos(angle);
            double radialY = Math.sin(angle);
            double tangentX = -Math.sin(angle);
            double tangentY = Math.cos(angle);
            double centerX = dx * 0.945D;
            double centerY = dy * 0.945D;
            double halfLength = length * 0.5D;
            double halfWidth = i % 4 == 0 ? 0.012D : 0.008D;
            float markAlpha = alpha * (i % 4 == 0 ? 0.86F : 0.58F);
            vertex(buffer, centerX - radialX * halfLength - tangentX * halfWidth,
                    centerY - radialY * halfLength - tangentY * halfWidth, 0.009D, color, markAlpha);
            vertex(buffer, centerX - radialX * halfLength + tangentX * halfWidth,
                    centerY - radialY * halfLength + tangentY * halfWidth, 0.009D, color, markAlpha);
            vertex(buffer, centerX + radialX * halfLength + tangentX * halfWidth,
                    centerY + radialY * halfLength + tangentY * halfWidth, 0.009D, color, markAlpha);
            vertex(buffer, centerX + radialX * halfLength - tangentX * halfWidth,
                    centerY + radialY * halfLength - tangentY * halfWidth, 0.009D, color, markAlpha);
        }
        tessellator.draw();
    }

    /** Draws a ribbon along an elliptical arc. Width is measured in world units. */
    private static void drawArc(double radiusX, double radiusY, double radiusScale, double width,
                                double start, double span, int segments, float[] color,
                                float alpha, double z) {
        if (segments < 2 || alpha <= 0.001F) return;
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i <= segments; i++) {
            double angle = start + span * i / segments;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double nx = cos / Math.max(0.001D, radiusX);
            double ny = sin / Math.max(0.001D, radiusY);
            double normalLength = Math.sqrt(nx * nx + ny * ny);
            nx /= normalLength;
            ny /= normalLength;
            double centerX = cos * radiusX * radiusScale;
            double centerY = sin * radiusY * radiusScale;
            double halfWidth = width * 0.5D;
            vertex(buffer, centerX + nx * halfWidth, centerY + ny * halfWidth, z, color, alpha);
            vertex(buffer, centerX - nx * halfWidth, centerY - ny * halfWidth, z, color, alpha * 0.78F);
        }
        tessellator.draw();
    }

    private static void drawSparks(double radiusX, double radiusY, double phase, double time,
                                  float[] color, float alpha) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        int count = Tales.chanting.chantVisualReducedFlashing ? 8
                : 8 + Math.max(0, Math.min(4, Tales.chanting.chantVisualQuality)) * 2;
        for (int i = 0; i < count; i++) {
            double angle = phase * (i % 2 == 0 ? 1.0D : -0.72D)
                    + Math.PI * 2.0D * i / count;
            double drift = 0.5D + 0.5D * Math.sin(time * 0.14D + i * 2.3D);
            double rx = radiusX * (1.0D + drift * 0.035D);
            double ry = radiusY * (1.0D + drift * 0.035D);
            double cx = Math.cos(angle) * rx;
            double cy = Math.sin(angle) * ry;
            double tx = -Math.sin(angle);
            double ty = Math.cos(angle);
            double length = 0.08D + drift * 0.16D;
            double half = 0.019D;
            float sparkAlpha = alpha * (float) (0.48D + 0.42D * drift);
            vertex(buffer, cx - tx * length - ty * half, cy - ty * length + tx * half,
                    0.010D, color, sparkAlpha);
            vertex(buffer, cx - tx * length + ty * half, cy - ty * length - tx * half,
                    0.010D, color, sparkAlpha);
            vertex(buffer, cx + tx * 0.015D + ty * half, cy + ty * 0.015D - tx * half,
                    0.010D, color, sparkAlpha * 0.7F);
            vertex(buffer, cx + tx * 0.015D - ty * half, cy + ty * 0.015D + tx * half,
                    0.010D, color, sparkAlpha * 0.7F);
        }
        tessellator.draw();
    }

    private static void vertex(BufferBuilder buffer, double x, double y, double z,
                               float[] color, float alpha) {
        int a = (int) (Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
        buffer.pos(x, y, z).color(channel(color[0]), channel(color[1]), channel(color[2]), a).endVertex();
    }

    private static int channel(float value) {
        return (int) (Math.max(0.0F, Math.min(1.0F, value)) * 255.0F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityChantPortal entity) { return null; }
}
