package astramusfate.wizardry_tales.renderers.familiar;

import electroblob.wizardry.Wizardry;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import astramusfate.wizardry_tales.entity.familiar.EntityFamiliarPhoenix;
import astramusfate.wizardry_tales.renderers.model.familiar.ModelFamPhoenix;

import javax.annotation.Nonnull;

@SideOnly(Side.CLIENT)
public class RenderPhoenixFamiliar extends RenderLiving<EntityFamiliarPhoenix> {

    public static final ResourceLocation texture = new ResourceLocation(Wizardry.MODID, "textures/entity/phoenix.png");
    private final float scale;

    public RenderPhoenixFamiliar(RenderManager renderManager, float scale) {
        super(renderManager, new ModelFamPhoenix(), 0.3f);
        this.scale = scale;
    }

    @Override
    protected ResourceLocation getEntityTexture(@Nonnull EntityFamiliarPhoenix entity) {
        return texture;
    }

    @Override
    protected void applyRotations(@Nonnull EntityFamiliarPhoenix phoenix, float par2, float par3, float par4) {
        GlStateManager.translate(0.0F, -0.1F, 0.0F);
        super.applyRotations(phoenix, par2, par3, par4);
    }

    @Override
    public void doRender(@Nonnull EntityFamiliarPhoenix phoenix, double x, double y, double z, float entityYaw, float partialTicks) {

        GlStateManager.pushMatrix();

        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240f, 240f);

        super.doRender(phoenix, x, y, z, entityYaw, partialTicks);

        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    @Override
    protected void preRenderCallback(@Nonnull EntityFamiliarPhoenix phoenix, float partialTickTime) {
        GlStateManager.scale(this.scale, this.scale, this.scale);
    }
}
