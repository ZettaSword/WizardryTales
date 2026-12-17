package astramusfate.wizardry_tales.entity.construct;

import astramusfate.wizardry_tales.api.wizardry.TalesTeleporter;
import astramusfate.wizardry_tales.chanting.ChantPortalManager;
import astramusfate.wizardry_tales.chanting.PortalEndpointTickets;
import astramusfate.wizardry_tales.chanting.PortalTransform;
import astramusfate.wizardry_tales.data.packets.PacketPortalViewChunks;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;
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
    private final Map<Integer, EyeSample> previousEyes = new HashMap<>();
    private static final int CLOSING_TICKS = 10;

    private int destinationDimension;
    private double destinationX;
    private double destinationY;
    private double destinationZ;
    private float destinationYaw;
    private long expiresAt;
    private long closingStartedAt = -1L;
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
        float yaw = dataManager.get(PLANE_YAW);
        return new PortalTransform(posX, posY, posZ, Float.isFinite(yaw) ? yaw : rotationYaw,
                anchor.getX() + 0.5D + dataManager.get(EXIT_OFFSET_X),
                anchor.getY() + (double) dataManager.get(EXIT_OFFSET_Y),
                anchor.getZ() + 0.5D + dataManager.get(EXIT_OFFSET_Z), getDestinationYaw());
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
        AxisAlignedBB check = getEntityBoundingBox().grow(4.0D, 1.0D, 4.0D);
        for (Entity entity : world.getEntitiesInAABBexcluding(this, check, candidate ->
                candidate != null && candidate.isEntityAlive() && !(candidate instanceof EntityChantPortal))) {
            if (isCoolingDown(entity)) continue;
            if (entity instanceof EntityPlayerMP && getDestinationDimension() != entity.dimension) {
                int side = playerCrossing((EntityPlayerMP) entity);
                if (side != 0) transfer(entity, side);
            } else if (crossedAperture(entity)) {
                transfer(entity, getEntrySide(entity));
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
        double yaw = Math.toRadians(rotationYaw);
        double nx = -Math.sin(yaw);
        double nz = Math.cos(yaw);
        double previousSide = (entity.prevPosX - posX) * nx + (entity.prevPosZ - posZ) * nz;
        double currentSide = (entity.posX - posX) * nx + (entity.posZ - posZ) * nz;
        double entryTolerance = Math.max(0.35D, entity.width * 0.5D + 0.15D);
        boolean crossedPlane = previousSide * currentSide <= 0.0D;
        boolean touchingPlane = Math.abs(currentSide) <= entryTolerance;
        if ((!crossedPlane && !touchingPlane)
                || Math.abs(previousSide - currentSide) < 0.035D && !touchingPlane) return false;

        double tangentX = nz;
        double tangentZ = -nx;
        double lateral = (entity.posX - posX) * tangentX + (entity.posZ - posZ) * tangentZ;
        double apertureRadius = Math.max(0.0D, width * 0.5D - entity.width * 0.5D);
        return Math.abs(lateral) <= apertureRadius
                && entity.getEntityBoundingBox().maxY > posY + 0.05D
                && entity.getEntityBoundingBox().minY < posY + height - 0.05D;
    }

    /** Returns the side of this portal the entity approached from. */
    private int getEntrySide(Entity entity) {
        double yaw = Math.toRadians(rotationYaw);
        double nx = -Math.sin(yaw);
        double nz = Math.cos(yaw);
        double previousSide = (entity.prevPosX - posX) * nx + (entity.prevPosZ - posZ) * nz;
        if (Math.abs(previousSide) > 1.0E-4D) return previousSide > 0.0D ? 1 : -1;

        double currentSide = (entity.posX - posX) * nx + (entity.posZ - posZ) * nz;
        return currentSide <= 0.0D ? 1 : -1;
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
        // Linked portals face away from one another. Their 180 degree normal difference
        // describes the aperture orientation, not a turn the traveller should make.
        // Keep the traveller's facing and velocity continuous through the paired opening.
        float yawDelta = transform.turn;
        double deltaYaw = Math.toRadians(yawDelta);
        if (entity instanceof EntityPlayerMP && destinationDimension != entity.dimension) {
            EntityPlayerMP player = (EntityPlayerMP) entity;
            MinecraftServer server = player.getServer();
            WorldServer target = server == null ? null : server.getWorld(destinationDimension);
            if (target == null) {
                PacketPortalViewChunks.rejectCrossing(player, this);
                return;
            }
            double motionX = transform.rotateX(player.motionX, player.motionZ);
            double motionY = player.motionY;
            double motionZ = transform.rotateZ(player.motionX, player.motionZ);
            float yaw = MathHelper.wrapDegrees(player.rotationYaw + yawDelta);
            double exitX = transform.mapX(player.posX, player.posZ);
            double exitY = transform.mapY(player.posY);
            double exitZ = transform.mapZ(player.posX, player.posZ);
            if (!ChantPortalManager.canArrive(target, player, exitX, exitY, exitZ, destinationY)) {
                // A wall, low ceiling or change to the floor can invalidate a
                // lateral/jump offset. Try the original checked centre clearance.
                double distance = entrySide * (player.width * 0.5D + 0.65D);
                exitX = destinationX - Math.sin(Math.toRadians(destinationYaw)) * distance;
                exitY = destinationY;
                exitZ = destinationZ + Math.cos(Math.toRadians(destinationYaw)) * distance;
                if (!ChantPortalManager.canArrive(target, player, exitX, exitY, exitZ, destinationY)) {
                    PacketPortalViewChunks.rejectCrossing(player, this);
                    return;
                }
            }
            TalesTeleporter.teleportPlayerThroughChantPortal(player, destinationDimension,
                    exitX, exitY, exitZ, yaw, getEntityId());
            if (player.dimension != destinationDimension) {
                PacketPortalViewChunks.rejectCrossing(player, this);
                return;
            }
            previousEyes.remove(player.getEntityId());
            player.motionX = motionX;
            player.motionY = motionY;
            player.motionZ = motionZ;
            // Do not force a velocity packet from the server's often-zero walking
            // velocity. The matching client position confirmation carries motion.
            player.timeUntilPortal = 10;
            player.getEntityData().setLong("wizardry_tales_portal_cooldown",
                    player.world.getTotalWorldTime() + 10L);
            return;
        }

        double exitDistance = entrySide * (entity.width * 0.5D + 0.65D);
        double exitX = destinationX - Math.sin(Math.toRadians(destinationYaw)) * exitDistance;
        double exitZ = destinationZ + Math.cos(Math.toRadians(destinationYaw)) * exitDistance;
        double motionX = entity.motionX * Math.cos(deltaYaw) - entity.motionZ * Math.sin(deltaYaw);
        double motionZ = entity.motionX * Math.sin(deltaYaw) + entity.motionZ * Math.cos(deltaYaw);

        if (destinationDimension == entity.dimension) {
            float exitYaw = MathHelper.wrapDegrees(entity.rotationYaw + yawDelta);
            entity.setLocationAndAngles(exitX, destinationY, exitZ, exitYaw, entity.rotationPitch);
            // Same-dimension teleports must correct the player's own client
            // immediately. Updating only the server entity lets normal player
            // movement packets pull them back to the entrance on the next tick.
            if (entity instanceof EntityPlayerMP) {
                EntityPlayerMP player = (EntityPlayerMP) entity;
                player.connection.setPlayerLocation(exitX, destinationY, exitZ,
                        exitYaw, player.rotationPitch);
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
            moved.setLocationAndAngles(exitX, destinationY, exitZ,
                    MathHelper.wrapDegrees(moved.rotationYaw + yawDelta), moved.rotationPitch);
            entity = moved;
        }

        entity.motionX = motionX;
        entity.motionZ = motionZ;
        entity.velocityChanged = true;
        entity.fallDistance = 0.0F;
        entity.getEntityData().setLong("wizardry_tales_portal_cooldown",
                entity.world.getTotalWorldTime() + 10L);
        if (entity instanceof net.minecraft.entity.EntityLivingBase) {
            ((net.minecraft.entity.EntityLivingBase) entity).timeUntilPortal = 10;
        }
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
    }
}
