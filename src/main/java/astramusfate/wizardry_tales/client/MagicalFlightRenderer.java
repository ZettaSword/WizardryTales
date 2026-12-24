package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.chanting.MagicalFlightMotion;
import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/** Layered feather geometry and a client-only prone pose for forward magical flight. */
public final class MagicalFlightRenderer {
    private static final WingFeather[] PRIMARY = {
            new WingFeather(.28F, .15F, .40F, .44F, .63F, .66F, .170F, .09F, .86F),
            new WingFeather(.40F, .18F, .64F, .50F, 1.00F, .69F, .185F, .08F, .80F),
            new WingFeather(.52F, .14F, .82F, .47F, 1.36F, .62F, .200F, .07F, .74F),
            new WingFeather(.62F, .08F, 1.01F, .36F, 1.61F, .43F, .210F, .06F, .68F),
            new WingFeather(.70F, .01F, 1.13F, .19F, 1.70F, .18F, .210F, .05F, .62F),
            new WingFeather(.73F, -.06F, 1.17F, .00F, 1.66F, -.10F, .200F, .04F, .56F),
            new WingFeather(.69F, -.13F, 1.08F, -.14F, 1.50F, -.34F, .190F, .03F, .50F),
            new WingFeather(.60F, -.18F, .94F, -.30F, 1.25F, -.57F, .180F, .02F, .44F),
            new WingFeather(.48F, -.20F, .72F, -.40F, .99F, -.65F, .170F, .01F, .38F)
    };

    private static final WingFeather[] SECONDARY = {
            new WingFeather(.12F, .07F, .20F, .23F, .38F, .38F, .145F, .00F, .34F),
            new WingFeather(.20F, .09F, .40F, .34F, .68F, .48F, .155F, .02F, .40F),
            new WingFeather(.30F, .08F, .55F, .30F, .94F, .46F, .165F, .04F, .46F),
            new WingFeather(.41F, .04F, .73F, .22F, 1.18F, .34F, .170F, .06F, .52F),
            new WingFeather(.50F, -.02F, .85F, .09F, 1.27F, .14F, .170F, .08F, .58F),
            new WingFeather(.51F, -.08F, .83F, -.06F, 1.18F, -.13F, .160F, .10F, .64F),
            new WingFeather(.45F, -.12F, .72F, -.18F, .99F, -.34F, .150F, .12F, .70F)
    };

    private static final WingFeather[] COVERTS = {
            new WingFeather(.08F, .04F, .17F, .17F, .32F, .24F, .115F, .07F, .30F),
            new WingFeather(.16F, .04F, .31F, .22F, .50F, .30F, .125F, .06F, .36F),
            new WingFeather(.25F, .02F, .45F, .20F, .69F, .27F, .130F, .05F, .42F),
            new WingFeather(.34F, -.02F, .57F, .13F, .85F, .15F, .132F, .04F, .48F),
            new WingFeather(.38F, -.07F, .60F, .02F, .87F, -.02F, .130F, .03F, .54F),
            new WingFeather(.36F, -.12F, .55F, -.13F, .77F, -.21F, .125F, .02F, .60F),
            new WingFeather(.30F, -.16F, .44F, -.23F, .60F, -.33F, .115F, .01F, .66F)
    };

    private static final Set<EntityPlayer> POSED = Collections.newSetFromMap(new IdentityHashMap<EntityPlayer, Boolean>());
    private static final Map<EntityPlayer, LimbMotion> SUPPRESSED_LIMBS = new IdentityHashMap<>();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void beginGlidePose(RenderPlayerEvent.Pre event) {
        EntityPlayer player = event.getEntityPlayer();
        MagicalFlightClientHandler.State state = MagicalFlightClientHandler.getState(player);
        if (state == null || !state.active) return;

        if (state.powered || state.gliding || state.brakingState || (!player.onGround && !state.grounded)) {
            SUPPRESSED_LIMBS.put(player,
                    new LimbMotion(player.limbSwing, player.limbSwingAmount, player.prevLimbSwingAmount));
            player.limbSwing = 0.0F;
            player.limbSwingAmount = 0.0F;
            player.prevLimbSwingAmount = 0.0F;
        }

        float blend = updateGlidePose(state, state.powered || state.gliding || state.brakingState);
        if (blend <= 0.01F) return;

        float partial = event.getPartialRenderTick();
        float bodyYaw = interpolateAngle(player.prevRenderYawOffset, player.renderYawOffset, partial);
        float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * partial;
        float localYaw = 180.0F - bodyYaw;
        double x = event.getX();
        double y = event.getY() + player.height * 0.5D;
        double z = event.getZ();

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(localYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate((-90.0F - pitch) * blend, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(-localYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.translate(-x, -y, -z);
        POSED.add(player);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void endGlidePose(RenderPlayerEvent.Post event) {
        if (POSED.remove(event.getEntityPlayer())) GlStateManager.popMatrix();
        LimbMotion saved = SUPPRESSED_LIMBS.remove(event.getEntityPlayer());
        if (saved != null) {
            event.getEntityPlayer().limbSwing = saved.limbSwing;
            event.getEntityPlayer().limbSwingAmount = saved.limbSwingAmount;
            event.getEntityPlayer().prevLimbSwingAmount = saved.previousLimbSwingAmount;
        }
    }

    @SubscribeEvent
    public void renderWings(RenderPlayerEvent.Post event) {
        if (!Tales.effects.enabled || !VoiceChantSettings.thirdPersonAnimation) return;
        EntityPlayer player = event.getEntityPlayer();
        Minecraft mc = Minecraft.getMinecraft();
        if (player.isInvisible() || (player == mc.player && mc.gameSettings.thirdPersonView == 0)) return;
        MagicalFlightClientHandler.State state = MagicalFlightClientHandler.getState(player);
        if (state == null || !state.effects) return;

        boolean glidePoseActive = state.active && (state.powered || state.gliding || state.brakingState);
        float glidePose = updateGlidePose(state, glidePoseActive);
        double now = player.world.getTotalWorldTime() + event.getPartialRenderTick();
        float targetUnfold = state.active && state.mode != MagicalFlightMotion.MODE_GROUNDED
                ? smooth((float) ((now - state.startTick) / 9.0D)) : 0.0F;
        state.wingUnfold += (targetUnfold - state.wingUnfold) * 0.35F;
        if (Math.abs(targetUnfold - state.wingUnfold) < 0.005F) state.wingUnfold = targetUnfold;
        float unfold = state.wingUnfold;
        if (unfold <= 0.005F) return;

        float speed = (float) MagicalFlightMotion.speedRatio(
                new net.minecraft.util.math.Vec3d(player.motionX, player.motionY, player.motionZ), state.maximumSpeed);
        boolean braking = state.brakingState;
        float flapAmount;
        if (state.hovering) flapAmount = 2.8F;
        else if (state.powered) flapAmount = 11.0F - speed * 7.0F;
        else if (braking) flapAmount = 6.5F;
        else flapAmount = 1.8F;
        float flap = (float) Math.sin((player.ticksExisted + event.getPartialRenderTick()) * 0.115F) * flapAmount;
        float spread = braking ? 1.16F : state.powered ? 1.0F - speed * 0.12F : 1.0F;
        if (!state.active) spread *= 0.25F + 0.75F * unfold;

        int color = state.color & 0xFFFFFF;
        float red = ((color >> 16) & 255) / 255.0F;
        float green = ((color >> 8) & 255) / 255.0F;
        float blue = (color & 255) / 255.0F;
        float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch)
                * event.getPartialRenderTick();
        float wingPitch = (-90.0F - pitch) * glidePose;

        GlStateManager.pushMatrix();
        GlStateManager.translate(event.getX(), event.getY() + player.height * 0.70D, event.getZ());
        GlStateManager.rotate(180.0F - player.renderYawOffset, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(wingPitch, 1.0F, 0.0F, 0.0F);
        GlStateManager.translate(0.0D, 0.0D, 0.18D);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        GlStateManager.disableLighting();
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);

        renderWing(-1, flap, spread, speed * glidePose, unfold, red, green, blue);
        renderWing(1, flap, spread, speed * glidePose, unfold, red, green, blue);

        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }

    private static void renderWing(int side, float flap, float spread, float streamline, float unfold,
                                   float red, float green, float blue) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(side * 0.045F, 0.0F, 0.0F);
        GlStateManager.rotate(side * flap, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(-side * streamline * 21.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.scale(side * spread, 1.0F, 1.0F);

        renderFeatherLayer(SECONDARY, unfold, flap, 0.000F, 1.38F, 0.28F, red, green, blue, 0.14F);
        renderFeatherLayer(PRIMARY, unfold, flap, 0.012F, 1.32F, 0.30F, red, green, blue, 0.14F);
        renderFeatherLayer(COVERTS, unfold, flap, 0.027F, 1.30F, 0.32F, red, green, blue, 0.16F);
        renderFeatherLayer(SECONDARY, unfold, flap, 0.034F, 1.02F, 0.62F, red, green, blue, 0.68F);
        renderFeatherLayer(PRIMARY, unfold, flap, 0.046F, 1.02F, 0.60F, red, green, blue, 0.70F);
        renderFeatherLayer(COVERTS, unfold, flap, 0.058F, 1.02F, 0.64F, red, green, blue, 0.72F);
        renderFeatherLayer(SECONDARY, unfold, flap, 0.068F, 0.34F, 1.10F, red, green, blue, 0.88F);
        renderFeatherLayer(PRIMARY, unfold, flap, 0.076F, 0.34F, 1.10F, red, green, blue, 0.90F);
        renderFeatherLayer(COVERTS, unfold, flap, 0.082F, 0.34F, 1.08F, red, green, blue, 0.88F);

        GlStateManager.popMatrix();
    }

    private static void renderFeatherLayer(WingFeather[] feathers, float unfold, float flap,
                                           float z, float widthScale, float brightness,
                                           float red, float green, float blue, float alphaScale) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (WingFeather feather : feathers) {
            float featherOpen = smooth((unfold - feather.delay) / (1.0F - feather.delay * 0.35F));
            if (featherOpen <= 0.012F) continue;
            emitFeather(buffer, feather, featherOpen, flap, z, widthScale, brightness,
                    red, green, blue, alphaScale);
        }
        Tessellator.getInstance().draw();
    }

    private static void emitFeather(BufferBuilder buffer, WingFeather feather, float open, float flap,
                                    float z, float widthScale, float brightness,
                                    float red, float green, float blue, float alphaScale) {
        float rootX = feather.rootX;
        float rootY = feather.rootY;
        float controlX = rootX + (feather.controlX - rootX) * open;
        float controlY = rootY + (feather.controlY - rootY) * open;
        float tipX = rootX + (feather.tipX - rootX) * open;
        float tipY = rootY + (feather.tipY - rootY) * open;
        float rotation = (float) Math.toRadians(flap * feather.lag * 0.28F);
        float widthOpen = Math.min(1.0F, open * 1.4F);
        float alpha = Math.min(1.0F, alphaScale * open * (1.0F - feather.delay * 0.42F));
        float cr = Math.min(1.0F, red * brightness);
        float cg = Math.min(1.0F, green * brightness);
        float cb = Math.min(1.0F, blue * brightness);

        for (int step = 0; step < 9; step++) {
            float t0 = step / 9.0F;
            float t1 = (step + 1) / 9.0F;
            Point left0 = featherEdge(feather, rootX, rootY, controlX, controlY, tipX, tipY,
                    t0, rotation, widthScale * widthOpen, -1.0F);
            Point right0 = featherEdge(feather, rootX, rootY, controlX, controlY, tipX, tipY,
                    t0, rotation, widthScale * widthOpen, 1.0F);
            Point left1 = featherEdge(feather, rootX, rootY, controlX, controlY, tipX, tipY,
                    t1, rotation, widthScale * widthOpen, -1.0F);
            Point right1 = featherEdge(feather, rootX, rootY, controlX, controlY, tipX, tipY,
                    t1, rotation, widthScale * widthOpen, 1.0F);
            put(buffer, left0, z, cr, cg, cb, alpha * 0.36F);
            put(buffer, right0, z, cr, cg, cb, alpha * 0.36F);
            put(buffer, right1, z, cr, cg, cb, alpha * 0.30F);
            put(buffer, left1, z, cr, cg, cb, alpha * 0.30F);
        }
    }

    private static Point featherEdge(WingFeather feather, float rootX, float rootY,
                                     float controlX, float controlY, float tipX, float tipY,
                                     float t, float rotation, float widthScale, float edge) {
        float inverse = 1.0F - t;
        float centerX = inverse * inverse * rootX + 2.0F * inverse * t * controlX + t * t * tipX;
        float centerY = inverse * inverse * rootY + 2.0F * inverse * t * controlY + t * t * tipY;
        float tangentX = 2.0F * inverse * (controlX - rootX) + 2.0F * t * (tipX - controlX);
        float tangentY = 2.0F * inverse * (controlY - rootY) + 2.0F * t * (tipY - controlY);
        float length = Math.max(0.001F, (float) Math.sqrt(tangentX * tangentX + tangentY * tangentY));
        float width = feather.width * widthScale * (float) Math.pow(Math.sin(Math.PI * t), 0.72D);
        float x = centerX - tangentY / length * width * edge;
        float y = centerY + tangentX / length * width * edge;
        float fromRootX = x - rootX;
        float fromRootY = y - rootY;
        float cosine = (float) Math.cos(rotation);
        float sine = (float) Math.sin(rotation);
        return new Point(rootX + fromRootX * cosine - fromRootY * sine,
                rootY + fromRootX * sine + fromRootY * cosine);
    }

    private static void put(BufferBuilder buffer, Point point, float z,
                            float red, float green, float blue, float alpha) {
        buffer.pos(point.x, point.y, z).color(red, green, blue,
                Math.max(0.0F, Math.min(1.0F, alpha))).endVertex();
    }

    private static float updateGlidePose(MagicalFlightClientHandler.State state, boolean target) {
        float destination = target ? 1.0F : 0.0F;
        state.glidePose += (destination - state.glidePose) * 0.22F;
        if (Math.abs(destination - state.glidePose) < 0.005F) state.glidePose = destination;
        return state.glidePose;
    }

    private static float interpolateAngle(float previous, float current, float partial) {
        return previous + MathHelper.wrapDegrees(current - previous) * partial;
    }

    private static float smooth(float value) {
        float clamped = Math.max(0.0F, Math.min(1.0F, value));
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }

    private static final class WingFeather {
        private final float rootX, rootY, controlX, controlY, tipX, tipY, width, delay, lag;
        private WingFeather(float rootX, float rootY, float controlX, float controlY,
                            float tipX, float tipY, float width, float delay, float lag) {
            this.rootX = rootX;
            this.rootY = rootY;
            this.controlX = controlX;
            this.controlY = controlY;
            this.tipX = tipX;
            this.tipY = tipY;
            this.width = width;
            this.delay = delay;
            this.lag = lag;
        }
    }

    private static final class Point {
        private final float x, y;
        private Point(float x, float y) { this.x = x; this.y = y; }
    }

    private static final class LimbMotion {
        private final float limbSwing, limbSwingAmount, previousLimbSwingAmount;
        private LimbMotion(float limbSwing, float limbSwingAmount, float previousLimbSwingAmount) {
            this.limbSwing = limbSwing;
            this.limbSwingAmount = limbSwingAmount;
            this.previousLimbSwingAmount = previousLimbSwingAmount;
        }
    }
}
