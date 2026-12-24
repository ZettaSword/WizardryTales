package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.data.packets.PacketSleepState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Small client-only pose and color effects for the server-owned Sleep state. */
public final class SleepClientVisuals {
    private static final Map<Long, State> STATES = new HashMap<>();
    private static final ThreadLocal<Deque<Boolean>> MATRIX_STACK = ThreadLocal.withInitial(ArrayDeque::new);
    private static final long DIMENSION_HANDOFF_TIMEOUT_MS = 15000L;

    public static void receive(PacketSleepState packet) {
        if (packet == null) return;
        long key = key(packet.getDimension(), packet.getEntityId());
        Minecraft mc = Minecraft.getMinecraft();
        boolean worldReady = mc.world != null && mc.world.provider.getDimension() == packet.getDimension();
        long now = worldReady ? mc.world.getTotalWorldTime() : 0L;
        long receivedAt = System.currentTimeMillis();
        if (!packet.isSleeping()) {
            State previous = STATES.get(key);
            if (previous != null) {
                STATES.put(key, worldReady
                        ? new State(previous.color, now + 8L, false, now, false)
                        : State.waiting(previous.color, false, false, 8, receivedAt));
            }
            return;
        }
        if (packet.getRemainingTicks() <= 0) return;
        State previous = STATES.get(key);
        if (!worldReady) {
            STATES.put(key, State.waiting(packet.getColor(), packet.isCarried(), true,
                    packet.getRemainingTicks(), receivedAt));
            return;
        }
        long start = previous != null && previous.sleeping && !previous.waitingForDimension
                ? previous.startedAt : now;
        STATES.put(key, new State(packet.getColor(), now + packet.getRemainingTicks(),
                packet.isCarried(), start, true));
    }

    @SubscribeEvent
    public void onRenderPre(RenderLivingEvent.Pre<?> event) {
        State state = state(event.getEntity().dimension, event.getEntity().getEntityId());
        Deque<Boolean> stack = MATRIX_STACK.get();
        if (state == null) {
            stack.push(Boolean.FALSE);
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        long now = mc.world == null ? 0L : mc.world.getTotalWorldTime();
        double progress = Math.min(1.0D, Math.max(0.0D, (now - state.startedAt) / 8.0D));
        // A carried sleeper is already fully asleep when it arrives in this
        // client world. Do not replay the standing-to-side animation after a
        // portal changes worlds and the destination receives a fresh state.
        double angle = state.carried ? 88.0D
                : state.sleeping ? 88.0D * progress : 88.0D * (1.0D - progress);
        if (angle < 0.5D) {
            stack.push(Boolean.FALSE);
            return;
        }
        stack.push(Boolean.TRUE);
        double pivotY = Math.max(0.25D, event.getEntity().height * 0.53D);
        double radians = Math.toRadians(angle);
        double verticalHalfExtent = Math.abs(Math.cos(radians)) * event.getEntity().height * 0.5D
                + Math.abs(Math.sin(radians)) * event.getEntity().width * 0.5D;
        double groundOffset = state.carried ? 0.0D : verticalHalfExtent - pivotY;
        GL11.glPushMatrix();
        // Rolling a tall model onto its side moves its bounding silhouette upward
        // around the torso pivot. Lower the uncarried pose by that exact extent so
        // the body rests on the mob's feet position instead of hovering over it.
        GL11.glTranslated(0.0D, groundOffset, 0.0D);
        // RenderLivingEvent.Pre fires before RenderLivingBase applies the entity's
        // camera-relative translation. Rotate around that future entity position,
        // otherwise the later translation is rotated too and the mob appears to
        // rise or sink as the camera moves closer or farther away.
        GL11.glTranslated(event.getX(), event.getY() + pivotY, event.getZ());
        GL11.glRotated(angle, 0.0D, 0.0D, 1.0D);
        GL11.glTranslated(-event.getX(), -event.getY() - pivotY, -event.getZ());
    }

    @SubscribeEvent
    public void onRenderPost(RenderLivingEvent.Post<?> event) {
        Deque<Boolean> stack = MATRIX_STACK.get();
        if (!stack.isEmpty() && stack.pop()) GL11.glPopMatrix();
        if (stack.isEmpty()) MATRIX_STACK.remove();
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            long wallNow = System.currentTimeMillis();
            Iterator<Map.Entry<Long, State>> iterator = STATES.entrySet().iterator();
            while (iterator.hasNext()) {
                State state = iterator.next().getValue();
                if (!state.waitingForDimension || wallNow > state.pendingUntilMillis) iterator.remove();
            }
            return;
        }
        int dimension = mc.world.provider.getDimension();
        long now = mc.world.getTotalWorldTime();
        Iterator<Map.Entry<Long, State>> iterator = STATES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Long, State> entry = iterator.next();
            State state = entry.getValue();
            if (state.waitingForDimension) {
                if ((int) (entry.getKey() >> 32) != dimension) {
                    if (System.currentTimeMillis() > state.pendingUntilMillis) iterator.remove();
                    continue;
                }
                long elapsed = Math.max(0L, (System.currentTimeMillis() - state.receivedAtMillis) / 50L);
                int remaining = Math.max(0, state.remainingTicks - (int) Math.min(Integer.MAX_VALUE, elapsed));
                if (remaining <= 0) {
                    iterator.remove();
                    continue;
                }
                long animationElapsed = state.sleeping ? 0L : Math.min(8L, elapsed);
                state = new State(state.color, now + remaining, state.carried,
                        now - animationElapsed, state.sleeping);
                entry.setValue(state);
            }
            if ((int) (entry.getKey() >> 32) != dimension || now >= state.expiresAt) {
                iterator.remove();
                continue;
            }
            if (!state.sleeping || !state.carried || now % 10L != 0L) continue;
            int entityId = (int) (long) entry.getKey();
            Entity entity = mc.world.getEntityByID(entityId);
            if (entity == null) continue;
            double radius = Math.max(0.15D, Math.min(0.55D, entity.width * 0.45D));
            double angle = (now * 0.18D + entityId) % (Math.PI * 2.0D);
            double red = ((state.color >> 16) & 255) / 255.0D;
            double green = ((state.color >> 8) & 255) / 255.0D;
            double blue = (state.color & 255) / 255.0D;
            mc.world.spawnParticle(EnumParticleTypes.SPELL_MOB, true,
                    entity.posX + Math.cos(angle) * radius,
                    entity.posY + entity.height * 0.55D,
                    entity.posZ + Math.sin(angle) * radius,
                    red, green, blue);
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || STATES.isEmpty()) return;
        int dimension = mc.world.provider.getDimension();
        double tick = mc.world.getTotalWorldTime() + event.getPartialTicks();
        for (Map.Entry<Long, State> entry : STATES.entrySet()) {
            State state = entry.getValue();
            if (!state.sleeping || (int) (entry.getKey() >> 32) != dimension) continue;
            Entity entity = mc.world.getEntityByID((int) (long) entry.getKey());
            if (entity == null || entity.isInvisible()
                    || entity.getDistanceSq(mc.player) > 64.0D * 64.0D) continue;
            renderZs(mc, entity, state.color, tick, event.getPartialTicks());
        }
    }

    private static void renderZs(Minecraft mc, Entity entity, int color, double tick, float partialTicks) {
        double x = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks
                - mc.getRenderManager().viewerPosX;
        double y = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks
                - mc.getRenderManager().viewerPosY + entity.height + 0.28D;
        double z = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks
                - mc.getRenderManager().viewerPosZ;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(-0.025F, -0.025F, 0.025F);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        try {
            int cycle = (int) Math.floor((tick + (entity.getEntityId() & 31)) % 36.0D);
            for (int i = 0; i < 3; i++) {
                int phase = (cycle - i * 7 + 36) % 36;
                if (phase >= 24) continue;
                float fadeIn = Math.min(1.0F, phase / 4.0F);
                float fadeOut = Math.min(1.0F, (24.0F - phase) / 6.0F);
                int alpha = Math.max(0, Math.min(255, (int) (220.0F * fadeIn * fadeOut)));
                if (alpha == 0) continue;
                int tinted = (alpha << 24) | (color & 0xFFFFFF);
                int horizontal = (i - 1) * 11;
                int floatUp = (int) (-phase * 0.45F);
                mc.fontRenderer.drawString("Z", horizontal, floatUp, tinted, true);
            }
        } finally {
            GlStateManager.depthMask(true);
            GlStateManager.enableDepth();
            GlStateManager.disableBlend();
            GlStateManager.enableLighting();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }

    private static State state(int dimension, int entityId) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.world.provider.getDimension() != dimension) return null;
        State state = STATES.get(key(dimension, entityId));
        return state != null && !state.waitingForDimension
                && mc.world.getTotalWorldTime() < state.expiresAt ? state : null;
    }

    private static long key(int dimension, int entityId) {
        return ((long) dimension << 32) ^ (entityId & 0xFFFFFFFFL);
    }

    private static final class State {
        final int color;
        final long expiresAt;
        final boolean carried;
        final long startedAt;
        final boolean sleeping;
        final boolean waitingForDimension;
        final int remainingTicks;
        final long receivedAtMillis;
        final long pendingUntilMillis;

        State(int color, long expiresAt, boolean carried, long startedAt, boolean sleeping) {
            this.color = color & 0xFFFFFF;
            this.expiresAt = expiresAt;
            this.carried = sleeping && carried;
            this.startedAt = startedAt;
            this.sleeping = sleeping;
            this.waitingForDimension = false;
            this.remainingTicks = 0;
            this.receivedAtMillis = 0L;
            this.pendingUntilMillis = 0L;
        }

        private State(int color, boolean carried, boolean sleeping, int remainingTicks, long receivedAtMillis) {
            this.color = color & 0xFFFFFF;
            this.expiresAt = Long.MAX_VALUE;
            this.carried = sleeping && carried;
            this.startedAt = 0L;
            this.sleeping = sleeping;
            this.waitingForDimension = true;
            this.remainingTicks = remainingTicks;
            this.receivedAtMillis = receivedAtMillis;
            this.pendingUntilMillis = receivedAtMillis + DIMENSION_HANDOFF_TIMEOUT_MS;
        }

        static State waiting(int color, boolean carried, boolean sleeping,
                             int remainingTicks, long receivedAtMillis) {
            return new State(color, carried, sleeping, remainingTicks, receivedAtMillis);
        }
    }
}
