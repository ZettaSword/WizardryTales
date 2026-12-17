package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.chanting.ChantTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Draws a small red mute symbol above entities marked by the mute chant. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID, value = Side.CLIENT)
public final class MuteVisualHandler {
    private static final Map<Integer, MuteMarker> MARKERS = new HashMap<>();

    private MuteVisualHandler() {
    }

    public static void updateMarker(int entityId, int dimension, int durationTicks) {
        updateMarker(entityId, dimension, durationTicks, false);
    }

    public static void updateMarker(int entityId, int dimension, int durationTicks, boolean secondVoiceTheme) {
        Minecraft minecraft = Minecraft.getMinecraft();
        minecraft.addScheduledTask(() -> {
            if (minecraft.world == null || minecraft.world.provider.getDimension() != dimension) return;
            if (durationTicks <= 0) {
                MARKERS.remove(entityId);
            } else {
                MARKERS.put(entityId, new MuteMarker(dimension,
                        minecraft.world.getTotalWorldTime() + durationTicks, secondVoiceTheme));
            }
        });
    }

    /** Used by the client sound hook and by its fallback for local action sounds. */
    public static boolean isMuted(Entity entity) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (entity == null || minecraft.world == null) return false;
        if (entity.isSilent()) return true;
        MuteMarker marker = MARKERS.get(entity.getEntityId());
        return marker != null
                && marker.dimension == minecraft.world.provider.getDimension()
                && marker.expiration > minecraft.world.getTotalWorldTime();
    }

    /** Matches positional sounds such as block-break audio to a nearby muted entity. */
    public static boolean isMutedAt(double x, double y, double z) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world == null) return false;

        Vec3d soundPosition = new Vec3d(x, y, z);
        Entity localPlayer = minecraft.player;
        if (localPlayer != null && isMuted(localPlayer)
                && localPlayer.getEntityBoundingBox().grow(5.5D, 4.0D, 5.5D).contains(soundPosition)) {
            return true;
        }
        if (MARKERS.isEmpty()) return false;
        long worldTime = minecraft.world.getTotalWorldTime();
        Iterator<Map.Entry<Integer, MuteMarker>> iterator = MARKERS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, MuteMarker> entry = iterator.next();
            MuteMarker marker = entry.getValue();
            if (marker.expiration <= worldTime) {
                iterator.remove();
                continue;
            }
            if (marker.dimension != minecraft.world.provider.getDimension()) continue;

            Entity entity = minecraft.world.getEntityByID(entry.getKey());
            if (!(entity instanceof EntityLivingBase) || !isMuted(entity)) continue;
            AxisAlignedBB actionArea = entity.getEntityBoundingBox().grow(5.5D, 4.0D, 5.5D);
            if (actionArea.contains(soundPosition)) return true;
        }
        return false;
    }

    /** Final sound-manager guard for player action sounds that have no entity source. */
    public static boolean shouldMuteSound(Object value) {
        if (!(value instanceof ISound)) return false;
        ISound sound = (ISound) value;
        SoundCategory category = sound.getCategory();
        Entity localPlayer = Minecraft.getMinecraft().player;
        // The hand-mining hit sound is produced by the local block interaction,
        // not attributed to the player entity. Its exact position can also vary
        // with custom block sound implementations, so identify that sound directly.
        if ((category == SoundCategory.BLOCKS || category == SoundCategory.NEUTRAL)
                && localPlayer != null && isMuted(localPlayer)
                && isBlockHitSound(sound)) return true;
        if (category != SoundCategory.BLOCKS && category != SoundCategory.PLAYERS) return false;
        return isMutedAt(sound.getXPosF(), sound.getYPosF(), sound.getZPosF());
    }

    private static boolean isBlockHitSound(ISound sound) {
        if (sound.getSoundLocation() == null) return false;
        String path = sound.getSoundLocation().getResourcePath().toLowerCase(java.util.Locale.ROOT);
        return path.startsWith("block.") && path.endsWith(".hit");
    }

    /** Some action sounds arrive as positional effects without their source entity attached. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void muteLocalActionSounds(PlaySoundEvent event) {
        ISound sound = event.getResultSound();
        Minecraft minecraft = Minecraft.getMinecraft();
        if (sound == null || minecraft.world == null
                || (sound.getCategory() != SoundCategory.BLOCKS
                && sound.getCategory() != SoundCategory.PLAYERS
                && sound.getCategory() != SoundCategory.NEUTRAL)) return;

        Vec3d soundPosition = new Vec3d(sound.getXPosF(), sound.getYPosF(), sound.getZPosF());
        Entity localPlayer = minecraft.player;
        if ((sound.getCategory() == SoundCategory.BLOCKS
                || sound.getCategory() == SoundCategory.NEUTRAL)
                && localPlayer != null && isMuted(localPlayer)
                && isBlockHitSound(sound)) {
            event.setResultSound(null);
            return;
        }
        if (localPlayer != null && isMuted(localPlayer)
                && localPlayer.getEntityBoundingBox().grow(5.5D, 4.0D, 5.5D).contains(soundPosition)) {
            event.setResultSound(null);
            return;
        }
        if (MARKERS.isEmpty()) return;
        long worldTime = minecraft.world.getTotalWorldTime();
        Iterator<Map.Entry<Integer, MuteMarker>> iterator = MARKERS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, MuteMarker> entry = iterator.next();
            MuteMarker marker = entry.getValue();
            if (marker.expiration <= worldTime) {
                iterator.remove();
                continue;
            }
            if (marker.dimension != minecraft.world.provider.getDimension()) continue;

            Entity entity = minecraft.world.getEntityByID(entry.getKey());
            if (!(entity instanceof EntityLivingBase) || !isMuted(entity)) continue;
            // Vanilla sends some mining, placing, eating and equipment sounds as
            // positional effects. Match the player's interaction reach as fallback.
            AxisAlignedBB actionArea = entity.getEntityBoundingBox().grow(5.5D, 4.0D, 5.5D);
            if (actionArea.contains(soundPosition)) {
                event.setResultSound(null);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void renderMarkers(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world == null || minecraft.player == null || MARKERS.isEmpty()) return;

        long worldTime = minecraft.world.getTotalWorldTime();
        Iterator<Map.Entry<Integer, MuteMarker>> iterator = MARKERS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, MuteMarker> entry = iterator.next();
            MuteMarker marker = entry.getValue();
            if (marker.expiration <= worldTime) {
                iterator.remove();
                continue;
            }
            if (marker.dimension != minecraft.world.provider.getDimension()) continue;
            Entity entity = minecraft.world.getEntityByID(entry.getKey());
            if (!(entity instanceof EntityLivingBase) || entity.isInvisible()
                    || entity.getDistanceSq(minecraft.player) > 64.0D * 64.0D) continue;
            renderIcon((EntityLivingBase) entity, event.getPartialTicks(), minecraft, marker.secondVoiceTheme);
        }
    }

    private static void renderIcon(EntityLivingBase entity, float partialTicks, Minecraft minecraft,
                                   boolean secondVoiceTheme) {
        double x = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks
                - minecraft.getRenderManager().viewerPosX;
        double y = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks
                - minecraft.getRenderManager().viewerPosY + entity.height + 0.32D;
        double z = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks
                - minecraft.getRenderManager().viewerPosZ;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-minecraft.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(minecraft.getRenderManager().playerViewX, 1.0F, 0.0F, 0.0F);
        GlStateManager.disableLighting();
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        drawDisc(secondVoiceTheme);
        drawSpeaker();
        drawMuteSlash(secondVoiceTheme);
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.enableTexture2D();
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glLineWidth(1.0F);
    }

    private static void drawDisc(boolean secondVoiceTheme) {
        if (secondVoiceTheme) {
            float[] tint = ChantClientColor.components();
            GlStateManager.color(tint[0], tint[1], tint[2], 0.95F);
        } else {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 0.95F);
        }
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        GL11.glVertex2f(0.0F, 0.0F);
        for (int i = 0; i <= 24; i++) {
            double angle = Math.PI * 2.0D * i / 24.0D;
            GL11.glVertex2d(Math.cos(angle) * 0.205D, Math.sin(angle) * 0.205D);
        }
        GL11.glEnd();
    }

    private static void drawSpeaker() {
        GlStateManager.color(0.02F, 0.02F, 0.02F, 1.0F);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(-0.135F, -0.07F); GL11.glVertex2f(-0.075F, -0.07F);
        GL11.glVertex2f(-0.075F, 0.07F); GL11.glVertex2f(-0.135F, 0.07F);
        GL11.glEnd();
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(-0.075F, -0.07F); GL11.glVertex2f(0.055F, -0.145F);
        GL11.glVertex2f(0.055F, 0.145F); GL11.glVertex2f(-0.075F, 0.07F);
        GL11.glEnd();

        GL11.glLineWidth(2.2F);
        for (int wave = 0; wave < 3; wave++) {
            double radius = 0.075D + wave * 0.035D;
            GL11.glBegin(GL11.GL_LINE_STRIP);
            for (int i = 0; i <= 12; i++) {
                double angle = -Math.PI / 3.0D + (Math.PI * 2.0D / 3.0D) * i / 12.0D;
                GL11.glVertex2d(0.025D + Math.cos(angle) * radius,
                        Math.sin(angle) * radius * 1.15D);
            }
            GL11.glEnd();
        }
    }

    private static void drawMuteSlash(boolean secondVoiceTheme) {
        if (secondVoiceTheme) {
            GlStateManager.color(1.0F, 0.8F, 0.15F, 1.0F);
        } else {
            GlStateManager.color(0.95F, 0.08F, 0.08F, 1.0F);
        }
        GL11.glLineWidth(2.8F);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * 2.0D * i / 24.0D;
            GL11.glVertex2d(Math.cos(angle) * 0.19D, Math.sin(angle) * 0.19D);
        }
        GL11.glEnd();
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2f(-0.15F, 0.15F);
        GL11.glVertex2f(0.15F, -0.15F);
        GL11.glEnd();
        GL11.glLineWidth(1.0F);
    }

    private static final class MuteMarker {
        private final int dimension;
        private final long expiration;
        private final boolean secondVoiceTheme;

        private MuteMarker(int dimension, long expiration, boolean secondVoiceTheme) {
            this.dimension = dimension;
            this.expiration = expiration;
            this.secondVoiceTheme = secondVoiceTheme;
        }
    }
}
