package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.chanting.MagicalFlightMotion;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketChantColor;
import astramusfate.wizardry_tales.data.packets.PacketMagicalFlightInput;
import astramusfate.wizardry_tales.data.packets.PacketMagicalFlightState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovementInput;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Local prediction for authorized flight plus a bounded client cache for wing rendering. */
public final class MagicalFlightClientHandler {
    private static final Map<Integer, State> STATES = new HashMap<>();
    private static boolean colorSynced;
    private float lastForward;
    private float lastStrafe;
    private float lastVertical;
    private long lastInputSendTick = Long.MIN_VALUE;

    public static void receive(PacketMagicalFlightState packet) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.world.provider.getDimension() != packet.getDimension()) return;
        int id = packet.getEntityId();
        State state = STATES.get(id);
        if (packet.isActive()) {
            if (state == null || !state.active) {
                state = new State(id, mc.world.getTotalWorldTime());
                STATES.put(id, state);
            }
            state.active = true;
            state.dimension = packet.getDimension();
            state.color = packet.getColor();
            state.maximumSpeed = packet.getMaximumSpeed();
            state.acceleration = packet.getAcceleration();
            state.braking = packet.getBraking();
            state.visualOnly = packet.isVisualOnly();
            state.effects = packet.hasEffects();
            applyFlightMode(state, packet.getFlightMode());
            state.lastStateTick = mc.world.getTotalWorldTime();
            state.fadeStartTick = 0L;
            EntityPlayerSP local = mc.player;
            if (local != null && local.getEntityId() == id && !state.visualOnly) {
                if (!state.gravityCaptured) {
                    state.oldNoGravity = local.hasNoGravity();
                    state.ownsNoGravity = !state.oldNoGravity;
                    state.gravityCaptured = true;
                    if (!local.onGround) {
                        local.setNoGravity(true);
                        local.motionX = 0.0D;
                        local.motionY = 0.0D;
                        local.motionZ = 0.0D;
                    }
                }
                if (local.onGround && packet.getFlightMode() == MagicalFlightMotion.MODE_GROUNDED) {
                    state.grounded = true;
                }
            }
        } else {
            if (state != null) {
                state.active = false;
                applyFlightMode(state, MagicalFlightMotion.MODE_GROUNDED);
                state.fadeStartTick = mc.world.getTotalWorldTime();
                state.lastStateTick = state.fadeStartTick;
                releaseGravity(mc, state);
            }
            // The server is authoritative about the final gravity state. This also
            // clears a stale local noGravity flag if activation/deactivation packets
            // crossed with another transformation or the local prediction state.
            EntityPlayerSP local = mc.player;
            if (local != null && local.getEntityId() == id) {
                local.setNoGravity(packet.hasNoGravity());
                local.velocityChanged = true;
            }
        }
    }

    public static State getState(EntityPlayer player) {
        if (player == null || player.world == null) return null;
        State state = STATES.get(player.getEntityId());
        return state != null && state.dimension == player.world.provider.getDimension() ? state : null;
    }

    @SubscribeEvent
    public void onInputUpdate(InputUpdateEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || !(event.getEntityPlayer() instanceof EntityPlayerSP)
                || event.getEntityPlayer() != mc.player) return;
        EntityPlayerSP player = (EntityPlayerSP) event.getEntityPlayer();
        State state = getState(player);
        if (state == null || !state.active || state.visualOnly) return;

        MovementInput movement = event.getMovementInput();
        float sneakScale = movement.sneak ? 0.3F : 1.0F;
        float forward = mc.currentScreen == null ? clamp(movement.moveForward / sneakScale) : 0.0F;
        float strafe = mc.currentScreen == null ? clamp(movement.moveStrafe / sneakScale) : 0.0F;
        float vertical = mc.currentScreen == null ? (movement.jump ? 1.0F : movement.sneak ? -1.0F : 0.0F) : 0.0F;
        long tick = mc.world.getTotalWorldTime();
        boolean takeoffInput = MagicalFlightMotion.isTakeoffInput(
                forward, vertical, player.rotationPitch);
        if (takeoffInput) state.grounded = false;
        else if (!state.grounded && player.onGround) state.grounded = true;
        if (state.grounded) {
            applyFlightMode(state, MagicalFlightMotion.MODE_GROUNDED);
            if (state.ownsNoGravity) {
                player.setNoGravity(state.oldNoGravity);
                state.ownsNoGravity = false;
            }
            if (player.onGround) player.fallDistance = 0.0F;
            sendFlightInput(0.0F, 0.0F, 0.0F, tick);
            return;
        }
        movement.moveForward = 0.0F;
        movement.moveStrafe = 0.0F;
        movement.jump = false;
        movement.sneak = false;

        MagicalFlightMotion.StepResult step = MagicalFlightMotion.stepFlight(
                new Vec3d(player.motionX, player.motionY, player.motionZ),
                player.rotationYaw, player.rotationPitch, forward, strafe, vertical,
                state.maximumSpeed, state.acceleration, state.braking,
                horizontalDrag(player), player.capabilities.isFlying ? 0.6D : 0.98D,
                player.onGround, state.hovering);
        player.setNoGravity(true);
        state.ownsNoGravity = !state.oldNoGravity;
        player.motionX = step.velocity.x;
        player.motionY = step.velocity.y;
        player.motionZ = step.velocity.z;
        player.fallDistance = 0.0F;
        state.grounded = false;
        applyFlightMode(state, step.mode);

        sendFlightInput(forward, strafe, vertical, tick);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) {
            releaseLocalGravity(mc);
            colorSynced = false;
            resetInput();
            clear();
            return;
        }
        if (!colorSynced && mc.getConnection() != null) {
            VoiceChantSettings.load();
            PacketMagic.net.sendToServer(new PacketChantColor(VoiceChantSettings.chantColor));
            colorSynced = true;
        }

        long now = mc.world.getTotalWorldTime();
        Iterator<State> iterator = STATES.values().iterator();
        while (iterator.hasNext()) {
            State state = iterator.next();
            if (state.dimension != mc.world.provider.getDimension()) {
                releaseGravity(mc, state);
                iterator.remove();
                continue;
            }
            if (!state.active && now - state.fadeStartTick > 14L) iterator.remove();
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) {
            releaseLocalGravity(Minecraft.getMinecraft());
            clear();
            colorSynced = false;
        }
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        releaseLocalGravity(Minecraft.getMinecraft());
        clear();
        colorSynced = false;
    }

    private static void releaseGravity(Minecraft mc, State state) {
        if (mc.player != null && mc.player.getEntityId() == state.entityId && state.gravityCaptured
                && state.ownsNoGravity && !mc.player.getEntityData().getBoolean("wizardry_tales_transform_flying")) {
            mc.player.setNoGravity(state.oldNoGravity);
        }
        state.gravityCaptured = false;
    }

    private static void releaseLocalGravity(Minecraft mc) {
        if (mc.player == null) return;
        State state = STATES.get(mc.player.getEntityId());
        if (state != null) releaseGravity(mc, state);
    }

    private static void clear() {
        STATES.clear();
    }

    private static void applyFlightMode(State state, int mode) {
        state.mode = Math.max(MagicalFlightMotion.MODE_GROUNDED,
                Math.min(MagicalFlightMotion.MODE_HOVERING, mode));
        state.powered = state.mode == MagicalFlightMotion.MODE_POWERED;
        state.gliding = state.mode == MagicalFlightMotion.MODE_GLIDING;
        state.brakingState = state.mode == MagicalFlightMotion.MODE_BRAKING;
        state.hovering = state.mode == MagicalFlightMotion.MODE_HOVERING;
        state.grounded = state.mode == MagicalFlightMotion.MODE_GROUNDED;
    }

    private void resetInput() {
        lastForward = lastStrafe = lastVertical = 0.0F;
        lastInputSendTick = Long.MIN_VALUE;
    }

    private void sendFlightInput(float forward, float strafe, float vertical, long tick) {
        boolean changed = Math.abs(forward - lastForward) > 0.01F
                || Math.abs(strafe - lastStrafe) > 0.01F || Math.abs(vertical - lastVertical) > 0.01F;
        if (changed || lastInputSendTick == Long.MIN_VALUE || tick - lastInputSendTick >= 5L) {
            PacketMagic.net.sendToServer(new PacketMagicalFlightInput(forward, strafe, vertical));
            lastForward = forward;
            lastStrafe = strafe;
            lastVertical = vertical;
            lastInputSendTick = tick;
        }
    }

    private static float clamp(float value) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return 0.0F;
        return Math.max(-1.0F, Math.min(1.0F, value));
    }

    private static double horizontalDrag(EntityPlayer player) {
        if (player == null || !player.onGround) return 0.91D;
        float slipperiness = player.world.getBlockState(player.getPosition().down()).getBlock().slipperiness;
        return MagicalFlightMotion.horizontalDrag(true, slipperiness);
    }

    public static final class State {
        public final int entityId;
        public int dimension;
        public boolean active;
        public int color;
        public float maximumSpeed;
        public float acceleration;
        public float braking;
        public boolean visualOnly;
        public boolean effects;
        public int mode;
        public boolean powered;
        public boolean gliding;
        public boolean brakingState;
        public boolean hovering;
        public boolean grounded;
        public float glidePose;
        public float wingUnfold;
        public long startTick;
        public long fadeStartTick;
        public long lastStateTick;
        private boolean gravityCaptured;
        private boolean oldNoGravity;
        private boolean ownsNoGravity;

        private State(int entityId, long startTick) {
            this.entityId = entityId;
            this.startTick = startTick;
            this.lastStateTick = startTick;
            this.mode = MagicalFlightMotion.MODE_GROUNDED;
        }
    }
}
