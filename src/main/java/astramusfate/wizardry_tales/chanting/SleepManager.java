package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketSleepState;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.registry.TalesEffects;
import astramusfate.wizardry_tales.suppression.AntiMagicFieldRegistry;
import astramusfate.wizardry_tales.suppression.ChantingSuppression;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-owned sleeping and short-range magical creature transportation. */
public final class SleepManager {
    private static final String PREFIX = "wizardry_tales_sleep_";
    private static final String ACTIVE = PREFIX + "active";
    private static final String EXPIRES = PREFIX + "expires";
    private static final String COLOR = PREFIX + "color";
    private static final String CASTER = PREFIX + "caster";
    private static final String OLD_NO_AI = PREFIX + "old_no_ai";
    private static final String OLD_NO_GRAVITY = PREFIX + "old_no_gravity";
    private static final String OLD_YAW = PREFIX + "old_yaw";
    private static final String OLD_PITCH = PREFIX + "old_pitch";
    private static final String OLD_HEAD_YAW = PREFIX + "old_head_yaw";
    private static final String OLD_BODY_YAW = PREFIX + "old_body_yaw";
    private static final String OLD_SILENT = PREFIX + "old_silent";
    private static final String CARRIED = PREFIX + "carried";
    private static final String CARRIER = PREFIX + "carrier";
    private static final String CARRY_OLD_NO_GRAVITY = PREFIX + "carry_old_no_gravity";
    private static final String REMAINING_AT_DIMENSION_CHANGE = PREFIX + "remaining";
    private static final Map<UUID, UUID> CARRIERS = new HashMap<>();
    private static final Map<UUID, UUID> CARRIED_BY = new HashMap<>();
    private static final Map<UUID, Long> CROSS_DIMENSION_STARTED = new HashMap<>();

    public SleepManager() { }

    public static boolean canSleep(EntityLivingBase target) {
        return target != null && !target.world.isRemote && target.isEntityAlive()
                && !(target instanceof EntityPlayer) && target instanceof EntityLiving
                && !(target instanceof EntityDragon) && !(target instanceof EntityWither)
                && target.width <= 4.0F && target.height <= 4.0F;
    }

    public static boolean sleep(EntityLivingBase target, EntityLivingBase caster, int durationSeconds) {
        if (!canSleep(target) || caster == null || caster.world != target.world
                || ChantingCodex.isPowerDisabled("sleep")) return false;
        NBTTagCompound data = target.getEntityData();
        long now = target.world.getTotalWorldTime();
        if (data.getBoolean(ACTIVE) && now < data.getLong(EXPIRES)) {
            data.setLong(EXPIRES, now + clampSeconds(durationSeconds) * 20L);
            sync(target, true, data.getBoolean(CARRIED), data.getInteger(COLOR));
            return true;
        }

        data.setBoolean(ACTIVE, true);
        data.setLong(EXPIRES, now + clampSeconds(durationSeconds) * 20L);
        data.setBoolean(OLD_NO_AI, ((EntityLiving) target).isAIDisabled());
        data.setBoolean(OLD_NO_GRAVITY, target.hasNoGravity());
        data.setFloat(OLD_YAW, target.rotationYaw);
        data.setFloat(OLD_PITCH, target.rotationPitch);
        data.setFloat(OLD_HEAD_YAW, target.rotationYawHead);
        data.setFloat(OLD_BODY_YAW, target.renderYawOffset);
        data.setBoolean(OLD_SILENT, target.isSilent());
        data.setInteger(COLOR, FlyManager.getChantColor(caster instanceof EntityPlayer
                ? (EntityPlayer) caster : null));
        data.setUniqueId(CASTER, caster.getUniqueID());
        target.setSilent(true);
        ((EntityLiving) target).setNoAI(true);
        stopHorizontalMovement(target);
        target.fallDistance = 0.0F;
        sync(target, true, false, data.getInteger(COLOR));
        return true;
    }

    public static boolean isSleeping(Entity entity) {
        return entity instanceof EntityLivingBase && isSleeping((EntityLivingBase) entity);
    }

    public static boolean isSleeping(EntityLivingBase target) {
        return target != null && target.getEntityData().getBoolean(ACTIVE)
                && target.world.getTotalWorldTime() < target.getEntityData().getLong(EXPIRES);
    }

    public static boolean cancel(EntityLivingBase target) {
        if (!isSleeping(target)) return false;
        wake(target);
        return true;
    }

    public static boolean isCarrying(EntityPlayer player) {
        return player != null && CARRIERS.containsKey(player.getUniqueID());
    }

    /** Marks a portal handoff so a briefly missing entity is retried instead of detached. */
    public static void beginPortalTransfer(EntityPlayer player) {
        if (player != null && !player.world.isRemote && isCarrying(player)) {
            CROSS_DIMENSION_STARTED.put(player.getUniqueID(), System.currentTimeMillis());
        }
    }

    /** Carried creatures are moved with their owner after the owner crosses a portal. */
    public static boolean isCarriedEntity(Entity entity) {
        return isSleeping(entity) && entity.getEntityData().getBoolean(CARRIED);
    }

    public static boolean pickup(EntityPlayer player, EntityLivingBase target) {
        if (player == null || target == null || player.world.isRemote || !isSleeping(target)
                || player.world != target.world || !player.getHeldItemMainhand().isEmpty()
                || isCarrying(player) || CARRIED_BY.containsKey(target.getUniqueID())) return false;
        if (ChantingSuppression.blocksExistingTransportation(player.world, player, target,
                player.getPosition(), target.getPosition())) return false;

        Vec3d destination = findCarryPosition(player, target);
        if (destination == null) return false;
        UUID playerId = player.getUniqueID();
        UUID mobId = target.getUniqueID();
        NBTTagCompound data = target.getEntityData();
        data.setBoolean(CARRIED, true);
        data.setUniqueId(CARRIER, playerId);
        data.setBoolean(CARRY_OLD_NO_GRAVITY, target.hasNoGravity());
        CARRIERS.put(playerId, mobId);
        CARRIED_BY.put(mobId, playerId);
        CROSS_DIMENSION_STARTED.remove(playerId);
        target.setNoGravity(true);
        target.setPosition(destination.x, destination.y, destination.z);
        target.motionX = target.motionY = target.motionZ = 0.0D;
        target.fallDistance = 0.0F;
        ((EntityLiving) target).setNoAI(true);
        sync(target, true, true, data.getInteger(COLOR));
        return true;
    }

    public static boolean release(EntityPlayer player) {
        if (player == null || player.world.isRemote) return false;
        UUID mobId = CARRIERS.remove(player.getUniqueID());
        CROSS_DIMENSION_STARTED.remove(player.getUniqueID());
        if (mobId == null) return false;
        CARRIED_BY.remove(mobId);
        Entity entity = findLoadedEntity(player, mobId);
        if (!(entity instanceof EntityLivingBase)) return true;
        EntityLivingBase target = (EntityLivingBase) entity;
        NBTTagCompound data = target.getEntityData();
        restoreCarryGravity(target, data);
        data.removeTag(CARRIED);
        data.removeTag(CARRIER);
        target.motionX = target.motionZ = 0.0D;
        target.motionY = Math.min(target.motionY, 0.0D);
        sync(target, isSleeping(target), false, data.getInteger(COLOR));
        return true;
    }

    private static void wake(EntityLivingBase target) {
        NBTTagCompound data = target.getEntityData();
        if (!data.getBoolean(ACTIVE)) return;
        UUID carrier = data.hasUniqueId(CARRIER) ? data.getUniqueId(CARRIER) : null;
        if (carrier != null) {
            CARRIERS.remove(carrier);
            CROSS_DIMENSION_STARTED.remove(carrier);
            CARRIED_BY.remove(target.getUniqueID());
        }
        restoreCarryGravity(target, data);
        data.setBoolean(ACTIVE, false);
        if (target instanceof EntityLiving) ((EntityLiving) target).setNoAI(data.getBoolean(OLD_NO_AI));
        target.setNoGravity(data.getBoolean(OLD_NO_GRAVITY));
        target.rotationYaw = data.getFloat(OLD_YAW);
        target.rotationPitch = data.getFloat(OLD_PITCH);
        target.rotationYawHead = data.getFloat(OLD_HEAD_YAW);
        target.renderYawOffset = data.getFloat(OLD_BODY_YAW);
        target.setSilent(data.getBoolean(OLD_SILENT));
        target.prevRotationYaw = target.rotationYaw;
        target.prevRotationPitch = target.rotationPitch;
        target.prevRotationYawHead = target.rotationYawHead;
        target.prevRenderYawOffset = target.renderYawOffset;
        data.removeTag(CARRIED);
        data.removeTag(CARRIER);
        data.removeTag(CARRY_OLD_NO_GRAVITY);
        data.removeTag(EXPIRES);
        sync(target, false, false, data.getInteger(COLOR));
        for (String key : new String[]{OLD_NO_AI, OLD_NO_GRAVITY, OLD_YAW, OLD_PITCH,
                OLD_HEAD_YAW, OLD_BODY_YAW, OLD_SILENT, CASTER}) data.removeTag(key);
    }

    private static void restoreCarryGravity(EntityLivingBase target, NBTTagCompound data) {
        if (data.getBoolean(CARRIED)) {
            target.setNoGravity(data.getBoolean(CARRY_OLD_NO_GRAVITY));
        }
        data.removeTag(CARRY_OLD_NO_GRAVITY);
    }

    private static void updateCarried(EntityPlayer player) {
        UUID mobId = CARRIERS.get(player.getUniqueID());
        if (mobId == null) return;
        Entity entity = findLoadedEntity(player, mobId);
        if (entity == null && isPortalTransferPending(player)) {
            followPlayerThroughPortal(player);
            return;
        }
        if (!(entity instanceof EntityLivingBase) || entity.isDead || !isSleeping(entity)) {
            release(player);
            return;
        }
        EntityLivingBase target = (EntityLivingBase) entity;
        if (player.isDead) {
            release(player);
            return;
        }
        if (player.world != target.world) {
            if (!CROSS_DIMENSION_STARTED.containsKey(player.getUniqueID())) beginPortalTransfer(player);
            long now = System.currentTimeMillis();
            Long started = CROSS_DIMENSION_STARTED.get(player.getUniqueID());
            // The dimension event can fire before the carried entity is available
            // to the destination world. Retry the transfer on later server ticks
            // instead of leaving it behind after one failed lookup/change.
            if (followPlayerThroughPortal(player)) return;
            if (started != null && now - started > 15000L) release(player);
            return;
        }
        CROSS_DIMENSION_STARTED.remove(player.getUniqueID());
        Vec3d position = findCarryPosition(player, target);
        if (position == null) {
            // Keep the magical attachment alive while the carrier is in a tight
            // space. A later tick can find room again, for example just after a
            // portal exit or when the player walks clear of a wall.
            target.setNoGravity(true);
            target.motionX = target.motionY = target.motionZ = 0.0D;
            if (target instanceof EntityLiving) ((EntityLiving) target).setNoAI(true);
            return;
        }
        target.setNoGravity(true);
        target.setPositionAndRotation(position.x, position.y, position.z,
                player.rotationYaw, 0.0F);
        target.rotationYawHead = player.rotationYaw;
        target.renderYawOffset = player.rotationYaw;
        target.motionX = target.motionY = target.motionZ = 0.0D;
        target.fallDistance = 0.0F;
        if (target instanceof EntityLiving) ((EntityLiving) target).setNoAI(true);
    }

    private static Vec3d findCarryPosition(EntityPlayer player, EntityLivingBase target) {
        Vec3d look = player.getLookVec().normalize();
        double yaw = Math.toRadians(player.rotationYaw);
        Vec3d forward = new Vec3d(-Math.sin(yaw), 0.0D, Math.cos(yaw));
        Vec3d eye = player.getPositionEyes(1.0F);
        double mobHalfHeight = Math.max(0.25D, target.height * 0.5D);
        double baseCenterY = eye.y - 0.45D + Math.max(-0.3D, Math.min(0.3D, look.y * 0.35D));
        baseCenterY = Math.max(baseCenterY, player.posY + mobHalfHeight + 0.12D);
        double[] distances = {1.0D, 1.3D, 1.6D, 2.0D, 2.4D, 2.8D};
        double[] angles = {0.0D, 30.0D, -30.0D, 60.0D, -60.0D, 90.0D, -90.0D,
                120.0D, -120.0D, 150.0D, -150.0D, 180.0D};
        double[] heights = {0.0D, -0.3D, 0.3D};
        for (double distance : distances) {
            for (double angle : angles) {
                double radians = Math.toRadians(angle);
                double dirX = forward.x * Math.cos(radians) - forward.z * Math.sin(radians);
                double dirZ = forward.x * Math.sin(radians) + forward.z * Math.cos(radians);
                for (double heightOffset : heights) {
                    double y = baseCenterY + heightOffset - mobHalfHeight;
                    Vec3d horizontal = player.getPositionVector().add(
                            new Vec3d(dirX * distance, 0.0D, dirZ * distance));
                    AxisAlignedBB box = target.getEntityBoundingBox().offset(
                            horizontal.x - target.posX, y - target.posY, horizontal.z - target.posZ);
                    if (player.world.getCollisionBoxes(target, box).isEmpty()) {
                        return new Vec3d(horizontal.x, y, horizontal.z);
                    }
                }
            }
        }
        return null;
    }

    private static Entity findLoadedEntity(Entity anchor, UUID id) {
        Entity entity = findLoadedInWorld(anchor.world, id);
        if (entity != null) return entity;
        if (anchor.world.getMinecraftServer() == null) return null;
        for (net.minecraft.world.WorldServer world : anchor.world.getMinecraftServer().worlds) {
            entity = findLoadedInWorld(world, id);
            if (entity != null) return entity;
        }
        return null;
    }

    private static boolean isPortalTransferPending(EntityPlayer player) {
        Long started = CROSS_DIMENSION_STARTED.get(player.getUniqueID());
        if (started == null) return false;
        if (System.currentTimeMillis() - started <= 15000L) return true;
        release(player);
        return false;
    }

    private static Entity findLoadedInWorld(net.minecraft.world.World world, UUID id) {
        if (world == null || id == null) return null;
        EntityPlayer player = world.getPlayerEntityByUUID(id);
        if (player != null) return player;
        for (Entity loaded : world.loadedEntityList) if (id.equals(loaded.getUniqueID())) return loaded;
        return null;
    }

    private static void stopHorizontalMovement(EntityLivingBase target) {
        target.motionX = 0.0D;
        target.motionZ = 0.0D;
        if (target instanceof EntityLiving) {
            ((EntityLiving) target).getNavigator().clearPath();
            ((EntityLiving) target).setAttackTarget(null);
        }
    }

    private static int clampSeconds(int seconds) { return Math.max(1, Math.min(3600, seconds)); }

    private static void sync(EntityLivingBase target, boolean active, boolean carried, int color) {
        if (target.world.isRemote) return;
        long remaining = active ? Math.max(0L, target.getEntityData().getLong(EXPIRES)
                - target.world.getTotalWorldTime()) : 0L;
        PacketSleepState packet = new PacketSleepState(target.dimension, target.getEntityId(), active, carried,
                color, (int) Math.min(Integer.MAX_VALUE, remaining));
        PacketMagic.net.sendToAllAround(packet, new NetworkRegistry.TargetPoint(target.dimension,
                target.posX, target.posY, target.posZ, 96.0D));
    }

    private static void recoverLoadedCarrier(EntityLivingBase target) {
        NBTTagCompound data = target.getEntityData();
        UUID carrier = data.hasUniqueId(CARRIER) ? data.getUniqueId(CARRIER) : null;
        if (carrier == null || CARRIED_BY.containsKey(target.getUniqueID())) return;
        restoreCarryGravity(target, data);
        data.removeTag(CARRIED);
        data.removeTag(CARRIER);
        if (isSleeping(target)) {
            if (target instanceof EntityLiving) ((EntityLiving) target).setNoAI(true);
            sync(target, true, false, data.getInteger(COLOR));
        } else {
            wake(target);
        }
    }

    @SubscribeEvent public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getWorld().isRemote || event.getHand() != EnumHand.MAIN_HAND) return;
        EntityPlayer player = event.getEntityPlayer();
        if (!player.getHeldItemMainhand().isEmpty()) return;
        Entity target = event.getTarget();
        if (isCarrying(player)) {
            if (release(player)) event.setCanceled(true);
        } else if (target instanceof EntityLivingBase && pickup(player, (EntityLivingBase) target)) {
            event.setCanceled(true);
        } else if (target instanceof EntityLivingBase && isSleeping((EntityLivingBase) target)) {
            player.sendStatusMessage(new net.minecraft.util.text.TextComponentString(
                    "There is no clear space to lift that sleeping creature."), true);
        }
    }

    @SubscribeEvent public void onBlockInteract(PlayerInteractEvent.RightClickBlock event) {
        if (event.getWorld().isRemote || event.getHand() != EnumHand.MAIN_HAND
                || !event.getEntityPlayer().getHeldItemMainhand().isEmpty()) return;
        if (release(event.getEntityPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase target = event.getEntityLiving();
        if (target.world.isRemote || !target.getEntityData().getBoolean(ACTIVE)) return;
        NBTTagCompound data = target.getEntityData();
        if (target.world.getTotalWorldTime() >= data.getLong(EXPIRES)
                || ChantingCodex.isPowerDisabled("sleep")
                || (Tales.chanting.antiChantingEnabled
                && AntiMagicFieldRegistry.blocksChanting(target.world, target.getPosition()))) {
            wake(target);
            return;
        }
        EntityLivingBase caster = null;
        if (data.hasUniqueId(CASTER)) {
            Entity found = findLoadedEntity(target, data.getUniqueId(CASTER));
            if (found instanceof EntityLivingBase) caster = (EntityLivingBase) found;
        }
        if (ChantingSuppression.blocksCast(target.world, caster, target, target.getPosition(),
                Collections.singletonList("sleep"))) {
            wake(target);
            return;
        }
        if (target instanceof EntityLiving) {
            EntityLiving mob = (EntityLiving) target;
            mob.setNoAI(true);
            mob.getNavigator().clearPath();
            mob.setAttackTarget(null);
        }
        if (!data.getBoolean(CARRIED)) stopHorizontalMovement(target);
    }

    @SubscribeEvent public void onLivingHurt(LivingHurtEvent event) {
        if (!event.getEntityLiving().world.isRemote && event.getAmount() > 0.0F
                && isSleeping(event.getEntityLiving())) wake(event.getEntityLiving());
    }

    @SubscribeEvent public void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayer) release((EntityPlayer) event.getEntityLiving());
        if (!event.getEntityLiving().world.isRemote) wake(event.getEntityLiving());
    }

    @SubscribeEvent public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.side.isServer() && !event.player.isDead) {
            updateCarried(event.player);
        }
    }

    @SubscribeEvent public void onJoinWorld(EntityJoinWorldEvent event) {
        if (!event.getWorld().isRemote && event.getEntity() instanceof EntityLivingBase) {
            EntityLivingBase target = (EntityLivingBase) event.getEntity();
            NBTTagCompound data = target.getEntityData();
            if (data.hasKey(REMAINING_AT_DIMENSION_CHANGE)) {
                long remaining = Math.max(0L, data.getLong(REMAINING_AT_DIMENSION_CHANGE));
                data.setLong(EXPIRES, target.world.getTotalWorldTime() + remaining);
                data.removeTag(REMAINING_AT_DIMENSION_CHANGE);
            }
            recoverLoadedCarrier((EntityLivingBase) event.getEntity());
            if (isSleeping(event.getEntity())) {
                if (target instanceof EntityLiving) ((EntityLiving) target).setNoAI(true);
            }
        }
    }

    @SubscribeEvent public void onSleepingMobTravel(EntityTravelToDimensionEvent event) {
        if (event.getEntity().world.isRemote || !(event.getEntity() instanceof EntityLivingBase)) return;
        EntityLivingBase target = (EntityLivingBase) event.getEntity();
        NBTTagCompound data = target.getEntityData();
        if (isSleeping(target) && data.getBoolean(CARRIED)) {
            data.setLong(REMAINING_AT_DIMENSION_CHANGE,
                    Math.max(0L, data.getLong(EXPIRES) - target.world.getTotalWorldTime()));
        }
    }

    @SubscribeEvent public void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof EntityLivingBase) || !(event.getEntityPlayer() instanceof EntityPlayerMP)) return;
        EntityLivingBase target = (EntityLivingBase) event.getTarget();
        if (isSleeping(target)) {
            NBTTagCompound data = target.getEntityData();
            int remaining = (int) Math.min(Integer.MAX_VALUE,
                    Math.max(0L, data.getLong(EXPIRES) - target.world.getTotalWorldTime()));
            PacketMagic.net.sendTo(new PacketSleepState(target.dimension, target.getEntityId(), true,
                    data.getBoolean(CARRIED), data.getInteger(COLOR), remaining), (EntityPlayerMP) event.getEntityPlayer());
        }
    }

    @SubscribeEvent public void onLogout(PlayerLoggedOutEvent event) { release(event.player); }
    @SubscribeEvent public void onDimensionChange(PlayerChangedDimensionEvent event) {
        beginPortalTransfer(event.player);
        followPlayerThroughPortal(event.player);
    }

    /** Called both by Forge's dimension-change event and directly by a portal after player arrival. */
    public static boolean followPlayerThroughPortal(EntityPlayer player) {
        if (player == null || player.world == null || player.world.isRemote) return false;
        UUID mobId = CARRIERS.get(player.getUniqueID());
        if (mobId == null) return false;
        Entity entity = findLoadedEntity(player, mobId);
        if (entity == null && isPortalTransferPending(player)) return false;
        if (!(entity instanceof EntityLivingBase) || entity.isDead || !isSleeping(entity)) {
            release(player);
            return false;
        }
        EntityLivingBase target = (EntityLivingBase) entity;
        if (target.world != player.world) {
            // Preserve the remaining sleep time even if a mod suppresses the
            // usual EntityTravelToDimensionEvent callback for this mob.
            NBTTagCompound targetData = target.getEntityData();
            targetData.setLong(REMAINING_AT_DIMENSION_CHANGE,
                    Math.max(0L, targetData.getLong(EXPIRES) - target.world.getTotalWorldTime()));
            Entity moved = target.changeDimension(player.dimension);
            if (moved instanceof EntityLivingBase && !moved.isDead) target = (EntityLivingBase) moved;
            else {
                Entity reloaded = findLoadedEntity(player, mobId);
                if (reloaded instanceof EntityLivingBase && !reloaded.isDead) target = (EntityLivingBase) reloaded;
                else {
                    CROSS_DIMENSION_STARTED.putIfAbsent(player.getUniqueID(), System.currentTimeMillis());
                    return false;
                }
            }
        }
        if (target.world != player.world) {
            CROSS_DIMENSION_STARTED.putIfAbsent(player.getUniqueID(), System.currentTimeMillis());
            return false;
        }
        if (!mobId.equals(target.getUniqueID())) {
            CARRIED_BY.remove(mobId);
            CARRIERS.put(player.getUniqueID(), target.getUniqueID());
            CARRIED_BY.put(target.getUniqueID(), player.getUniqueID());
        }
        NBTTagCompound data = target.getEntityData();
        data.setBoolean(CARRIED, true);
        data.setUniqueId(CARRIER, player.getUniqueID());
        target.setNoGravity(true);
        if (target instanceof EntityLiving) ((EntityLiving) target).setNoAI(true);
        target.motionX = target.motionY = target.motionZ = 0.0D;
        CROSS_DIMENSION_STARTED.remove(player.getUniqueID());
        Vec3d position = findCarryPosition(player, target);
        if (position != null) {
            target.setLocationAndAngles(position.x, position.y, position.z, player.rotationYaw, 0.0F);
            target.rotationYawHead = player.rotationYaw;
            target.renderYawOffset = player.rotationYaw;
        }
        sync(target, true, true, data.getInteger(COLOR));
        return true;
    }
}
