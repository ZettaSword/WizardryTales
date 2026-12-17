package astramusfate.wizardry_tales.renderers;

import astramusfate.wizardry_tales.entity.construct.sigils.EntitySpellCreator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nonnull;

/**
 * Keeps the server-side delay timer invisible to players.
 */
public class RenderDelayedSpell extends Render<EntitySpellCreator> {

    public RenderDelayedSpell(RenderManager renderManager) {
        super(renderManager);
    }

    @Override
    public void doRender(@Nonnull EntitySpellCreator entity, double x, double y, double z,
                         float entityYaw, float partialTicks) {
        // Intentionally invisible.
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySpellCreator entity) {
        return null;
    }
}
