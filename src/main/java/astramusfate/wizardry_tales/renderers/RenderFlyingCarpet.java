package astramusfate.wizardry_tales.renderers;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.entity.mount.EntityFlyingCarpet;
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
 * Simple renderer for the Flying Carpet mount
 */
@SideOnly(Side.CLIENT)
public class RenderFlyingCarpet extends Render<EntityFlyingCarpet> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(WizardryTales.MODID, "textures/entity/flying_carpet.png");
    private final ModelBase model = new ModelFlyingCarpet();

    public RenderFlyingCarpet(RenderManager renderManager) {
        super(renderManager);
        this.shadowSize = 0.96F;
    }

    @Nullable
    @Override
    protected ResourceLocation getEntityTexture(EntityFlyingCarpet entity) {
        return TEXTURE;
    }

    @Override
    public void doRender(EntityFlyingCarpet entity, double x, double y, double z, float entityYaw, float partialTicks) {
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + 0.3F, (float) z);
        GlStateManager.rotate(180.0F - entityYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-entity.rotationPitch * 0.3F, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(0.96F, 0.96F, 0.96F);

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
     * 3D Flying Carpet model based on Blockbench reference
     * Features 9 carpet segments and 4 corner tassels for realistic appearance
     */
    @SideOnly(Side.CLIENT)
    public static class ModelFlyingCarpet extends ModelBase {

        private final ModelRenderer segment1, segment2, segment3, segment4, segment5;
        private final ModelRenderer segment6, segment7, segment8, segment9;

        private final ModelRenderer tasselFrontRight, tasselFrontLeft;
        private final ModelRenderer tasselBackRight, tasselBackLeft;
        private final ModelRenderer fringeLeft, fringeRight, fringeFront, fringeBack;

        public ModelFlyingCarpet() {
            this.textureWidth = 128;
            this.textureHeight = 128;


            this.segment1 = new ModelRenderer(this, 0, 0);
            this.segment1.addBox(-10.5F, 0.0F, -15.0F, 7, 1, 10);
            this.segment1.setRotationPoint(0.0F, 0.0F, 0.0F);

            this.segment2 = new ModelRenderer(this, 0, 11);
            this.segment2.addBox(-3.5F, 0.0F, -15.0F, 7, 1, 10);
            this.segment2.setRotationPoint(0.0F, 0.0F, 0.0F);

            this.segment3 = new ModelRenderer(this, 0, 22);
            this.segment3.addBox(3.5F, 0.0F, -15.0F, 7, 1, 10);
            this.segment3.setRotationPoint(0.0F, 0.0F, 0.0F);

            this.segment4 = new ModelRenderer(this, 24, 0);
            this.segment4.addBox(-10.5F, 0.0F, -5.0F, 7, 1, 10);
            this.segment4.setRotationPoint(0.0F, 0.0F, 0.0F);

            this.segment5 = new ModelRenderer(this, 24, 11);
            this.segment5.addBox(-3.5F, 0.0F, -5.0F, 7, 1, 10);
            this.segment5.setRotationPoint(0.0F, 0.0F, 0.0F);

            this.segment6 = new ModelRenderer(this, 24, 22);
            this.segment6.addBox(3.5F, 0.0F, -5.0F, 7, 1, 10);
            this.segment6.setRotationPoint(0.0F, 0.0F, 0.0F);

            this.segment7 = new ModelRenderer(this, 48, 0);
            this.segment7.addBox(-10.5F, 0.0F, 5.0F, 7, 1, 10);
            this.segment7.setRotationPoint(0.0F, 0.0F, 0.0F);

            this.segment8 = new ModelRenderer(this, 48, 11);
            this.segment8.addBox(-3.5F, 0.0F, 5.0F, 7, 1, 10);
            this.segment8.setRotationPoint(0.0F, 0.0F, 0.0F);

            this.segment9 = new ModelRenderer(this, 48, 22);
            this.segment9.addBox(3.5F, 0.0F, 5.0F, 7, 1, 10);
            this.segment9.setRotationPoint(0.0F, 0.0F, 0.0F);

            this.tasselFrontRight = new ModelRenderer(this, 41, 56);
            this.tasselFrontRight.addBox(-0.5F, 0.0F, -0.5F, 1, 3, 1);
            this.tasselFrontRight.setRotationPoint(10.0F, 0.5F, 14.5F);

            this.tasselFrontLeft = new ModelRenderer(this, 45, 56);
            this.tasselFrontLeft.addBox(-0.5F, 0.0F, -0.5F, 1, 3, 1);
            this.tasselFrontLeft.setRotationPoint(-10.0F, 0.5F, 14.5F);

            this.tasselBackRight = new ModelRenderer(this, 49, 56);
            this.tasselBackRight.addBox(-0.5F, 0.0F, -0.5F, 1, 3, 1);
            this.tasselBackRight.setRotationPoint(10.0F, 0.5F, -14.5F);

            this.tasselBackLeft = new ModelRenderer(this, 53, 56);
            this.tasselBackLeft.addBox(-0.5F, 0.0F, -0.5F, 1, 3, 1);
            this.tasselBackLeft.setRotationPoint(-10.0F, 0.5F, -14.5F);

            this.fringeLeft = new ModelRenderer(this, 72, 56);
            this.fringeLeft.addBox(-0.5F, 0.0F, -12.0F, 1, 2, 24);
            this.fringeLeft.setRotationPoint(-10.5F, 0.5F, 0.0F);

            this.fringeRight = new ModelRenderer(this, 72, 56);
            this.fringeRight.addBox(-0.5F, 0.0F, -12.0F, 1, 2, 24);
            this.fringeRight.setRotationPoint(10.5F, 0.5F, 0.0F);

            this.fringeFront = new ModelRenderer(this, 82, 56);
            this.fringeFront.addBox(-10.0F, 0.0F, -0.5F, 20, 2, 1);
            this.fringeFront.setRotationPoint(0.0F, 0.5F, 15.0F);

            this.fringeBack = new ModelRenderer(this, 82, 56);
            this.fringeBack.addBox(-10.0F, 0.0F, -0.5F, 20, 2, 1);
            this.fringeBack.setRotationPoint(0.0F, 0.5F, -15.0F);
        }

        @Override
        public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks,
                           float netHeadYaw, float headPitch, float scale) {

            float time = ageInTicks * 0.08F;

            EntityFlyingCarpet carpet = (EntityFlyingCarpet) entityIn;
            boolean isMoving = Math.abs(carpet.motionX) > 0.01 || Math.abs(carpet.motionZ) > 0.01;
            float movementMultiplier = isMoving ? 1.8F : 1.0F;
            float speedMultiplier = isMoving ? 1.3F : 1.0F;


            float windResistance = isMoving ? 1.4F : 0.7F;

            float wave1 = (float) Math.sin(time * speedMultiplier) * 0.18F * movementMultiplier * windResistance;
            float wave2 = (float) Math.sin((time + 0.5F) * speedMultiplier) * 0.16F * movementMultiplier * windResistance;
            float wave3 = (float) Math.sin((time + 1.0F) * speedMultiplier) * 0.18F * movementMultiplier * windResistance;

            float dampening = 0.85F;
            float wave4 = (float) Math.sin((time + 1.4F) * speedMultiplier) * 0.14F * movementMultiplier * windResistance * dampening;
            float wave5 = (float) Math.sin((time + 1.8F) * speedMultiplier) * 0.12F * movementMultiplier * windResistance * dampening;
            float wave6 = (float) Math.sin((time + 2.2F) * speedMultiplier) * 0.14F * movementMultiplier * windResistance * dampening;

            float edgeFlutter = 1.2F;
            float wave7 = (float) Math.sin((time + 2.6F) * speedMultiplier) * 0.11F * movementMultiplier * windResistance * edgeFlutter;
            float wave8 = (float) Math.sin((time + 3.0F) * speedMultiplier) * 0.13F * movementMultiplier * windResistance * edgeFlutter;
            float wave9 = (float) Math.sin((time + 3.4F) * speedMultiplier) * 0.11F * movementMultiplier * windResistance * edgeFlutter;

            float harmonic = (float) Math.sin(time * speedMultiplier * 2.3F) * 0.03F * movementMultiplier;
            wave1 += harmonic;
            wave4 += harmonic * 0.7F;
            wave7 += harmonic * 0.5F;
            wave2 += harmonic * 0.8F;
            wave5 += harmonic * 0.6F;
            wave8 += harmonic * 0.7F;
            wave3 += harmonic;
            wave6 += harmonic * 0.7F;
            wave9 += harmonic * 0.5F;

            this.segment1.rotateAngleX = wave1;
            this.segment2.rotateAngleX = wave2;
            this.segment3.rotateAngleX = wave3;
            this.segment4.rotateAngleX = wave4;
            this.segment5.rotateAngleX = wave5;
            this.segment6.rotateAngleX = wave6;
            this.segment7.rotateAngleX = wave7;
            this.segment8.rotateAngleX = wave8;
            this.segment9.rotateAngleX = wave9;

            float sideWave = (float) Math.sin(time * 0.6F * speedMultiplier) * 0.03F * movementMultiplier;
            this.segment1.rotateAngleZ = sideWave;
            this.segment2.rotateAngleZ = -sideWave * 0.5F;
            this.segment3.rotateAngleZ = sideWave;
            this.segment4.rotateAngleZ = -sideWave * 0.8F;
            this.segment5.rotateAngleZ = 0;
            this.segment6.rotateAngleZ = sideWave * 0.8F;
            this.segment7.rotateAngleZ = -sideWave;
            this.segment8.rotateAngleZ = sideWave * 0.5F;
            this.segment9.rotateAngleZ = -sideWave;

            float tasselTime = ageInTicks * 0.06F;
            float tasselSway = (float) Math.sin(tasselTime) * 0.18F * movementMultiplier;
            float fringeTime = ageInTicks * 0.09F;

            this.tasselFrontRight.rotateAngleZ = -tasselSway + (float) Math.cos(tasselTime * 1.3F) * 0.05F;
            this.tasselFrontLeft.rotateAngleZ = tasselSway + (float) Math.cos(tasselTime * 1.3F) * 0.05F;
            this.tasselBackRight.rotateAngleX = tasselSway * 0.8F + (float) Math.sin(tasselTime * 0.7F) * 0.08F;
            this.tasselBackLeft.rotateAngleX = -tasselSway * 0.8F + (float) Math.sin(tasselTime * 0.7F) * 0.08F;

            float fringeWave = (float) Math.sin(fringeTime) * 0.12F * movementMultiplier;
            float fringeVariation = (float) Math.cos(fringeTime * 1.4F) * 0.06F;

            this.fringeLeft.rotateAngleZ = fringeWave + fringeVariation;
            this.fringeRight.rotateAngleZ = -fringeWave - fringeVariation;
            this.fringeFront.rotateAngleX = fringeWave * 0.8F + (float) Math.sin(fringeTime * 0.8F) * 0.04F;
            this.fringeBack.rotateAngleX = -fringeWave * 0.8F + (float) Math.sin(fringeTime * 0.8F) * 0.04F;

            this.segment1.render(scale);
            this.segment2.render(scale);
            this.segment3.render(scale);
            this.segment4.render(scale);
            this.segment5.render(scale);
            this.segment6.render(scale);
            this.segment7.render(scale);
            this.segment8.render(scale);
            this.segment9.render(scale);

            this.fringeLeft.render(scale);
            this.fringeRight.render(scale);
            this.fringeFront.render(scale);
            this.fringeBack.render(scale);

            this.tasselFrontRight.render(scale);
            this.tasselFrontLeft.render(scale);
            this.tasselBackRight.render(scale);
            this.tasselBackLeft.render(scale);
        }
    }
}
