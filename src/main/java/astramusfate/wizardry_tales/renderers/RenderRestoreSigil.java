package astramusfate.wizardry_tales.renderers;

import astramusfate.wizardry_tales.api.Arcanist;
import astramusfate.wizardry_tales.client.ChantClientColor;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityRestoreSigil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;

/** Renders a timed Restore sigil at the caster's hand instead of behind their body. */
@Mod.EventBusSubscriber(Side.CLIENT)
public final class RenderRestoreSigil {

    private RenderRestoreSigil() {}

    @SubscribeEvent
    public static void renderThirdPerson(RenderPlayerEvent.Post event) {
        // Restore has its own duration sigil. Keep it independent from the
        // generic continuous-spell circle option in the effects config.
        if (!Tales.effects.enabled) return;
        EntityPlayer player = event.getEntityPlayer();
        EntityRestoreSigil sigil = findSigil(player);
        if (sigil == null) return;

        Vec3d look = player.getLookVec();
        double horizontalLength = Math.sqrt(look.x * look.x + look.z * look.z);
        if (horizontalLength > 1.0E-4D) {
            look = new Vec3d(look.x / horizontalLength, 0.0D, look.z / horizontalLength);
        } else {
            look = new Vec3d(0.0D, 0.0D, 1.0D);
        }
        look = look.scale(1.0D);
        draw(sigil, player,
                event.getX() + look.x,
                event.getY(),
                event.getZ() + look.z,
                false);
    }

    @SubscribeEvent
    public static void renderFirstPerson(RenderWorldLastEvent event) {
        if (!Tales.effects.enabled) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.gameSettings.thirdPersonView != 0 || minecraft.player == null) return;

        EntityPlayer player = minecraft.player;
        EntityRestoreSigil sigil = findSigil(player);
        if (sigil == null) return;

        draw(sigil, player, 0.0D, 0.0D, 0.0D, true);
    }

    @Nullable
    private static EntityRestoreSigil findSigil(EntityPlayer player) {
        AxisAlignedBB searchArea = player.getEntityBoundingBox().grow(4.0D);
        for (EntityRestoreSigil sigil : player.world.getEntitiesWithinAABB(EntityRestoreSigil.class,
                searchArea, entity -> !entity.isDead
                        && player.getUniqueID().equals(entity.getOwnerId()))) {
            return sigil;
        }
        return null;
    }

    private static void draw(EntityRestoreSigil sigil, EntityPlayer player,
                             double x, double y, double z, boolean firstPerson) {
        Arcanist.push();
        GlStateManager.enableBlend();
        GlStateManager.disableLighting();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        GlStateManager.depthMask(false);
        GlStateManager.disableCull();

        if (firstPerson) {
            GlStateManager.translate(0.0D, 1.2D, 0.0D);
            GlStateManager.rotate(-player.rotationYaw, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(player.rotationPitch, 1.0F, 0.0F, 0.0F);
            GlStateManager.translate(0.42D, -0.28D, 0.95D);
        } else {
            GlStateManager.translate(x, y, z);
            GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(-player.renderYawOffset, 0.0F, 1.0F, 0.0F);
            // Keep the third person sigil centered on the chest, in front of the body.
            GlStateManager.translate(0.0D, 1.25D, 0.0D);
        }

        boolean tintCircle = sigil.hasChantingVisual() || sigil.hasSecondVoiceTheme();
        Minecraft.getMinecraft().renderEngine.bindTexture(Arcanist.getCircle(sigil.getLocation()));
        if (tintCircle) {
            ChantClientColor.beginCircleTextureTint();
            float[] tint = ChantClientColor.components();
            GlStateManager.color(tint[0], tint[1], tint[2], 1.0F);
        } else {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
        GlStateManager.rotate(-sigil.ticksExisted * 2.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.scale(1.35F, 1.35F, 1.35F);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        try {
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            buffer.pos(-0.5D, 0.5D, -0.01D).tex(0.0D, 0.0D).endVertex();
            buffer.pos(0.5D, 0.5D, -0.01D).tex(1.0D, 0.0D).endVertex();
            buffer.pos(0.5D, -0.5D, -0.01D).tex(1.0D, 1.0D).endVertex();
            buffer.pos(-0.5D, -0.5D, -0.01D).tex(0.0D, 1.0D).endVertex();
            tessellator.draw();

            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            buffer.pos(-0.5D, 0.5D, 0.01D).tex(0.0D, 0.0D).endVertex();
            buffer.pos(-0.5D, -0.5D, 0.01D).tex(0.0D, 1.0D).endVertex();
            buffer.pos(0.5D, -0.5D, 0.01D).tex(1.0D, 1.0D).endVertex();
            buffer.pos(0.5D, 0.5D, 0.01D).tex(1.0D, 0.0D).endVertex();
            tessellator.draw();
        } finally {
            if (tintCircle) ChantClientColor.endCircleTextureTint();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }

        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        Arcanist.pop();
    }
}
