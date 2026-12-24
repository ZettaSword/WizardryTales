package astramusfate.wizardry_tales.entity.construct;

import astramusfate.wizardry_tales.chanting.BarricadeManager;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

import java.util.UUID;

/** A short-lived, non-colliding block model used while a real barricade block moves. */
public final class EntityChantBlockMover extends EntityFallingBlock implements IEntityAdditionalSpawnData {
    private BlockPos origin = BlockPos.ORIGIN;
    private BlockPos destination = BlockPos.ORIGIN;
    private long startedAt;
    private int travelTicks = 6;
    private UUID operationId;

    public EntityChantBlockMover(World world) {
        super(world);
        noClip = true;
        setNoGravity(true);
        setHurtEntities(false);
        setDropItemsWhenDead(false);
    }

    public EntityChantBlockMover(World world, IBlockState state, BlockPos origin, BlockPos destination,
                                 long startedAt, int travelTicks, UUID operationId) {
        super(world, origin.getX() + 0.5D, origin.getY() + 0.5D, origin.getZ() + 0.5D, state);
        this.origin = origin.toImmutable();
        this.destination = destination.toImmutable();
        this.startedAt = startedAt;
        this.travelTicks = Math.max(2, Math.min(20, travelTicks));
        this.operationId = operationId;
        noClip = true;
        setNoGravity(true);
        setHurtEntities(false);
        setDropItemsWhenDead(false);
    }

    public UUID getOperationId() { return operationId; }
    public BlockPos getOrigin() { return origin; }
    public BlockPos getDestination() { return destination; }
    public int getTravelTicks() { return travelTicks; }
    public long getStartedAt() { return startedAt; }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(origin.toLong());
        buffer.writeLong(destination.toLong());
        buffer.writeLong(startedAt);
        buffer.writeInt(travelTicks);
        buffer.writeBoolean(operationId != null);
        if (operationId != null) {
            buffer.writeLong(operationId.getMostSignificantBits());
            buffer.writeLong(operationId.getLeastSignificantBits());
        }
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        origin = BlockPos.fromLong(buffer.readLong());
        destination = BlockPos.fromLong(buffer.readLong());
        startedAt = buffer.readLong();
        travelTicks = Math.max(2, Math.min(20, buffer.readInt()));
        operationId = buffer.readBoolean() ? new UUID(buffer.readLong(), buffer.readLong()) : null;
    }

    @Override
    public void onUpdate() {
        ticksExisted++;
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        double progress = world.getTotalWorldTime() - startedAt;
        progress = Math.max(0.0D, Math.min(1.0D, progress / travelTicks));
        double eased = progress * progress * (3.0D - 2.0D * progress);
        setPosition(origin.getX() + 0.5D + (destination.getX() - origin.getX()) * eased,
                origin.getY() + 0.5D + (destination.getY() - origin.getY()) * eased,
                origin.getZ() + 0.5D + (destination.getZ() - origin.getZ()) * eased);
        motionX = motionY = motionZ = 0.0D;
        if (!world.isRemote && progress >= 1.0D) BarricadeManager.completeMover(this);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.hasKey("Origin")) origin = BlockPos.fromLong(tag.getLong("Origin"));
        if (tag.hasKey("Destination")) destination = BlockPos.fromLong(tag.getLong("Destination"));
        startedAt = tag.getLong("StartedAt");
        travelTicks = Math.max(2, Math.min(20, tag.getInteger("TravelTicks")));
        if (tag.hasUniqueId("Operation")) operationId = tag.getUniqueId("Operation");
        noClip = true;
        setNoGravity(true);
        setHurtEntities(false);
        setDropItemsWhenDead(false);
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setLong("Origin", origin.toLong());
        tag.setLong("Destination", destination.toLong());
        tag.setLong("StartedAt", startedAt);
        tag.setInteger("TravelTicks", travelTicks);
        if (operationId != null) tag.setUniqueId("Operation", operationId);
    }
}
