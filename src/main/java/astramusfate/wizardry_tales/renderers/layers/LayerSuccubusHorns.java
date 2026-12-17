package astramusfate.wizardry_tales.renderers.layers;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.Arcanist;
import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;

@SideOnly(Side.CLIENT)
public class LayerSuccubusHorns extends LayerArmorBase<ModelBiped> {
    private final RenderLivingBase<?> renderer;

    public LayerSuccubusHorns(RenderLivingBase<?> rendererIn) {
        super(rendererIn);
        this.renderer = rendererIn;
    }

    protected void initArmor() {
        this.modelLeggings = new ModelBiped(0.5F);
        this.modelArmor = new ModelBiped(1.0F);
    }

    @SuppressWarnings("incomplete-switch")
    protected void setModelSlotVisible(@Nonnull ModelBiped model, EntityEquipmentSlot slotIn) {
        this.setModelVisible(model);

        switch (slotIn) {
            case HEAD:
                model.bipedHead.showModel = true;
                model.bipedHeadwear.showModel = true;
                break;
            case CHEST:
                model.bipedBody.showModel = false;
                model.bipedRightArm.showModel = false;
                model.bipedLeftArm.showModel = false;
                break;
            case LEGS:
                model.bipedBody.showModel = false;
                model.bipedRightLeg.showModel = false;
                model.bipedLeftLeg.showModel = false;
                break;
            case FEET:
                model.bipedRightLeg.showModel = false;
                model.bipedLeftLeg.showModel = false;
        }
    }

    public boolean isReady(EntityLivingBase living) {
        return Race.is(living, Race.succubus);
    }

    @Override
    public void doRenderLayer(@Nonnull EntityLivingBase living, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        if (isReady(living)) {
            Arcanist.push();
            GlStateManager.scale(1.2F, 1.0F, 1.0F); // Scale for width
            this.renderArmorLayer(living, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch, scale, EntityEquipmentSlot.HEAD);
            Arcanist.pop();
        }
    }

    protected void setModelVisible(ModelBiped model) {
        model.setVisible(false);
    }

    @Nonnull
    @Override
    protected ModelBiped getArmorModelHook(@Nonnull EntityLivingBase entity, ItemStack itemStack, EntityEquipmentSlot slot, ModelBiped model) {
        return model;
    }

    @Nonnull
    @Override
    public ResourceLocation getArmorResource(@Nonnull Entity entity,
                                             @Nonnull ItemStack stack, @Nonnull EntityEquipmentSlot slot, @Nonnull String type) {
        String string = "textures/layers/succubus_horns.png";

        return new ResourceLocation(WizardryTales.MODID, string);
    }

    private void renderArmorLayer(EntityLivingBase entityLivingBaseIn, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale, EntityEquipmentSlot slotIn) {
        ModelBiped t = this.getModelFromSlot(slotIn);
        t.setModelAttributes(this.renderer.getMainModel());
        t.setLivingAnimations(entityLivingBaseIn, limbSwing, limbSwingAmount, partialTicks);
        this.setModelSlotVisible(t, slotIn);

        String string = "textures/layers/succubus_horns.png";

        this.renderer.bindTexture(new ResourceLocation(WizardryTales.MODID, string));

        Arcanist.alpha(1.0f);
        t.render(entityLivingBaseIn, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        //Arcanist.move(Tales.debug.x, Tales.debug.y,Tales.debug.z);
    }

    @Override
    public boolean shouldCombineTextures() {
        return true;
    }
}