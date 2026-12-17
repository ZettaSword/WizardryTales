package astramusfate.wizardry_tales.renderers.model.familiar;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import astramusfate.wizardry_tales.entity.familiar.EntityFamiliarCat;

import javax.annotation.Nonnull;

@SideOnly(Side.CLIENT)
public class ModelFamCat extends ModelBase {
    private final ModelRenderer catBackLeftLeg;
    private final ModelRenderer catBackRightLeg;
    private final ModelRenderer catFrontLeftLeg;
    private final ModelRenderer catFrontRightLeg;
    private final ModelRenderer Tail;
    private final ModelRenderer Tail2;
    private final ModelRenderer catHead;
    private final ModelRenderer catBody;
    private int state = 1;

    public ModelFamCat() {
        this.setTextureOffset("head.main", 0, 0);
        this.setTextureOffset("head.nose", 0, 24);
        this.setTextureOffset("head.ear1", 0, 10);
        this.setTextureOffset("head.ear2", 6, 10);
        this.catHead = new ModelRenderer(this, "head");
        this.catHead.addBox("main", -2.5F, -2.0F, -3.0F, 5, 4, 5);
        this.catHead.addBox("nose", -1.5F, 0.0F, -4.0F, 3, 2, 2);
        this.catHead.addBox("ear1", -2.0F, -3.0F, 0.0F, 1, 1, 2);
        this.catHead.addBox("ear2", 1.0F, -3.0F, 0.0F, 1, 1, 2);
        this.catHead.setRotationPoint(0.0F, 15.0F, -9.0F);
        this.catBody = new ModelRenderer(this, 20, 0);
        this.catBody.addBox(-2.0F, 3.0F, -8.0F, 4, 16, 6, 0.0F);
        this.catBody.setRotationPoint(0.0F, 12.0F, -10.0F);
        this.Tail = new ModelRenderer(this, 0, 15);
        this.Tail.addBox(-0.5F, 0.0F, 0.0F, 1, 8, 1);
        this.Tail.rotateAngleX = 0.9F;
        this.Tail.setRotationPoint(0.0F, 15.0F, 8.0F);
        this.Tail2 = new ModelRenderer(this, 4, 15);
        this.Tail2.addBox(-0.5F, 0.0F, 0.0F, 1, 8, 1);
        this.Tail2.setRotationPoint(0.0F, 20.0F, 14.0F);
        this.catBackLeftLeg = new ModelRenderer(this, 8, 13);
        this.catBackLeftLeg.addBox(-1.0F, 0.0F, 1.0F, 2, 6, 2);
        this.catBackLeftLeg.setRotationPoint(1.1F, 18.0F, 5.0F);
        this.catBackRightLeg = new ModelRenderer(this, 8, 13);
        this.catBackRightLeg.addBox(-1.0F, 0.0F, 1.0F, 2, 6, 2);
        this.catBackRightLeg.setRotationPoint(-1.1F, 18.0F, 5.0F);
        this.catFrontLeftLeg = new ModelRenderer(this, 40, 0);
        this.catFrontLeftLeg.addBox(-1.0F, 0.0F, 0.0F, 2, 10, 2);
        this.catFrontLeftLeg.setRotationPoint(1.2F, 13.8F, -5.0F);
        this.catFrontRightLeg = new ModelRenderer(this, 40, 0);
        this.catFrontRightLeg.addBox(-1.0F, 0.0F, 0.0F, 2, 10, 2);
        this.catFrontRightLeg.setRotationPoint(-1.2F, 13.8F, -5.0F);
    }

    public void render(@Nonnull Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entityIn);

        GlStateManager.pushMatrix();
        GlStateManager.scale(0.75F, 0.75F, 0.75F);
        GlStateManager.translate(0.0F, 10.0F * scale, 4.0F * scale);
        this.catHead.render(scale);
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix();
        GlStateManager.scale(0.5F, 0.5F, 0.5F);
        GlStateManager.translate(0.0F, 24.0F * scale, 0.0F);
        this.catBody.render(scale);
        this.catBackLeftLeg.render(scale);
        this.catBackRightLeg.render(scale);
        this.catFrontLeftLeg.render(scale);
        this.catFrontRightLeg.render(scale);
        this.Tail.render(scale);
        this.Tail2.render(scale);
        GlStateManager.popMatrix();
    }

    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn) {
        this.catHead.rotateAngleX = headPitch * 0.017453292F;
        this.catHead.rotateAngleY = netHeadYaw * 0.017453292F;

        if (this.state != 3) {
            this.catBody.rotateAngleX = ((float) Math.PI / 2F);

            if (this.state == 2) {
                this.catBackLeftLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F) * limbSwingAmount;
                this.catBackRightLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F + 0.3F) * limbSwingAmount;
                this.catFrontLeftLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F + (float) Math.PI + 0.3F) * limbSwingAmount;
                this.catFrontRightLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F + (float) Math.PI) * limbSwingAmount;
                this.Tail2.rotateAngleX = 1.7278761F + ((float) Math.PI / 10F) * MathHelper.cos(limbSwing) * limbSwingAmount;
            } else {
                this.catBackLeftLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F) * limbSwingAmount;
                this.catBackRightLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F + (float) Math.PI) * limbSwingAmount;
                this.catFrontLeftLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F + (float) Math.PI) * limbSwingAmount;
                this.catFrontRightLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F) * limbSwingAmount;

                if (this.state == 1) {
                    this.Tail2.rotateAngleX = 1.7278761F + ((float) Math.PI / 4F) * MathHelper.cos(limbSwing) * limbSwingAmount;
                } else {
                    this.Tail2.rotateAngleX = 1.7278761F + 0.47123894F * MathHelper.cos(limbSwing) * limbSwingAmount;
                }
            }
        }
    }

    public void setLivingAnimations(EntityLivingBase entitylivingbaseIn, float limbSwing, float limbSwingAmount, float partialTickTime) {
        EntityFamiliarCat cat = (EntityFamiliarCat) entitylivingbaseIn;
        this.catBody.rotationPointY = 12.0F;
        this.catBody.rotationPointZ = -10.0F;
        this.catHead.rotationPointY = 15.0F;
        this.catHead.rotationPointZ = -9.0F;
        this.Tail.rotationPointY = 15.0F;
        this.Tail.rotationPointZ = 8.0F;
        this.Tail2.rotationPointY = 20.0F;
        this.Tail2.rotationPointZ = 14.0F;
        this.catFrontLeftLeg.rotationPointY = 13.8F;
        this.catFrontLeftLeg.rotationPointZ = -5.0F;
        this.catFrontRightLeg.rotationPointY = 13.8F;
        this.catFrontRightLeg.rotationPointZ = -5.0F;
        this.catBackLeftLeg.rotationPointY = 18.0F;
        this.catBackLeftLeg.rotationPointZ = 5.0F;
        this.catBackRightLeg.rotationPointY = 18.0F;
        this.catBackRightLeg.rotationPointZ = 5.0F;
        this.Tail.rotateAngleX = 0.9F;

        if (cat.isSneaking()) {
            ++this.catBody.rotationPointY;
            this.catHead.rotationPointY += 2.0F;
            ++this.Tail.rotationPointY;
            this.Tail2.rotationPointY += -4.0F;
            this.Tail2.rotationPointZ += 2.0F;
            this.Tail.rotateAngleX = ((float) Math.PI / 2F);
            this.Tail2.rotateAngleX = ((float) Math.PI / 2F);
            this.state = 0;
        } else if (cat.isSprinting()) {
            this.Tail2.rotationPointY = this.Tail.rotationPointY;
            this.Tail2.rotationPointZ += 2.0F;
            this.Tail.rotateAngleX = ((float) Math.PI / 2F);
            this.Tail2.rotateAngleX = ((float) Math.PI / 2F);
            this.state = 2;
        } else if (cat.isSitting()) {
            this.catBody.rotateAngleX = ((float) Math.PI / 4F);
            this.catBody.rotationPointY += -4.0F;
            this.catBody.rotationPointZ += 5.0F;
            this.catHead.rotationPointY += -3.3F;
            ++this.catHead.rotationPointZ;
            this.Tail.rotationPointY += 8.0F;
            this.Tail.rotationPointZ += -2.0F;
            this.Tail2.rotationPointY += 2.0F;
            this.Tail2.rotationPointZ += -0.8F;
            this.Tail.rotateAngleX = 1.7278761F;
            this.Tail2.rotateAngleX = 2.670354F;
            this.catFrontLeftLeg.rotateAngleX = -0.15707964F;
            this.catFrontLeftLeg.rotationPointY = 15.8F;
            this.catFrontLeftLeg.rotationPointZ = -7.0F;
            this.catFrontRightLeg.rotateAngleX = -0.15707964F;
            this.catFrontRightLeg.rotationPointY = 15.8F;
            this.catFrontRightLeg.rotationPointZ = -7.0F;
            this.catBackLeftLeg.rotateAngleX = -((float) Math.PI / 2F);
            this.catBackLeftLeg.rotationPointY = 21.0F;
            this.catBackLeftLeg.rotationPointZ = 1.0F;
            this.catBackRightLeg.rotateAngleX = -((float) Math.PI / 2F);
            this.catBackRightLeg.rotationPointY = 21.0F;
            this.catBackRightLeg.rotationPointZ = 1.0F;
            this.state = 3;
        } else {
            this.state = 1;
        }
    }
}
