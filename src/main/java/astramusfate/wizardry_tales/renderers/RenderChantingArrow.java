package astramusfate.wizardry_tales.renderers;

import astramusfate.wizardry_tales.client.ChantClientColor;
import astramusfate.wizardry_tales.entity.projectile.EntityChantingArrow;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

@SideOnly(Side.CLIENT)
public class RenderChantingArrow extends Render<EntityChantingArrow> {
    private final ModelBase model = new ModelChantingArrow();

    public RenderChantingArrow(RenderManager manager) {
        super(manager);
    }

    @Nullable
    @Override
    protected net.minecraft.util.ResourceLocation getEntityTexture(EntityChantingArrow entity) {
        return null;
    }

    @Override
    public void doRender(EntityChantingArrow entity, double x, double y, double z,
                         float entityYaw, float partialTicks) {
        GlStateManager.pushMatrix();
        GlStateManager.disableLighting();
        GlStateManager.disableTexture2D();
        if (entity.hasSecondVoiceTheme()) {
            float[] tint = ChantClientColor.components();
            GlStateManager.color(tint[0], tint[1], tint[2], 1.0F);
        } else {
            GlStateManager.color(0.25F, 0.9F, 1.0F, 1.0F);
        }
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(entity.rotationYaw, 0.0F, -1.0F, 0.0F);
        GlStateManager.rotate(entity.rotationPitch, 0.0F, 0.0F, 1.0F);
        GlStateManager.enableRescaleNormal();
        GlStateManager.scale(0.05625F, 0.05625F, 0.05625F);
        GlStateManager.rotate(45.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.translate(-4.0F, 0.0F, 0.0F);
        model.render(entity, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture2D();
        GlStateManager.disableRescaleNormal();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    private static final class ModelChantingArrow extends ModelBase {
        private final ModelRenderer shaft;
        private final ModelRenderer tip;
        private final ModelRenderer fletching;

        private ModelChantingArrow() {
            textureWidth = 32;
            textureHeight = 32;
            shaft = new ModelRenderer(this);
            shaft.addBox(-8.0F, -1.0F, -1.0F, 20, 2, 2);
            tip = new ModelRenderer(this);
            tip.addBox(10.0F, -2.0F, -2.0F, 6, 4, 4);
            fletching = new ModelRenderer(this);
            fletching.addBox(-8.0F, -2.0F, -0.5F, 3, 4, 1);
            fletching.addBox(-8.0F, -0.5F, -2.0F, 3, 1, 4);
        }

        @Override
        public void render(net.minecraft.entity.Entity entity, float limbSwing, float limbSwingAmount,
                           float ageInTicks, float netHeadYaw, float headPitch, float scale) {
            shaft.render(scale);
            tip.render(scale);
            fletching.render(scale);
        }
    }
}
