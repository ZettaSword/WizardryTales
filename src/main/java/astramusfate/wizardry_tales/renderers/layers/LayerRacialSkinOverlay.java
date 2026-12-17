package astramusfate.wizardry_tales.renderers.layers;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.wizardry.Race;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

/** Skin-preserving race clothing drawn through the standard 64x64 player-skin UV map. */
public final class LayerRacialSkinOverlay implements LayerRenderer<EntityLivingBase> {
    private static final ResourceLocation VAMPIRE = new ResourceLocation(
            WizardryTales.MODID, "textures/entity/races/vampire_overlay.png");
    private final RenderLivingBase<?> renderer;

    public LayerRacialSkinOverlay(RenderLivingBase<?> renderer) { this.renderer = renderer; }

    @Override
    public void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks,
                              float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        if (!(entity instanceof EntityPlayer) || entity.isInvisible() || !Race.is(entity, Race.vampire)) return;
        if (!(renderer.getMainModel() instanceof ModelPlayer)) return;
        ModelPlayer model = (ModelPlayer) renderer.getMainModel();

        ModelRenderer[] base = {model.bipedHead, model.bipedBody, model.bipedRightArm, model.bipedLeftArm,
                model.bipedRightLeg, model.bipedLeftLeg};
        ModelRenderer[] outer = {model.bipedHeadwear, model.bipedBodyWear, model.bipedRightArmwear,
                model.bipedLeftArmwear, model.bipedRightLegwear, model.bipedLeftLegwear};
        boolean[] baseShow = show(base), baseHidden = hidden(base);
        boolean[] outerShow = show(outer), outerHidden = hidden(outer);

        try {
            for (ModelRenderer part : base) part.isHidden = true;
            for (ModelRenderer part : outer) {
                part.showModel = true;
                part.isHidden = false;
            }

            net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(VAMPIRE);
            GlStateManager.pushMatrix();
            GlStateManager.enableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                    GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.depthMask(false);
            GlStateManager.disableCull();
            try {
                model.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
            } finally {
                GlStateManager.enableCull();
                GlStateManager.depthMask(true);
                GlStateManager.disableBlend();
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                GlStateManager.popMatrix();
            }
        } finally {
            restore(base, baseShow, baseHidden);
            restore(outer, outerShow, outerHidden);
        }
    }

    private static boolean[] show(ModelRenderer[] parts) {
        boolean[] values = new boolean[parts.length];
        for (int i = 0; i < parts.length; i++) values[i] = parts[i].showModel;
        return values;
    }

    private static boolean[] hidden(ModelRenderer[] parts) {
        boolean[] values = new boolean[parts.length];
        for (int i = 0; i < parts.length; i++) values[i] = parts[i].isHidden;
        return values;
    }

    private static void restore(ModelRenderer[] parts, boolean[] show, boolean[] hidden) {
        for (int i = 0; i < parts.length; i++) {
            parts[i].showModel = show[i];
            parts[i].isHidden = hidden[i];
        }
    }

    @Override
    public boolean shouldCombineTextures() { return false; }
}
