package astramusfate.wizardry_tales.renderers.layers;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.Arcanist;
import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.registry.TalesEffects;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import org.lwjgl.opengl.GL11;

public class LayerCatEars extends TalesLayerTiledOverlay<EntityLivingBase> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(WizardryTales.MODID,
            "textures/layers/cat_ears_test.png");

    public LayerCatEars(RenderLivingBase<?> renderer) {
        super(renderer);
    }

    public boolean shouldRender(EntityLivingBase entity, float partialTicks) {
        return !entity.isInvisible() && Race.is(entity, Race.human);
    }

    public ResourceLocation getTexture(EntityLivingBase entity, float partialTicks) {
        return TEXTURE;
    }

    public void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        Arcanist.shade(entity);
        renderPlayerEars();
//        super.doRenderLayer(entity, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch, scale);
        GlStateManager.disableBlend();
    }

    public void renderPlayerEars() {
        // Get the skin texture
        ResourceLocation skinTexture = TEXTURE;

        // Bind the skin texture
        Minecraft.getMinecraft().getTextureManager().bindTexture(skinTexture);

        // Set up ear rendering parameters
        GL11.glPushMatrix();
        GL11.glTranslatef(0, 0.5F, 0); // Position above head

        // Render ears using the skin's pixel data
        renderEars(skinTexture);

        GL11.glPopMatrix();
    }

    private void renderEars(ResourceLocation skinTexture) {
        // Bind the skin texture
        Minecraft.getMinecraft().getTextureManager().bindTexture(skinTexture);

        // Set up rendering parameters
        GL11.glPushMatrix();
        GL11.glTranslatef(0, 0.5F, 0); // Adjust position above head

        // Draw left ear
        drawEar(-0.5F, 0, 0); // Position for left ear
        // Draw right ear
        drawEar(0.5F, 0, 0); // Position for right ear

        GL11.glPopMatrix();
    }

    private void drawEar(float x, float y, float z) {
        // Define the size and texture coordinates for the ear
        float earWidth = 0.2F; // Width of the ear
        float earHeight = 0.3F; // Height of the ear
        float uStart = 0.5F; // Start U coordinate for texture (example)
        float uEnd = 0.7F; // End U coordinate for texture (example)
        float vStart = 0.0F; // Start V coordinate for texture (example)
        float vEnd = 0.3F; // End V coordinate for texture (example)

        // Begin drawing quads
        GL11.glBegin(GL11.GL_QUADS);

        // Define vertices for the ear quad
        // Front face
        GL11.glTexCoord2f(uStart, vStart); // Bottom-left
        GL11.glVertex3f(x - earWidth, y, z); // Bottom-left vertex

        GL11.glTexCoord2f(uEnd, vStart); // Bottom-right
        GL11.glVertex3f(x + earWidth, y, z); // Bottom-right vertex

        GL11.glTexCoord2f(uEnd, vEnd); // Top-right
        GL11.glVertex3f(x + earWidth, y + earHeight, z); // Top-right vertex

        GL11.glTexCoord2f(uStart, vEnd); // Top-left
        GL11.glVertex3f(x - earWidth, y + earHeight, z); // Top-left vertex

        GL11.glEnd();
    }
}