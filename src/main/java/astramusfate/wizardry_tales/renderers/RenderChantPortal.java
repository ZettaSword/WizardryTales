package astramusfate.wizardry_tales.renderers;

import astramusfate.wizardry_tales.client.PortalTransitionRenderer;
import astramusfate.wizardry_tales.client.PortalViewRenderer;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.entity.construct.EntityChantPortal;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

/** A clear portal aperture with a soft textured reveal, without decorative rings, marks, or particles. */
public class RenderChantPortal extends Render<EntityChantPortal> {
    public RenderChantPortal(RenderManager manager) { super(manager); }

    @Override
    public void doRender(EntityChantPortal portal, double x, double y, double z,
                         float entityYaw, float partialTicks) {
        PortalViewRenderer.markPortalRendererCallback(portal);
        if (PortalViewRenderer.isRenderingPortalView()) return;

        boolean visualsEnabled = Tales.chanting.chantVisualsEnabled && Tales.chanting.chantVisualConstructs;
        if (!visualsEnabled) {
            super.doRender(portal, x, y, z, entityYaw, partialTicks);
            return;
        }

        float opening = portal.getOpenProgress(partialTicks);
        float closing = portal.getCloseProgress(partialTicks);
        float scale = opening * (portal.isClosing() ? 1.0F - closing : 1.0F);
        if (scale > 0.001F) {
            double radiusX = Math.max(0.05D, portal.width * 0.47D * scale * 0.87D);
            double radiusY = Math.max(0.05D, portal.height * 0.47D * scale * 0.87D);
            if (PortalViewRenderer.hasView(portal)) {
                PortalViewRenderer.renderOpening(portal, x, y, z, entityYaw,
                        radiusX, radiusY, partialTicks);
            } else {
                GlStateManager.pushMatrix();
                try {
                    GlStateManager.translate(x, y + portal.height * 0.5D, z);
                    GlStateManager.rotate(-entityYaw, 0.0F, 1.0F, 0.0F);
                    PortalTransitionRenderer.render(portal, radiusX, radiusY, partialTicks);
                } finally {
                    GlStateManager.popMatrix();
                }
            }
        }

        super.doRender(portal, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityChantPortal entity) { return null; }
}
