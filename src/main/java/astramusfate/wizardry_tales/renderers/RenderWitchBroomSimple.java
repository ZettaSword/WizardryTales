package astramusfate.wizardry_tales.renderers;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.entity.mount.EntityWitchBroom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

/**
 * Simple renderer for the Witch's Broom that renders scaled item models
 */
@SideOnly(Side.CLIENT)
public class RenderWitchBroomSimple extends Render<EntityWitchBroom> {

    public RenderWitchBroomSimple(RenderManager renderManager) {
        super(renderManager);
        this.shadowSize = 0.5F;
    }

    @Nullable
    @Override
    protected ResourceLocation getEntityTexture(EntityWitchBroom entity) {
        // Not used in this renderer since we use item models
        return null;
    }

    @Override
    public void doRender(EntityWitchBroom entity, double x, double y, double z, float entityYaw, float partialTicks) {
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + 0.25F, (float) z);

        GlStateManager.rotate(entityYaw, 0.0F, 1.0F, 0.0F);

        GlStateManager.rotate(-entity.rotationPitch * 0.5F, 1.0F, 0.0F, 0.0F);

        float scale = 2.5F;
        GlStateManager.scale(scale, scale, scale);

        GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);

        ItemStack itemStack = new ItemStack(getItemForTier(entity.getBroomTier()));

        Minecraft.getMinecraft().getRenderItem().renderItem(itemStack, ItemCameraTransforms.TransformType.GROUND);

        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    private net.minecraft.item.Item getItemForTier(EntityWitchBroom.BroomTier tier) {
        String itemName = WizardryTales.MODID + ":" + tier.itemName;
        net.minecraft.item.Item item = net.minecraft.item.Item.getByNameOrId(itemName);
        if (item == null) {
            item = net.minecraft.item.Item.getByNameOrId(WizardryTales.MODID + ":wooden_witch_broom");
        }
        return item;
    }
}
