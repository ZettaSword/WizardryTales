package astramusfate.wizardry_tales.entity.construct;

import astramusfate.wizardry_tales.api.wizardry.TalesTeleporter;
import astramusfate.wizardry_tales.chanting.ChantPortalManager;
import astramusfate.wizardry_tales.chanting.PendingMagicOperations;
import astramusfate.wizardry_tales.chanting.PortalEndpointTickets;
import astramusfate.wizardry_tales.chanting.PortalTransform;
import astramusfate.wizardry_tales.data.packets.PacketPortalViewChunks;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.server.MinecraftServer;

/** A temporary, paired Chanting portal. Its aperture is non-solid; entities cross its plane. */
public class EntityChantPortal extends Entity {
    private static final DataParameter<Integer> DESTINATION_DIMENSION =
            EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.VARINT);
    private static final DataParameter<BlockPos> DESTINATION_POSITION =
            EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.BLOCK_POS);
    private static final DataParameter<Float> DESTINATION_YAW =
            EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Integer> LIFETIME_TICKS =
            EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.VARINT);
    private static final DataParameter<Float> PORTAL_SCALE =
            EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<String> LINK_ID =
            EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.STRING);
    private static final DataParameter<Boolean> CLOSING =
            EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.BOOLEAN);
    // BlockPos is the chunk subscription anchor. Preserve the fractional part of
    // the original cast separately so the return portal maps back to its plane.
    private static final DataParameter<Float> EXIT_OFFSET_X =
            EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> EXIT_OFFSET_Y =
            EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> EXIT_OFFSET_Z =
            EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> PLANE_YAW =
            EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> NORMAL_X = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> NORMAL_Y = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> NORMAL_Z = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> UP_X = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> UP_Y = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> UP_Z = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> DEST_NORMAL_X = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> DEST_NORMAL_Y = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> DEST_NORMAL_Z = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> DEST_UP_X = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> DEST_UP_Y = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> DEST_UP_Z = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.FLOAT);
    private static final DataParameter<Boolean> PENDING = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.BOOLEAN);
    private static final DataParameter<String> PENDING_OPERATION_ID = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.STRING);
    private static final DataParameter<String> PENDING_OWNER = EntityDataManager.createKey(EntityChantPortal.class, DataSerializers.STRING);
    private final Map<Integer, EyeSample> previousEyes = new HashMap<>();
    private static final int CLOSING_TICKS = 10;

    private int destinationDimension;
    private double destinationX;
    private double destinationY;
    private double destinationZ;
    private float destinationYaw;
    private long expiresAt;
    private long closingStartedAt = -1L;
    private long pendingExpiresAtMillis;
    private int clientClosingStartedAt = -1;

    public EntityChantPortal(World world) {
        super(world);
        setSize(2.4F, 3.2F);
        noClip = true;
        ignoreFrustumCheck = true;
    }

    public EntityChantPortal(World world, int destinationDimension, double x, double y, double z,
                             float yaw, long expiresAt) {
        this(world);
        configure(destinationDimension, new BlockPos(x, y, z), yaw, expiresAt, 1200, 1.0F, "");
    }

    public void configure(int dimension, BlockPos destination, float yaw, long expiry,
                          int lifetimeTicks, float scale, String linkId) {
        destinationDimension = dimension;
        destinationX = destination.getX() + 0.5D;
        destinationY = destination.getY();
        destinationZ = destination.getZ() + 0.5D;
        destinationYaw = yaw;
        expiresAt = expiry;
        dataManager.set(DESTINATION_DIMENSION, dimension);
        dataManager.set(DESTINATION_POSITION, destination.toImmutable());
        dataManager.set(DESTINATION_YAW, yaw);
        dataManager.set(LIFETIME_TICKS, Math.max(20, lifetimeTicks));
        setPortalScale(scale);
        dataManager.set(LINK_ID, linkId == null ? "" : linkId);
        setDestinationBasis(PortalTransform.normalForYaw(yaw), new PortalTransform.Vector(0.0D, 1.0D, 0.0D));
    }
 
    public void setLinkedExit(double x, double y, double z) {
        BlockPos anchor = new BlockPos(x, y, z);
        dataManager.set(DESTINATION_POSITION, anchor);
        destinationX = x;
        destinationY = y;
        destinationZ = z;
        dataManager.set(EXIT_OFFSET_X, (float) (x - anchor.getX() - 0.5D));
        dataManager.set(EXIT_OFFSET_Y, (float) (y - anchor.getY()));
        dataManager.set(EXIT_OFFSET_Z, (float) (z - anchor.getZ() - 0.5D));
    }

    public PortalTransform travelTransform() {
        BlockPos anchor = getDestinationPosition();
        PortalTransform.Vector normal = getPortalNormal();
        PortalTransform.Vector up = getPortalUp();
        return new PortalTransform(posX, getPortalCenterY(), posZ, normal, up,
                anchor.getX() + 0.5D + dataManager.get(EXIT_OFFSET_X),
                anchor.getY() + (double) dataManager.get(EXIT_OFFSET_Y) + height * 0.5D,
                anchor.getZ() + 0.5D + dataManager.get(EXIT_OFFSET_Z),
                getDestinationNormal(), getDestinationUp());
    }

    public double getPortalCenterY() { return posY + height * 0.5D; }
    public PortalTransform.Vector getPortalNormal() {
        return new PortalTransform.Vector(dataManager.get(NORMAL_X), dataManager.get(NORMAL_Y), dataManager.get(NORMAL_Z)).normalize();
    }
    public PortalTransform.Vector getPortalUp() {
        return PortalTransform.projectUp(new PortalTransform.Vector(dataManager.get(UP_X), dataManager.get(UP_Y), dataManager.get(UP_Z)), getPortalNormal());
    }
    public PortalTransform.Vector getPortalRight() { return getPortalUp().cross(getPortalNormal()).normalize(); }
    public PortalTransform.Vector getDestinationNormal() {
        return new PortalTransform.Vector(dataManager.get(DEST_NORMAL_X), dataManager.get(DEST_NORMAL_Y), dataManager.get(DEST_NORMAL_Z)).normalize();
    }
    public PortalTransform.Vector getDestinationUp() {
        return PortalTransform.projectUp(new PortalTransform.Vector(dataManager.get(DEST_UP_X), dataManager.get(DEST_UP_Y), dataManager.get(DEST_UP_Z)), getDestinationNormal());
    }
    public PortalTransform.Vector getDestinationRight() { return getDestinationUp().cross(getDestinationNormal()).normalize(); }

    public void setPortalBasis(PortalTransform.Vector normal, PortalTransform.Vector up) {
        PortalTransform.Vector n = normal.normalize();
        PortalTransform.Vector v = PortalTransform.projectUp(up, n);
        dataManager.set(NORMAL_X, (float) n.x); dataManager.set(NORMAL_Y, (float) n.y); dataManager.set(NORMAL_Z, (float) n.z);
        dataManager.set(UP_X, (float) v.x); dataManager.set(UP_Y, (float) v.y); dataManager.set(UP_Z, (float) v.z);
        float yaw = (float) Math.toDegrees(Math.atan2(-n.x, n.z));
        dataManager.set(PLANE_YAW, yaw);
        rotationYaw = prevRotationYaw = yaw;
    }

    public void setDestinationBasis(PortalTransform.Vector normal, PortalTransform.Vector up) {
        PortalTransform.Vector n = normal.normalize();
        PortalTransform.Vector v = PortalTransform.projectUp(up, n);
        dataManager.set(DEST_NORMAL_X, (float) n.x); dataManager.set(DEST_NORMAL_Y, (float) n.y); dataManager.set(DEST_NORMAL_Z, (float) n.z);
        dataManager.set(DEST_UP_X, (float) v.x); dataManager.set(DEST_UP_Y, (float) v.y); dataManager.set(DEST_UP_Z, (float) v.z);
    }

    public boolean isLinked() {
        return !isPending() && getLinkId() != null && !getLinkId().isEmpty();
    }

    @Override protected void entityInit() {
        dataManager.register(DESTINATION_DIMENSION, 0);
        dataManager.register(DESTINATION_POSITION, BlockPos.ORIGIN);
        dataManager.register(DESTINATION_YAW, 0.0F);
        dataManager.register(LIFETIME_TICKS, 1200);
        dataManager.register(PORTAL_SCALE, 1.0F);
        dataManager.register(LINK_ID, "");
        dataManager.register(CLOSING, false);
        dataManager.register(EXIT_OFFSET_X, 0.0F);
        dataManager.register(EXIT_OFFSET_Y, 0.0F);
        dataManager.register(EXIT_OFFSET_Z, 0.0F);
        dataManager.register(PLANE_YAW, Float.NaN);
        dataManager.register(NORMAL_X, 0.0F); dataManager.register(NORMAL_Y, 0.0F); dataManager.register(NORMAL_Z, 1.0F);
        dataManager.register(UP_X, 0.0F); dataManager.register(UP_Y, 1.0F); dataManager.register(UP_Z, 0.0F);
        dataManager.register(DEST_NORMAL_X, 0.0F); dataManager.register(DEST_NORMAL_Y, 0.0F); dataManager.register(DEST_NORMAL_Z, -1.0F);
        dataManager.register(DEST_UP_X, 0.0F); dataManager.register(DEST_UP_Y, 1.0F); dataManager.register(DEST_UP_Z, 0.0F);
        dataManager.register(PENDING, false);
        dataManager.register(PENDING_OPERATION_ID, "");
        dataManager.register(PENDING_OWNER, "");
    }

    public void setPortalScale(float scale) {
        float bounded = Math.max(0.25F, Math.min(4.0F, scale));
        dataManager.set(PORTAL_SCALE, bounded);
        setSize(2.4F * bounded, 3.2F * bounded);
    }

    public float getPortalScale() { return dataManager.get(PORTAL_SCALE); }
    public int getLifetimeTicks() { return dataManager.get(LIFETIME_TICKS); }
    public String getLinkId() { return dataManager.get(LINK_ID); }
    public int getDestinationDimension() { return dataManager.get(DESTINATION_DIMENSION); }
    public BlockPos getDestinationPosition() { return dataManager.get(DESTINATION_POSITION); }
    public float getDestinationYaw() { return dataManager.get(DESTINATION_YAW); }
    public boolean isClosing() { return dataManager.get(CLOSING); }
    public boolean isPending() { return dataManager.get(PENDING); }
    public String getPendingOperationId() { return dataManager.get(PENDING_OPERATION_ID); }

    public void setPendingOperation(UUID operationId, UUID owner, long expiresAtMillis) {
        if (world.isRemote || operationId == null || owner == null) return;
        dataManager.set(PENDING_OPERATION_ID, operationId.toString());
        dataManager.set(PENDING_OWNER, owner.toString());
        dataManager.set(PENDING, true);
        pendingExpiresAtMillis = expiresAtMillis;
    }

    public void clearPendingOperation() {
        if (world.isRemote) return;
        dataManager.set(PENDING, false);
        dataManager.set(PENDING_OWNER, "");
        pendingExpiresAtMillis = 0L;
    }

    public void closePendingFromOperation() {
        if (world.isRemote || isClosing()) return;
        clearPendingOperation();
        beginClosing(false);
    }

    public float getOpenProgress(float partialTicks) {
        return Math.max(0.0F, Math.min(1.0F, (ticksExisted + partialTicks) / 15.0F));
    }

    public float getCloseProgress(float partialTicks) {
        if (!isClosing()) return 0.0F;
        if (world.isRemote) {
            if (clientClosingStartedAt < 0) clientClosingStartedAt = ticksExisted;
            return Math.max(0.0F, Math.min(1.0F,
                    (ticksExisted + partialTicks - clientClosingStartedAt) / (float) CLOSING_TICKS));
        }
        if (closingStartedAt < 0L) closingStartedAt = world.getTotalWorldTime();
        return Math.max(0.0F, Math.min(1.0F,
                (world.getTotalWorldTime() + partialTicks - closingStartedAt) / (float) CLOSING_TICKS));
    }

    public void closePortal() {
        if (world.isRemote || isClosing()) return;
        if (isPending()) {
            try {
                UUID operation = UUID.fromString(getPendingOperationId());
                if (PendingMagicOperations.cancel(world, operation, true)) return;
            } catch (IllegalArgumentException ignored) { }
            closePendingFromOperation();
            return;
        }
        beginClosing(false);
        ChantPortalManager.closeLinkedPortals(this);
    }

    /** Called by the paired portal after the source has begun closing. */
    public void closeFromPair() {
        if (!world.isRemote && !isClosing()) beginClosing(false);
    }

    private void beginClosing(boolean ignored) {
        dataManager.set(CLOSING, true);
        closingStartedAt = world.getTotalWorldTime();
    }

    @Override public void onAddedToWorld() {
        super.onAddedToWorld();
        if (!world.isRemote) {
            // Vanilla's entity spawn rotation is quantized to a byte.
            dataManager.set(PLANE_YAW, rotationYaw);
            PortalEndpointTickets.attach(this);
        }
    }

    @Override public void onRemovedFromWorld() {
        if (!world.isRemote) PortalEndpointTickets.detach(this);
        super.onRemovedFromWorld();
    }

    @Override public void onUpdate() {
        super.onUpdate();
        if (world.isRemote) {
            float scale = getPortalScale();
            if (Math.abs(width - 2.4F * scale) > 0.001F
                    || Math.abs(height - 3.2F * scale) > 0.001F) {
                setSize(2.4F * scale, 3.2F * scale);
            }
        } else if (!isClosing() && ChantPortalManager.isLinkClosed(getLinkId())) {
            // A linked entrance may be outside the loaded chunk set when its partner is dispelled.
            // Apply the stored close request as soon as that chunk/entity resumes ticking.
            beginClosing(false);
        }
        if (!world.isRemote && isPending()
                && ((pendingExpiresAtMillis > 0L && System.currentTimeMillis() >= pendingExpiresAtMillis)
                || !PendingMagicOperations.isActive(world, getPendingOperationId()))) {
            if (!isClosing()) closePendingFromOperation();
        }
        if (isClosing()) {
            if (world.isRemote) {
                if (clientClosingStartedAt < 0) clientClosingStartedAt = ticksExisted;
                if (ticksExisted - clientClosingStartedAt >= CLOSING_TICKS) super.setDead();
            } else if (closingStartedAt < 0L || world.getTotalWorldTime() - closingStartedAt >= CLOSING_TICKS) {
                super.setDead();
            }
            return;
        }
        if (world.isRemote) return;
        if (expiresAt > 0L && world.getTotalWorldTime() >= expiresAt) {
            closePortal();
            return;
        }

        // Include fast projectiles that cross the portal plane between ticks.
        // The crossing test below still requires an actual plane crossing and
        // a position inside the aperture, so the wider query is only a sweep.
        previousEyes.values().removeIf(sample -> sample.tick < ticksExisted - 1);
        AxisAlignedBB check = portalBounds().grow(4.0D, 4.0D, 4.0D);
        for (Entity entity : world.getEntitiesInAABBexcluding(this, check, candidate ->
                candidate != null && candidate.isEntityAlive() && !(candidate instanceof EntityChantPortal))) {
            if (!isLinked() || isCoolingDown(entity)) continue;
            // A sleeping mob being carried belongs to its player. Let the player
            // cross first; SleepManager then transfers and reattaches the mob on
            // the destination side so its client spawn follows the player Respawn.
            if (astramusfate.wizardry_tales.chanting.SleepManager.isCarriedEntity(entity)) continue;
            if (entity instanceof EntityPlayerMP) {
                int side = playerCrossing((EntityPlayerMP) entity);
                if (side != 0) transfer(entity, side);
            } else if (crossedAperture(entity)) {
                PortalTransform transform = travelTransform();
                int side = transform.crossing(entity.prevPosX, entity.prevPosY + entity.height * 0.5D, entity.prevPosZ,
                        entity.posX, entity.posY + entity.height * 0.5D, entity.posZ,
                        Math.max(0.1D, width - entity.width), Math.max(0.1D, height - entity.height),
                        getOpenProgress(1.0F));
                if (side != 0) transfer(entity, side);
            }
        }
    }

    private static final class EyeSample {
        final Vec3d point;
        final int tick;
        final int teleport;
        EyeSample(Vec3d point, int tick, int teleport) {
            this.point = point;
            this.tick = tick;
            this.teleport = teleport;
        }
    }

    // Commands, mods and server corrections can move a player across a
    // portal in one tick. Only join consecutive ordinary movement samples.
    private static final class PositionSequence {
        private static final java.lang.reflect.Field FIELD = find();
        private static java.lang.reflect.Field find() {
            try {
                return net.minecraftforge.fml.relauncher.ReflectionHelper.findField(
                        net.minecraft.network.NetHandlerPlayServer.class, "teleportId", "field_184363_z");
            } catch (RuntimeException unavailable) {
                return null;
            }
        }

        static int get(EntityPlayerMP player) {
            try {
                return FIELD == null || player.connection == null ? -1 : FIELD.getInt(player.connection);
            } catch (IllegalAccessException unavailable) {
                return -1;
            }
        }
    }

    /** Eligibility for a render-only hint. Travel always rechecks the server state and Forge veto. */
    public boolean isEligibleForPreview(EntityPlayerMP player) {
        return !world.isRemote && player.world == world && !isDead && !isClosing()
                && isLinked()
                && player.isEntityAlive() && !player.isRiding() && !player.isBeingRidden()
                && !player.isPlayerSleeping() && !isCoolingDown(player)
                && (expiresAt <= 0 || world.getTotalWorldTime() < expiresAt)
                && !ChantPortalManager.isLinkClosed(getLinkId());
    }

    private int playerCrossing(EntityPlayerMP player) {
        // prevPos may already be overwritten by the server's movement handler.
        // Track the last observed position for this endpoint and player only.
        if (player.isRiding() || player.isBeingRidden() || player.isPlayerSleeping()) return 0;
        double eye = player.getEyeHeight();
        Vec3d now = new Vec3d(player.posX, player.posY + eye, player.posZ);
        int sequence = PositionSequence.get(player);
        EyeSample last = previousEyes.put(player.getEntityId(), new EyeSample(now, ticksExisted, sequence));
        if (last == null || last.teleport != sequence || last.tick != ticksExisted - 1) return 0;
        Vec3d prev = last.point;
        if (prev.squareDistanceTo(now) > (sequence < 0 ? 4.0D : 64.0D)) return 0;
        return travelTransform().playerCrossing(prev.x, prev.y, prev.z, now.x, now.y, now.z,
                eye - player.height * 0.5D, width, height, getOpenProgress(1.0F));
    }

    private boolean crossedAperture(Entity entity) {
        PortalTransform transform = travelTransform();
        return transform.crossing(entity.prevPosX, entity.prevPosY + entity.height * 0.5D, entity.prevPosZ,
                entity.posX, entity.posY + entity.height * 0.5D, entity.posZ,
                Math.max(0.1D, width - entity.width), Math.max(0.1D, height - entity.height),
                getOpenProgress(1.0F)) != 0;
    }

    private boolean isCoolingDown(Entity entity) {
        if (entity instanceof net.minecraft.entity.EntityLivingBase
                && ((net.minecraft.entity.EntityLivingBase) entity).timeUntilPortal > 0) return true;
        NBTTagCompound data = entity.getEntityData();
        return data.getLong("wizardry_tales_portal_cooldown") > world.getTotalWorldTime();
    }

    private void transfer(Entity entity, int entrySide) {
        destinationDimension = getDestinationDimension();
        PortalTransform transform = travelTransform();
        destinationX = transform.exitX;
        destinationY = transform.exitY;
        destinationZ = transform.exitZ;
        destinationYaw = getDestinationYaw();
        if (!isLinked()) return;
        PortalTransform.Vector mappedMotion = transform.mapVector(entity.motionX, entity.motionY, entity.motionZ);
        PortalTransform.Vector mappedCenter = transform.mapEntityCenter(entity.posX, entity.posY, entity.posZ,
                entity.height, entrySide).add(transform.exitNormal.scale(entrySide * (entity.width * 0.5D + 0.25D)));
        double mappedX = mappedCenter.x;
        double mappedY = mappedCenter.y - entity.height * 0.5D;
        double mappedZ = mappedCenter.z;
        float[] mappedLook = transform.mapLook(entity.rotationYaw, entity.rotationPitch);
        if (entity instanceof EntityPlayerMP && destinationDimension != entity.dimension) {
            EntityPlayerMP player = (EntityPlayerMP) entity;
            MinecraftServer server = player.getServer();
            WorldServer target = server == null ? null : server.getWorld(destinationDimension);
            if (target == null) {
                PacketPortalViewChunks.rejectCrossing(player, this);
                return;
            }
            if (!ChantPortalManager.canArrive(target, player, mappedX, mappedY, mappedZ, destinationY)) {
                PacketPortalViewChunks.rejectCrossing(player, this);
                return;
            }
            astramusfate.wizardry_tales.chanting.SleepManager.beginPortalTransfer(player);
            TalesTeleporter.teleportPlayerThroughChantPortal(player, destinationDimension,
                    mappedX, mappedY, mappedZ, mappedLook[0], mappedLook[1], getEntityId());
            if (player.dimension != destinationDimension) {
                PacketPortalViewChunks.rejectCrossing(player, this);
                return;
            }
            // The dimension event may run while the seamless client still has
            // the source world installed. Retry after the player transfer has
            // fully completed so the carried mob's spawn reaches the new world.
            astramusfate.wizardry_tales.chanting.SleepManager.followPlayerThroughPortal(player);
            previousEyes.remove(player.getEntityId());
            player.motionX = mappedMotion.x;
            player.motionY = mappedMotion.y;
            player.motionZ = mappedMotion.z;
            // Do not force a velocity packet from the server's often-zero walking
            // velocity. The matching client position confirmation carries motion.
            player.timeUntilPortal = 10;
            player.getEntityData().setLong("wizardry_tales_portal_cooldown",
                    player.world.getTotalWorldTime() + 10L);
            return;
        }

        double exitX = mappedX;
        double exitY = mappedY;
        double exitZ = mappedZ;

        if (destinationDimension == entity.dimension) {
            if (entity instanceof EntityPlayerMP) {
                astramusfate.wizardry_tales.chanting.SleepManager.beginPortalTransfer((EntityPlayerMP) entity);
            }
            entity.setLocationAndAngles(exitX, exitY, exitZ, mappedLook[0], mappedLook[1]);
            // Same-dimension teleports must correct the player's own client
            // immediately. Updating only the server entity lets normal player
            // movement packets pull them back to the entrance on the next tick.
            if (entity instanceof EntityPlayerMP) {
                EntityPlayerMP player = (EntityPlayerMP) entity;
                player.connection.setPlayerLocation(exitX, exitY, exitZ, mappedLook[0], mappedLook[1]);
                // Same-dimension crossings do not fire PlayerChangedDimensionEvent.
                // Move a sleeping mob carried by this player after the player reaches
                // the exit, just as the cross-dimension path does after Respawn.
                astramusfate.wizardry_tales.chanting.SleepManager.followPlayerThroughPortal(player);
            }
        } else {
            MinecraftServer server = entity.getServer();
            if (server == null) return;
            WorldServer destination = server.getWorld(destinationDimension);
            if (destination == null) return;
            // Use Minecraft/Forge's normal transfer path for mobs as well as
            // other non-player entities. Manually changing entity.world and
            // spawning it skips the dimension event, chunk registration and
            // entity-tracker updates, which can leave the mob untracked after
            // it is removed from the source dimension.
            Entity moved = entity.changeDimension(destinationDimension);
            if (moved == null) return;
            moved.setLocationAndAngles(exitX, exitY, exitZ, mappedLook[0], mappedLook[1]);
            entity = moved;
        }

        entity.motionX = mappedMotion.x;
        entity.motionY = mappedMotion.y;
        entity.motionZ = mappedMotion.z;
        entity.velocityChanged = true;
        entity.fallDistance = 0.0F;
        entity.getEntityData().setLong("wizardry_tales_portal_cooldown",
                entity.world.getTotalWorldTime() + 10L);
        if (entity instanceof net.minecraft.entity.EntityLivingBase) {
            ((net.minecraft.entity.EntityLivingBase) entity).timeUntilPortal = 10;
        }
    }

    /** Axis-aligned broadphase around the oriented aperture, including its thickness. */
    private AxisAlignedBB portalBounds() {
        PortalTransform.Vector right = getPortalRight().scale(width * 0.5D);
        PortalTransform.Vector up = getPortalUp().scale(height * 0.5D);
        PortalTransform.Vector normal = getPortalNormal().scale(0.12D);
        double xRadius = Math.abs(right.x) + Math.abs(up.x) + Math.abs(normal.x);
        double yRadius = Math.abs(right.y) + Math.abs(up.y) + Math.abs(normal.y);
        double zRadius = Math.abs(right.z) + Math.abs(up.z) + Math.abs(normal.z);
        double centerY = getPortalCenterY();
        return new AxisAlignedBB(posX - xRadius, centerY - yRadius, posZ - zRadius,
                posX + xRadius, centerY + yRadius, posZ + zRadius);
    }

    @Override public AxisAlignedBB getCollisionBoundingBox() { return null; }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override protected void readEntityFromNBT(NBTTagCompound tag) {
        destinationDimension = tag.getInteger("DestinationDimension");
        destinationX = tag.getDouble("DestinationX");
        destinationY = tag.getDouble("DestinationY");
        destinationZ = tag.getDouble("DestinationZ");
        destinationYaw = tag.getFloat("DestinationYaw");
        expiresAt = tag.getLong("ExpiresAt");
        int lifetime = tag.hasKey("LifetimeTicks") ? tag.getInteger("LifetimeTicks") : 1200;
        float scale = tag.hasKey("PortalScale") ? tag.getFloat("PortalScale") : 1.0F;
        String linkId = tag.getString("LinkId");
        dataManager.set(DESTINATION_DIMENSION, destinationDimension);
        setLinkedExit(destinationX, destinationY, destinationZ);
        dataManager.set(DESTINATION_YAW, destinationYaw);
        dataManager.set(LIFETIME_TICKS, Math.max(20, lifetime));
        dataManager.set(LINK_ID, linkId);
        setPortalScale(scale);
        dataManager.set(CLOSING, tag.getBoolean("Closing"));
        dataManager.set(PENDING, tag.getBoolean("PendingOperation"));
        dataManager.set(PENDING_OPERATION_ID, tag.getString("PendingOperationId"));
        dataManager.set(PENDING_OWNER, tag.getString("PendingOwner"));
        pendingExpiresAtMillis = tag.getLong("PendingExpiresAtMillis");
        if (tag.hasKey("PortalNormalX")) setPortalBasis(
                new PortalTransform.Vector(tag.getDouble("PortalNormalX"), tag.getDouble("PortalNormalY"), tag.getDouble("PortalNormalZ")),
                new PortalTransform.Vector(tag.getDouble("PortalUpX"), tag.getDouble("PortalUpY"), tag.getDouble("PortalUpZ")));
        else setPortalBasis(PortalTransform.normalForYaw(rotationYaw), new PortalTransform.Vector(0.0D, 1.0D, 0.0D));
        if (tag.hasKey("DestinationNormalX")) setDestinationBasis(
                new PortalTransform.Vector(tag.getDouble("DestinationNormalX"), tag.getDouble("DestinationNormalY"), tag.getDouble("DestinationNormalZ")),
                new PortalTransform.Vector(tag.getDouble("DestinationUpX"), tag.getDouble("DestinationUpY"), tag.getDouble("DestinationUpZ")));
        else setDestinationBasis(PortalTransform.normalForYaw(destinationYaw), new PortalTransform.Vector(0.0D, 1.0D, 0.0D));
    }
    @Override protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setInteger("DestinationDimension", destinationDimension);
        tag.setDouble("DestinationX", destinationX);
        tag.setDouble("DestinationY", destinationY);
        tag.setDouble("DestinationZ", destinationZ);
        tag.setFloat("DestinationYaw", destinationYaw);
        tag.setLong("ExpiresAt", expiresAt);
        tag.setInteger("LifetimeTicks", getLifetimeTicks());
        tag.setFloat("PortalScale", getPortalScale());
        tag.setString("LinkId", getLinkId());
        tag.setBoolean("Closing", isClosing());
        tag.setBoolean("PendingOperation", isPending());
        tag.setString("PendingOperationId", getPendingOperationId());
        tag.setString("PendingOwner", dataManager.get(PENDING_OWNER));
        tag.setLong("PendingExpiresAtMillis", pendingExpiresAtMillis);
        PortalTransform.Vector normal = getPortalNormal(), up = getPortalUp();
        PortalTransform.Vector destinationNormal = getDestinationNormal(), destinationUp = getDestinationUp();
        tag.setDouble("PortalNormalX", normal.x); tag.setDouble("PortalNormalY", normal.y); tag.setDouble("PortalNormalZ", normal.z);
        tag.setDouble("PortalUpX", up.x); tag.setDouble("PortalUpY", up.y); tag.setDouble("PortalUpZ", up.z);
        tag.setDouble("DestinationNormalX", destinationNormal.x); tag.setDouble("DestinationNormalY", destinationNormal.y);
        tag.setDouble("DestinationNormalZ", destinationNormal.z);
        tag.setDouble("DestinationUpX", destinationUp.x); tag.setDouble("DestinationUpY", destinationUp.y);
        tag.setDouble("DestinationUpZ", destinationUp.z);
    }
}
