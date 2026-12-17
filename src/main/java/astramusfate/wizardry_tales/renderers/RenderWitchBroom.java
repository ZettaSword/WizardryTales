package astramusfate.wizardry_tales.renderers;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.entity.mount.EntityWitchBroom;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/**
 * Renderer for the Witch's Broom mount
 */
@SideOnly(Side.CLIENT)
public class RenderWitchBroom extends Render<EntityWitchBroom> {

    private static final ResourceLocation TEXTURE_WOODEN = new ResourceLocation(WizardryTales.MODID, "textures/entity/witch_broom_wooden.png");
    private static final ResourceLocation TEXTURE_GOLDEN = new ResourceLocation(WizardryTales.MODID, "textures/entity/witch_broom_golden.png");
    private static final ResourceLocation TEXTURE_IRON = new ResourceLocation(WizardryTales.MODID, "textures/entity/witch_broom_iron.png");
    private static final ResourceLocation TEXTURE_DIAMOND = new ResourceLocation(WizardryTales.MODID, "textures/entity/witch_broom_diamond.png");

    private final ModelBase model = new ModelWitchBroom();

    public RenderWitchBroom(RenderManager renderManager) {
        super(renderManager);
        this.shadowSize = 0.4F;
    }

    @Nullable
    @Override
    protected ResourceLocation getEntityTexture(EntityWitchBroom entity) {
        EntityWitchBroom.BroomTier tier = entity.getBroomTier();
        if (tier == EntityWitchBroom.BroomTier.GOLDEN) {
            return TEXTURE_GOLDEN;
        } else if (tier == EntityWitchBroom.BroomTier.IRON) {
            return TEXTURE_IRON;
        } else if (tier == EntityWitchBroom.BroomTier.DIAMOND) {
            return TEXTURE_DIAMOND;
        } else {
            return TEXTURE_WOODEN;
        }
    }

    @Override
    public void doRender(EntityWitchBroom entity, double x, double y, double z, float entityYaw, float partialTicks) {
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + 0.5F, (float) z);
        GlStateManager.rotate(180.0F - entityYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-entity.rotationPitch, 0.0F, 0.0F, 1.0F);
        GlStateManager.scale(-1.0F, -1.0F, 1.0F);

        this.bindEntityTexture(entity);

        if (this.renderOutlines) {
            GlStateManager.enableColorMaterial();
            GlStateManager.enableOutlineMode(this.getTeamColor(entity));
        }

        this.model.render(entity, 0.0F, 0.0F, -0.1F, 0.0F, 0.0F, 0.0625F);

        if (this.renderOutlines) {
            GlStateManager.disableOutlineMode();
            GlStateManager.disableColorMaterial();
        }

        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    /**
     * Simple broom model - a stick with bristles
     */
    @SideOnly(Side.CLIENT)
    public static class ModelWitchBroom extends ModelBase {

        private final ModelRenderer handle;
        private final ModelRenderer bristles;

        public ModelWitchBroom() {
            this.textureWidth = 64;
            this.textureHeight = 32;

            this.handle = new ModelRenderer(this, 0, 0);
            this.handle.addBox(-1.0F, -1.0F, -16.0F, 2, 2, 32);
            this.handle.setRotationPoint(0.0F, 0.0F, 0.0F);

            this.bristles = new ModelRenderer(this, 0, 16);
            this.bristles.addBox(-3.0F, -3.0F, -6.0F, 6, 6, 8);
            this.bristles.setRotationPoint(0.0F, 0.0F, 16.0F);
        }

        @Override
        public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks,
                           float netHeadYaw, float headPitch, float scale) {
            float bob = (float) Math.sin(ageInTicks * 0.1F) * 0.02F;
            this.handle.rotateAngleX = bob;
            this.bristles.rotateAngleX = bob * 2.0F;

            this.handle.render(scale);
            this.bristles.render(scale);
        }
    }
}
