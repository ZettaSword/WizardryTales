package astramusfate.wizardry_tales.renderers.familiar;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import astramusfate.wizardry_tales.entity.familiar.EntityFamiliarSlime;
import astramusfate.wizardry_tales.renderers.model.familiar.ModelFamSlime;
import astramusfate.wizardry_tales.renderers.familiar.LayerFamSlimeGel;

import javax.annotation.Nonnull;

@SideOnly(Side.CLIENT)
public class RenderSlimeFamiliar extends RenderLiving<EntityFamiliarSlime> {
    private static final ResourceLocation SLIME_TEXTURES = new ResourceLocation("textures/entity/slime/slime.png");

    public RenderSlimeFamiliar(RenderManager p_i47193_1_) {
        super(p_i47193_1_, new ModelFamSlime(16), 0.25F);
        this.addLayer(new LayerFamSlimeGel(this));
    }

    public void doRender(EntityFamiliarSlime entity, double x, double y, double z, float entityYaw, float partialTicks) {
        this.shadowSize = 0.25F * (float) entity.getSlimeSize();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    protected void preRenderCallback(EntityFamiliarSlime entitylivingbaseIn, float partialTickTime) {
        GlStateManager.scale(1F, 1F, 1F);
        float f1 = (float) entitylivingbaseIn.getSlimeSize();
        float f2 = (entitylivingbaseIn.prevSquishFactor + (entitylivingbaseIn.squishFactor - entitylivingbaseIn.prevSquishFactor) * partialTickTime) / (f1 * 0.5F + 1.0F);
        float f3 = 1.0F / (f2 + 1.0F);
        GlStateManager.scale(f3 * f1, 1.0F / f3 * f1, f3 * f1);
    }

    protected ResourceLocation getEntityTexture(@Nonnull EntityFamiliarSlime entity) {
        return SLIME_TEXTURES;
    }
}
