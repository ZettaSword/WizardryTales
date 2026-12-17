package astramusfate.wizardry_tales.renderers.familiar;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.entity.familiar.EntityFamiliarCat;
import astramusfate.wizardry_tales.renderers.model.familiar.ModelFamCat;

import javax.annotation.Nonnull;

@SideOnly(Side.CLIENT)
public class RenderCatFamiliar extends RenderLiving<EntityFamiliarCat> {

    public static final ResourceLocation texture = new ResourceLocation(WizardryTales.MODID, "textures/entity/cat/black.png");

    public RenderCatFamiliar(RenderManager renderManager) {
        super(renderManager, new ModelFamCat(), 0.2F);
    }

    @Override
    protected ResourceLocation getEntityTexture(@Nonnull EntityFamiliarCat cat) {
        return texture;
    }

    protected void preRenderCallback(@Nonnull EntityFamiliarCat entitylivingbaseIn, float partialTickTime) {
        super.preRenderCallback(entitylivingbaseIn, partialTickTime);

        if (entitylivingbaseIn.isTamed()) {
            if (entitylivingbaseIn.getHealth() <= 0.5f * entitylivingbaseIn.getMaxHealth())
                GlStateManager.scale(0.8F, 0.8F, 0.8F);
            else
                GlStateManager.scale(1.0F, 1.0F, 1.0F);
        }
    }
}
