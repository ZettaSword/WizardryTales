package astramusfate.wizardry_tales.renderers;

import astramusfate.wizardry_tales.client.ChantClientColor;
import astramusfate.wizardry_tales.entity.construct.EntityChantShieldVisual;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;

/** Renders the amber forcefield sphere for shield and the E.B. Wizardry shield plate for reflect. */
public class RenderChantShieldVisual extends Render<EntityChantShieldVisual> {
    private static final float EXPANSION_TIME = 3.0F;
    public RenderChantShieldVisual(RenderManager manager) {
        super(manager);
    }

    @Override
    public void doRender(EntityChantShieldVisual entity, double x, double y, double z,
                         float entityYaw, float partialTicks) {
        if (entity.isInvisible()) return;

        if (entity.isReflectVisual()) {
            // The reflect plate is rendered from the living-entity post pass so
            // it cannot be drawn underneath parts of the owner's model.
            Minecraft minecraft = Minecraft.getMinecraft();
            if (minecraft.gameSettings.thirdPersonView == 0
                    && minecraft.player == entity.getShieldOwner()) {
                renderWizardryShield(entity, x, y, z, partialTicks);
            }
            return;
        }

        GlStateManager.pushMatrix();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        GlStateManager.translate(x, y + entity.getRadius(), z);

        float age = entity.ticksExisted + partialTicks;
        float pulse = MathHelper.sin(age / 10.0F);
        float radius = entity.getRadius();
        float alpha = 0.5F;
        float start = entity.getLifetimeStartTick();
        float end = entity.getLifetimeEndTick();

        if (age > end - EXPANSION_TIME) {
            float fade = Math.max(0.0F, Math.min(1.0F, (age - (end - EXPANSION_TIME)) / EXPANSION_TIME));
            radius *= 1.0F + 0.2F * fade;
            alpha *= 1.0F - fade;
        } else if (age < start + EXPANSION_TIME) {
            float appear = Math.max(0.0F, Math.min(1.0F, (age - start) / EXPANSION_TIME));
            radius *= appear;
            alpha *= appear;
        }

        float innerRadius = radius - 0.1F - 0.025F * pulse;
        float latitudeStep = (float) Math.PI / 20.0F;
        float longitudeStep = (float) Math.PI / 20.0F;
        boolean secondVoiceTheme = entity.hasSecondVoiceTheme();
        int tint = entity.getChantColor();
        float red = ((tint >> 16) & 255) / 255.0F;
        float green = ((tint >> 8) & 255) / 255.0F;
        float blue = (tint & 255) / 255.0F;
        drawSphere(innerRadius, latitudeStep, longitudeStep, true, red, green, blue, alpha);
        drawSphere(innerRadius, latitudeStep, longitudeStep, false, 1.0F, 1.0F, 1.0F, alpha);
        drawSphere(radius, latitudeStep, longitudeStep, false, red, green, blue, 0.7F * alpha);
        renderImpact(entity, age, red, green, blue);

        GlStateManager.enableTexture2D();
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }

    /** E.B. Wizardry shield-spell mesh and texture, tinted amber for the reflect chant. */
    public static void renderReflectOverlay(EntityChantShieldVisual entity, double x, double y,
                                            double z, float partialTicks) {
        if (entity == null || !entity.isReflectVisual() || entity.isInvisible()) return;
        renderWizardryShield(entity, x, y, z, partialTicks);
    }

    private static void renderWizardryShield(EntityChantShieldVisual entity, double x, double y,
                                             double z, float partialTicks) {
        GlStateManager.pushMatrix();
        GlStateManager.disableCull();
        // The reflect mesh wraps across the owner's model. Keep the glow in
        // front of the model instead of letting the model's dark clothing cut
        // horizontal gaps through the effect.
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.SRC_ALPHA);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        GlStateManager.disableLighting();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);

        GlStateManager.translate(x, y + 1.3D, z);
        GlStateManager.rotate(-entity.rotationYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.translate(0.0D, 0.0D, 1.0D);

        float tick = entity.ticksExisted + partialTicks;
        float textureScale = 1.0F - tick % 5.0F / 5.0F * 0.52F;
        textureScale *= textureScale;
        GlStateManager.matrixMode(GL11.GL_TEXTURE);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.translate(0.5F, 0.5F, 0.0F);
        GlStateManager.scale(textureScale, textureScale, textureScale);
        GlStateManager.translate(-0.5F, -0.5F, 0.0F);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);

        Minecraft.getMinecraft().getTextureManager().bindTexture(
                new ResourceLocation("ebwizardry", "textures/entity/shield.png"));
        drawShieldMesh(entity.getChantColor());

        GlStateManager.matrixMode(GL11.GL_TEXTURE);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.enableLighting();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableCull();
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }

    /** Same two triangle strips and UV layout as E.B. Wizardry's RenderShield. */
    private static void drawShieldMesh(int color) {
        float red = ((color >> 16) & 255) / 255.0F;
        float green = ((color >> 8) & 255) / 255.0F;
        float blue = (color & 255) / 255.0F;
        float outer = 0.6F;
        float inner = 0.3F;
        float top = 0.7F;
        float edgeTop = 0.4F;
        float depth = 0.2F;

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_TEX_COLOR);
        shieldVertex(buffer, -outer, edgeTop, -depth, 0.0F, 0.2F, red, green, blue);
        shieldVertex(buffer, -inner, edgeTop, 0.0F, 0.2F, 0.2F, red, green, blue);
        shieldVertex(buffer, -inner, top, -depth, 0.2F, 0.0F, red, green, blue);
        shieldVertex(buffer, -inner, edgeTop, 0.0F, 0.2F, 0.2F, red, green, blue);
        shieldVertex(buffer, inner, top, -depth, 0.8F, 0.0F, red, green, blue);
        shieldVertex(buffer, inner, edgeTop, 0.0F, 0.8F, 0.2F, red, green, blue);
        shieldVertex(buffer, outer, edgeTop, -depth, 1.0F, 0.2F, red, green, blue);
        shieldVertex(buffer, inner, edgeTop, 0.0F, 0.8F, 0.2F, red, green, blue);
        shieldVertex(buffer, outer, -edgeTop, -depth, 1.0F, 0.8F, red, green, blue);
        shieldVertex(buffer, inner, -edgeTop, 0.0F, 0.8F, 0.8F, red, green, blue);
        shieldVertex(buffer, inner, -top, -depth, 0.8F, 1.0F, red, green, blue);
        shieldVertex(buffer, inner, -edgeTop, 0.0F, 0.8F, 0.8F, red, green, blue);
        shieldVertex(buffer, -inner, -top, -depth, 0.2F, 1.0F, red, green, blue);
        shieldVertex(buffer, -inner, -edgeTop, 0.0F, 0.2F, 0.8F, red, green, blue);
        shieldVertex(buffer, -outer, -edgeTop, -depth, 0.0F, 0.8F, red, green, blue);
        shieldVertex(buffer, -inner, -edgeTop, 0.0F, 0.2F, 0.8F, red, green, blue);
        shieldVertex(buffer, -outer, edgeTop, -depth, 0.0F, 0.2F, red, green, blue);
        shieldVertex(buffer, -inner, edgeTop, 0.0F, 0.2F, 0.2F, red, green, blue);
        tessellator.draw();

        buffer.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_TEX_COLOR);
        shieldVertex(buffer, -inner, inner, 0.0F, 0.2F, 0.2F, red, green, blue);
        shieldVertex(buffer, inner, inner, 0.0F, 0.8F, 0.2F, red, green, blue);
        shieldVertex(buffer, -inner, -inner, 0.0F, 0.2F, 0.8F, red, green, blue);
        shieldVertex(buffer, inner, -inner, 0.0F, 0.8F, 0.8F, red, green, blue);
        tessellator.draw();
    }

    private static void renderImpact(EntityChantShieldVisual entity, float age,
                                     float red, float green, float blue) {
        if (!entity.hasImpact(age)) return;
        float progress = entity.getImpactProgress(age);
        float radius = 0.12F + progress * 0.42F;
        float alpha = 1.0F - progress;
        float nx = entity.getImpactX();
        float ny = entity.getImpactY();
        float nz = entity.getImpactZ();
        float length = MathHelper.sqrt(nx * nx + ny * ny + nz * nz);
        if (length < 0.001F) { nx = 0.0F; ny = 0.0F; nz = 1.0F; }
        else { nx /= length; ny /= length; nz /= length; }

        GlStateManager.pushMatrix();
        GlStateManager.disableLighting();
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE);
        GlStateManager.depthMask(false);
        GlStateManager.translate(entity.getImpactX(), entity.getImpactY(), entity.getImpactZ());
        GlStateManager.rotate((float) Math.toDegrees(Math.atan2(nx, nz)), 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate((float) -Math.toDegrees(Math.asin(MathHelper.clamp(ny, -1.0F, 1.0F))), 1.0F, 0.0F, 0.0F);
        GlStateManager.color(red, green, blue, alpha);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 32; i++) {
            double angle = Math.PI * 2.0D * i / 32.0D;
            GL11.glVertex3d(Math.cos(angle) * radius, Math.sin(angle) * radius, 0.0D);
        }
        GL11.glEnd();
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }

    private static void shieldVertex(BufferBuilder buffer, float x, float y, float z,
                                     float u, float v, float red, float green, float blue) {
        buffer.pos(x, y, z).tex(u, v).color(red, green, blue, 1.0F).endVertex();
    }

    /** Same smooth latitude/longitude mesh used by E.B. Wizardry's forcefield. */
    private static void drawSphere(float radius, float latitudeStep, float longitudeStep,
                                   boolean inside, float red, float green, float blue, float alpha) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);

        boolean goingUp = inside;
        vertex(buffer, 0.0F, goingUp ? -radius : radius, 0.0F, red, green, blue, alpha);

        for (float longitude = -(float) Math.PI; longitude <= (float) Math.PI; longitude += longitudeStep) {
            for (float theta = (float) Math.PI / 2.0F - latitudeStep;
                 theta >= -(float) Math.PI / 2.0F + latitudeStep; theta -= latitudeStep) {
                float latitude = goingUp ? -theta : theta;
                float horizontalRadius = radius * MathHelper.cos(latitude);
                float y = radius * MathHelper.sin(latitude);
                float x = horizontalRadius * MathHelper.sin(longitude);
                float z = horizontalRadius * MathHelper.cos(longitude);
                vertex(buffer, x, y, z, red, green, blue, alpha);

                x = horizontalRadius * MathHelper.sin(longitude + longitudeStep);
                z = horizontalRadius * MathHelper.cos(longitude + longitudeStep);
                vertex(buffer, x, y, z, red, green, blue, alpha);
            }

            vertex(buffer, 0.0F, goingUp ? radius : -radius, 0.0F, red, green, blue, alpha);
            goingUp = !goingUp;
        }

        tessellator.draw();
    }

    private static void vertex(BufferBuilder buffer, float x, float y, float z,
                               float red, float green, float blue, float alpha) {
        buffer.pos(x, y, z).color(red, green, blue, alpha).endVertex();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityChantShieldVisual entity) {
        return null;
    }
}
