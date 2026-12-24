package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.packets.PacketMagicalFlightState;
import astramusfate.wizardry_tales.events.RacialMechanics;
import astramusfate.wizardry_tales.suppression.ChantingSuppression;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-authoritative lifetime, steering, strain and cleanup for magical player flight. */
public final class FlyManager {
    private static final String ACTIVE = "wizardry_tales_magical_flight_active";
    private static final String EXPIRES = "wizardry_tales_magical_flight_expires";
    private static final String DIMENSION = "wizardry_tales_magical_flight_dimension";
    private static final String MAX_SPEED = "wizardry_tales_magical_flight_speed";
    private static final String COLOR = "wizardry_tales_magical_flight_color";
    private static final String SECOND_VOICE = "wizardry_tales_magical_flight_second_voice";
    private static final String NEXT_UPKEEP = "wizardry_tales_magical_flight_next_upkeep";
    private static final String NEXT_VELOCITY_SYNC = "wizardry_tales_magical_flight_next_velocity_sync";
    private static final String VISUAL_ONLY = "wizardry_tales_magical_flight_visual_only";
    private static final String EFFECTS = "wizardry_tales_magical_flight_effects";
    private static final String FLIGHT_MODE = "wizardry_tales_magical_flight_mode";
    private static final String LANDED = "wizardry_tales_magical_flight_landed";
    private static final String OLD_NO_GRAVITY = "wizardry_tales_magical_flight_old_no_gravity";
    private static final String OWNS_NO_GRAVITY = "wizardry_tales_magical_flight_owns_no_gravity";
    private static final String COLOR_PREFERENCE = "wizardry_tales_chant_color_preference";
    private static final String TRANSFORM_FLIGHT = "wizardry_tales_transform_flying";
    private static final String TRANSFORM_UNTIL = "wizardry_tales_transform_until";

    private static final Map<UUID, InputState> INPUTS = new HashMap<>();

    public static boolean canStart(EntityPlayerMP player) {
        return player != null && !player.world.isRemote && player.isEntityAlive();
    }

    public static int getChantColor(EntityPlayer player) {
        if (player == null) return ChantTheme.GOLD;
        NBTTagCompound data = player.getEntityData();
        return data.hasKey(COLOR_PREFERENCE) ? data.getInteger(COLOR_PREFERENCE) & 0xFFFFFF : ChantTheme.GOLD;
    }

    public static void setChantColorPreference(EntityPlayerMP player, int color) {
        if (player == null || player.world.isRemote) return;
        player.getEntityData().setInteger(COLOR_PREFERENCE, color & 0xFFFFFF);
    }

    public static boolean start(EntityPlayerMP recipient, int durationTicks,
                                float power, int color, boolean secondVoice, boolean effects) {
        if (!canStart(recipient)) return false;
        NBTTagCompound data = recipient.getEntityData();
        long now = recipient.world.getTotalWorldTime();
        int dimension = recipient.world.provider.getDimension();
        boolean hadActiveState = data.getBoolean(ACTIVE);
        boolean alreadyActive = data.getBoolean(ACTIVE)
                && data.getInteger(DIMENSION) == dimension && data.getLong(EXPIRES) > now;
        if (hadActiveState && !alreadyActive) stop(recipient, false);
        // Spectators already have unrestricted camera movement. Creative players retain
        // their existing abilities, while the Chanting controller supplies only propulsion.
        boolean visualOnly = recipient.isSpectator();
        if (!alreadyActive) {
            data.setBoolean(OLD_NO_GRAVITY, recipient.hasNoGravity());
            data.setBoolean(OWNS_NO_GRAVITY, !visualOnly && !recipient.hasNoGravity());
            INPUTS.remove(recipient.getUniqueID());
            data.setInteger(FLIGHT_MODE, recipient.onGround
                    ? MagicalFlightMotion.MODE_GROUNDED : MagicalFlightMotion.MODE_HOVERING);
            data.setBoolean(LANDED, recipient.onGround);
        }
        int maximumDuration = Math.max(1, Math.min(3600, Tales.chanting.flyMaximumDurationSeconds)) * 20;
        long requestedExpiry = now + Math.max(1, Math.min(maximumDuration, durationTicks));
        data.setBoolean(ACTIVE, true);
        data.setInteger(DIMENSION, dimension);
        data.setLong(EXPIRES, alreadyActive ? Math.max(data.getLong(EXPIRES), requestedExpiry) : requestedExpiry);
        data.setFloat(MAX_SPEED, maximumSpeed(power));
        data.setInteger(COLOR, color & 0xFFFFFF);
        data.setBoolean(SECOND_VOICE, secondVoice);
        data.setBoolean(VISUAL_ONLY, visualOnly);
        data.setBoolean(EFFECTS, effects);
        data.setLong(NEXT_UPKEEP, now + 20L);
        data.setLong(NEXT_VELOCITY_SYNC, now + 5L);
        if (!visualOnly && !recipient.onGround && !alreadyActive) {
            recipient.setNoGravity(true);
            recipient.motionX = 0.0D;
            recipient.motionY = 0.0D;
            recipient.motionZ = 0.0D;
            recipient.fallDistance = 0.0F;
            recipient.velocityChanged = true;
        }
        recipient.fallDistance = 0.0F;
        if (recipient instanceof EntityPlayerMP) {
            recipient.sendMessage(new TextComponentString("Magical flight is active for "
                    + Math.max(1, Math.min(maximumDuration / 20, durationTicks / 20)) + " seconds."));
        }
        broadcast(recipient, dimension, true);
        return true;
    }

    public static boolean isActive(EntityPlayer player) {
        if (player == null || player.world == null || player.world.isRemote) return false;
        NBTTagCompound data = player.getEntityData();
        return data.getBoolean(ACTIVE) && data.getInteger(DIMENSION) == player.world.provider.getDimension()
                && data.getLong(EXPIRES) > player.world.getTotalWorldTime();
    }

    /** Called only by the authenticated client packet handler; input is clamped before storage. */
    public static void updateInput(EntityPlayerMP player, float forward, float strafe, float vertical) {
        if (!isActive(player)) return;
        InputState input = new InputState(clampInput(forward), clampInput(strafe),
                clampInput(vertical), player.world.getTotalWorldTime());
        INPUTS.put(player.getUniqueID(), input);
        NBTTagCompound data = player.getEntityData();
        boolean launchInput = MagicalFlightMotion.isTakeoffInput(
                input.forward, input.vertical, player.rotationPitch);
        if (launchInput) data.removeTag(LANDED);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.player instanceof EntityPlayerMP)
                || event.player.world.isRemote) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        NBTTagCompound data = player.getEntityData();
        if (!data.getBoolean(ACTIVE)) return;
        long now = player.world.getTotalWorldTime();
        int dimension = player.world.provider.getDimension();
        if (!player.isEntityAlive() || now >= data.getLong(EXPIRES)
                || dimension != data.getInteger(DIMENSION)) {
            stop(player, false);
            return;
        }
        if (!Tales.chanting.chanting || ChantingCodex.isPowerDisabled("fly")
                || !ChantingCodex.canUseFeature(player, ChantingCodex.findPowerFeature("fly"))
                || !RacialMechanics.canCastMagic(player)
                || ChantingSuppression.blocksCast(player.world, player, player, player.getPosition(),
                        Collections.singletonList("fly"))) {
            stop(player, false);
            player.sendMessage(new TextComponentString("Magical flight ended in an anti-magic area or restriction."));
            return;
        }

        if (!data.getBoolean(VISUAL_ONLY)) {
            InputState input = INPUTS.get(player.getUniqueID());
            if (input == null || now - input.updatedAt > 20L) {
                input = InputState.STILL;
            }
            boolean launchInput = MagicalFlightMotion.isTakeoffInput(
                    input.forward, input.vertical, player.rotationPitch);
            // Landing is latched until deliberate takeoff input. Client/server ground
            // flags can differ for a tick around collision resolution; using each raw
            // flag to re-enter flight caused the grounded and glide poses to alternate.
            if (data.getBoolean(LANDED)) {
                if (launchInput) data.removeTag(LANDED);
            } else if (player.onGround && !launchInput) {
                data.setBoolean(LANDED, true);
            }
            if (data.getBoolean(LANDED)) {
                INPUTS.remove(player.getUniqueID());
                setFlightMode(player, data, MagicalFlightMotion.MODE_GROUNDED);
                if (data.getBoolean(OWNS_NO_GRAVITY)) {
                    // Hand physics back once at touchdown instead of fighting vanilla
                    // collision resolution on every grounded tick.
                    if (!hasActiveTransformFlight(player, data)) {
                        player.setNoGravity(data.getBoolean(OLD_NO_GRAVITY));
                    }
                    data.setBoolean(OWNS_NO_GRAVITY, false);
                }
                if (player.onGround) player.fallDistance = 0.0F;
            } else {
                player.setNoGravity(true);
                data.setBoolean(OWNS_NO_GRAVITY, !data.getBoolean(OLD_NO_GRAVITY));
                double oldX = player.motionX;
                double oldY = player.motionY;
                double oldZ = player.motionZ;
                MagicalFlightMotion.StepResult step = MagicalFlightMotion.stepFlight(
                        new Vec3d(player.motionX, player.motionY, player.motionZ),
                        player.rotationYaw, player.rotationPitch, input.forward, input.strafe, input.vertical,
                        data.getFloat(MAX_SPEED), Tales.chanting.flyAccelerationPerTick,
                        Tales.chanting.flyBrakingPerTick, horizontalDrag(player),
                        player.capabilities.isFlying ? 0.6D : 0.98D,
                        player.onGround, data.getInteger(FLIGHT_MODE) == MagicalFlightMotion.MODE_HOVERING);
                player.motionX = step.velocity.x;
                player.motionY = step.velocity.y;
                player.motionZ = step.velocity.z;
                player.fallDistance = 0.0F;
                setFlightMode(player, data, step.mode);
                if ((Math.abs(oldX - step.velocity.x) > 1.0E-4D
                        || Math.abs(oldY - step.velocity.y) > 1.0E-4D
                        || Math.abs(oldZ - step.velocity.z) > 1.0E-4D)
                        && now >= data.getLong(NEXT_VELOCITY_SYNC)) {
                    player.velocityChanged = true;
                    data.setLong(NEXT_VELOCITY_SYNC, now + 5L);
                }
            }
        }

        if (now >= data.getLong(NEXT_UPKEEP)) {
            double ratio = MagicalFlightMotion.speedRatio(new Vec3d(player.motionX, player.motionY, player.motionZ),
                    data.getFloat(MAX_SPEED), horizontalDrag(player), 0.98D);
            double hover = Math.max(0.0D, Math.min(1.0D, Tales.chanting.flyHoverStrainMultiplier));
            double workload = hover + (1.0D - hover) * ratio * ratio;
            MagicalLoad.Assessment upkeep = MagicalLoad.assessSustainedUpkeep(player, "fly",
                    Math.max(0.0D, Tales.chanting.flyStrainPerSecond) * workload,
                    data.getBoolean(SECOND_VOICE));
            if (!upkeep.allowed) {
                MagicalLoad.reject(player, upkeep);
                stop(player, false);
                return;
            }
            MagicalLoad.commitSustained(player, upkeep);
            data.setLong(NEXT_UPKEEP, now + 20L);
        }
    }

    @SubscribeEvent
    public void onDimensionChange(PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) stop((EntityPlayerMP) event.player, false);
    }

    @SubscribeEvent
    public void onLogout(PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) stop((EntityPlayerMP) event.player, false);
    }

    @SubscribeEvent
    public void onLogin(PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) stop((EntityPlayerMP) event.player, false);
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP) stop((EntityPlayerMP) event.getEntityLiving(), false);
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getEntityPlayer() instanceof EntityPlayerMP)
                || !(event.getTarget() instanceof EntityPlayerMP)) return;
        EntityPlayerMP target = (EntityPlayerMP) event.getTarget();
        if (isActive(target)) PacketMagic.net.sendTo(statePacket(target, true), (EntityPlayerMP) event.getEntityPlayer());
    }

    public static boolean stop(EntityPlayerMP player, boolean notify) {
        if (player == null) return false;
        NBTTagCompound data = player.getEntityData();
        if (!data.getBoolean(ACTIVE)) return false;
        int oldDimension = data.getInteger(DIMENSION);
        int color = data.getInteger(COLOR) & 0xFFFFFF;
        boolean ownsNoGravity = data.getBoolean(OWNS_NO_GRAVITY);
        boolean oldNoGravity = data.getBoolean(OLD_NO_GRAVITY);
        if (ownsNoGravity && !hasActiveTransformFlight(player, data)) player.setNoGravity(oldNoGravity);
        player.velocityChanged = true;
        data.removeTag(ACTIVE);
        data.removeTag(EXPIRES);
        data.removeTag(DIMENSION);
        data.removeTag(MAX_SPEED);
        data.removeTag(COLOR);
        data.removeTag(SECOND_VOICE);
        data.removeTag(NEXT_UPKEEP);
        data.removeTag(NEXT_VELOCITY_SYNC);
        data.removeTag(VISUAL_ONLY);
        data.removeTag(EFFECTS);
        data.removeTag(FLIGHT_MODE);
        data.removeTag(LANDED);
        data.removeTag(OLD_NO_GRAVITY);
        data.removeTag(OWNS_NO_GRAVITY);
        INPUTS.remove(player.getUniqueID());
        broadcast(player, oldDimension, false, color);
        if (notify) player.sendMessage(new TextComponentString("Magical flight has ended."));
        return true;
    }

    private static void broadcast(EntityPlayerMP player, int dimension, boolean active) {
        broadcast(player, dimension, active, player.getEntityData().getInteger(COLOR) & 0xFFFFFF);
    }

    private static void broadcast(EntityPlayerMP player, int dimension, boolean active, int color) {
        PacketMagic.net.sendToDimension(statePacket(player, dimension, active, color), dimension);
    }

    private static PacketMagicalFlightState statePacket(EntityPlayerMP player, boolean active) {
        NBTTagCompound data = player.getEntityData();
        return statePacket(player, data.getInteger(DIMENSION), active, data.getInteger(COLOR));
    }

    private static PacketMagicalFlightState statePacket(EntityPlayerMP player, int dimension,
                                                        boolean active, int color) {
        NBTTagCompound data = player.getEntityData();
        return new PacketMagicalFlightState(dimension, player.getEntityId(), active, color,
                active ? data.getFloat(MAX_SPEED) : 0.0F,
                (float) Tales.chanting.flyAccelerationPerTick,
                (float) Tales.chanting.flyBrakingPerTick,
                active && data.getBoolean(VISUAL_ONLY),
                active && data.getBoolean(EFFECTS),
                active ? data.getInteger(FLIGHT_MODE) : MagicalFlightMotion.MODE_GROUNDED,
                player.hasNoGravity());
    }

    private static boolean hasActiveTransformFlight(EntityPlayer player, NBTTagCompound data) {
        return data.getBoolean(TRANSFORM_FLIGHT) && data.hasKey(TRANSFORM_UNTIL)
                && data.getLong(TRANSFORM_UNTIL) > player.world.getTotalWorldTime();
    }

    private static void setFlightMode(EntityPlayerMP player, NBTTagCompound data, int mode) {
        int boundedMode = Math.max(MagicalFlightMotion.MODE_GROUNDED,
                Math.min(MagicalFlightMotion.MODE_HOVERING, mode));
        if (data.getInteger(FLIGHT_MODE) == boundedMode) return;
        data.setInteger(FLIGHT_MODE, boundedMode);
        broadcast(player, data.getInteger(DIMENSION), true);
    }

    private static float maximumSpeed(float power) {
        return (float) MagicalFlightMotion.maximumSpeedForPower(power,
                Tales.chanting.flyBaseSpeed, Tales.chanting.flySpeedPerPower,
                Tales.chanting.flyMaximumSpeed);
    }

    private static double horizontalDrag(EntityPlayer player) {
        if (player == null || !player.onGround) return 0.91D;
        float slipperiness = player.world.getBlockState(player.getPosition().down()).getBlock().slipperiness;
        return MagicalFlightMotion.horizontalDrag(true, slipperiness);
    }

    private static float clampInput(float input) {
        if (Float.isNaN(input) || Float.isInfinite(input)) return 0.0F;
        return Math.max(-1.0F, Math.min(1.0F, input));
    }

    private static final class InputState {
        private static final InputState STILL = new InputState(0.0F, 0.0F, 0.0F, Long.MIN_VALUE);
        private final float forward, strafe, vertical;
        private final long updatedAt;
        private InputState(float forward, float strafe, float vertical, long updatedAt) {
            this.forward = forward;
            this.strafe = strafe;
            this.vertical = vertical;
            this.updatedAt = updatedAt;
        }
    }
}
