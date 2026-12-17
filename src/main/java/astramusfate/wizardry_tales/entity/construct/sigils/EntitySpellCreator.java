package astramusfate.wizardry_tales.entity.construct.sigils;

import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityCircleWords;
import astramusfate.wizardry_tales.events.SpellCreation;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;
import java.util.List;

public class EntitySpellCreator extends EntityCircleWords {

    private UUID delayedTargetId;
    private boolean delayedTargetAssigned;
    private int delayedTargeting;
    private boolean delayedImpactAssigned;
    private int delayedImpactType = -1;
    private double delayedImpactX;
    private double delayedImpactY;
    private double delayedImpactZ;
    private int delayedImpactBlockX;
    private int delayedImpactBlockY;
    private int delayedImpactBlockZ;
    private int delayedImpactSide = EnumFacing.UP.getIndex();
    private UUID delayedImpactEntityId;
    private boolean delayedConditionTriggered;

    public EntitySpellCreator(World world) {
        super(world);
        lifetime = 1;
    }

    public EntitySpellCreator(World world, List<String> words, String location) {
        super(world, words);
        setLocation(location);
        lifetime = 1;
    }

    public void setDelayedTarget(Entity target, int targeting) {
        delayedTargetAssigned = true;
        delayedTargetId = target == null ? null : target.getUniqueID();
        delayedTargeting = targeting;
    }

    public void setDelayedImpact(@Nullable RayTraceResult impact) {
        delayedImpactAssigned = impact != null && impact.hitVec != null
                && impact.typeOfHit != RayTraceResult.Type.MISS;
        if (!delayedImpactAssigned) return;

        delayedImpactType = impact.typeOfHit.ordinal();
        delayedImpactX = impact.hitVec.x;
        delayedImpactY = impact.hitVec.y;
        delayedImpactZ = impact.hitVec.z;
        if (impact.typeOfHit == RayTraceResult.Type.BLOCK) {
            BlockPos blockPos = impact.getBlockPos();
            delayedImpactBlockX = blockPos.getX();
            delayedImpactBlockY = blockPos.getY();
            delayedImpactBlockZ = blockPos.getZ();
            if (impact.sideHit != null) delayedImpactSide = impact.sideHit.getIndex();
        } else if (impact.typeOfHit == RayTraceResult.Type.ENTITY && impact.entityHit != null) {
            delayedImpactEntityId = impact.entityHit.getUniqueID();
        }
    }

    public void setConditionStrainExempt(boolean conditionTriggered) {
        delayedConditionTriggered = conditionTriggered;
    }

    @Override
    public void writeSpawnData(ByteBuf data) {
        super.writeSpawnData(data);
        data.writeBoolean(delayedTargetAssigned);
        data.writeBoolean(delayedTargetId != null);
        if (delayedTargetId != null) {
            data.writeLong(delayedTargetId.getMostSignificantBits());
            data.writeLong(delayedTargetId.getLeastSignificantBits());
        }
        data.writeInt(delayedTargeting);
        data.writeBoolean(delayedImpactAssigned);
        if (delayedImpactAssigned) {
            data.writeInt(delayedImpactType);
            data.writeDouble(delayedImpactX);
            data.writeDouble(delayedImpactY);
            data.writeDouble(delayedImpactZ);
            data.writeInt(delayedImpactBlockX);
            data.writeInt(delayedImpactBlockY);
            data.writeInt(delayedImpactBlockZ);
            data.writeInt(delayedImpactSide);
            data.writeBoolean(delayedImpactEntityId != null);
            if (delayedImpactEntityId != null) {
                data.writeLong(delayedImpactEntityId.getMostSignificantBits());
                data.writeLong(delayedImpactEntityId.getLeastSignificantBits());
            }
        }
        data.writeBoolean(delayedConditionTriggered);
    }

    @Override
    public void readSpawnData(ByteBuf data) {
        super.readSpawnData(data);
        delayedTargetAssigned = data.readBoolean();
        delayedTargetId = data.readBoolean() ? new UUID(data.readLong(), data.readLong()) : null;
        delayedTargeting = data.readInt();
        delayedImpactAssigned = data.readBoolean();
        if (delayedImpactAssigned) {
            delayedImpactType = data.readInt();
            delayedImpactX = data.readDouble();
            delayedImpactY = data.readDouble();
            delayedImpactZ = data.readDouble();
            delayedImpactBlockX = data.readInt();
            delayedImpactBlockY = data.readInt();
            delayedImpactBlockZ = data.readInt();
            delayedImpactSide = data.readInt();
            delayedImpactEntityId = data.readBoolean() ? new UUID(data.readLong(), data.readLong()) : null;
        }
        delayedConditionTriggered = data.readBoolean();
    }

    @Override
    protected void writeEntityToNBT(@Nonnull NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("DelayedTargetAssigned", delayedTargetAssigned);
        tag.setInteger("DelayedTargeting", delayedTargeting);
        if (delayedTargetId != null) tag.setUniqueId("DelayedTarget", delayedTargetId);
        tag.setBoolean("DelayedImpactAssigned", delayedImpactAssigned);
        tag.setBoolean("DelayedConditionTriggered", delayedConditionTriggered);
        if (delayedImpactAssigned) {
            tag.setInteger("DelayedImpactType", delayedImpactType);
            tag.setDouble("DelayedImpactX", delayedImpactX);
            tag.setDouble("DelayedImpactY", delayedImpactY);
            tag.setDouble("DelayedImpactZ", delayedImpactZ);
            tag.setInteger("DelayedImpactBlockX", delayedImpactBlockX);
            tag.setInteger("DelayedImpactBlockY", delayedImpactBlockY);
            tag.setInteger("DelayedImpactBlockZ", delayedImpactBlockZ);
            tag.setInteger("DelayedImpactSide", delayedImpactSide);
            if (delayedImpactEntityId != null) tag.setUniqueId("DelayedImpactEntity", delayedImpactEntityId);
        }
    }

    @Override
    protected void readEntityFromNBT(@Nonnull NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        delayedTargetAssigned = tag.getBoolean("DelayedTargetAssigned");
        delayedTargeting = tag.getInteger("DelayedTargeting");
        delayedTargetId = tag.hasUniqueId("DelayedTarget") ? tag.getUniqueId("DelayedTarget") : null;
        delayedImpactAssigned = tag.getBoolean("DelayedImpactAssigned");
        delayedConditionTriggered = tag.getBoolean("DelayedConditionTriggered");
        if (delayedImpactAssigned) {
            delayedImpactType = tag.getInteger("DelayedImpactType");
            delayedImpactX = tag.getDouble("DelayedImpactX");
            delayedImpactY = tag.getDouble("DelayedImpactY");
            delayedImpactZ = tag.getDouble("DelayedImpactZ");
            delayedImpactBlockX = tag.getInteger("DelayedImpactBlockX");
            delayedImpactBlockY = tag.getInteger("DelayedImpactBlockY");
            delayedImpactBlockZ = tag.getInteger("DelayedImpactBlockZ");
            delayedImpactSide = tag.getInteger("DelayedImpactSide");
            delayedImpactEntityId = tag.hasUniqueId("DelayedImpactEntity")
                    ? tag.getUniqueId("DelayedImpactEntity") : null;
        }
    }

    @Override
    public void despawn() {
        super.despawn();
        if (getCaster() != null && getCaster() instanceof EntityPlayer) {
            Entity target = delayedTargetAssigned ? findDelayedTarget() : getCaster();
            if (delayedTargetAssigned && target == null) return;
            SpellCreation.createDelayedSpell(words, this, target, !world.isRemote, delayedTargeting,
                    findDelayedImpact(target), delayedConditionTriggered);
        }
    }

    @Nullable
    private RayTraceResult findDelayedImpact(@Nullable Entity delayedTarget) {
        if (!delayedImpactAssigned || delayedImpactType < 0
                || delayedImpactType >= RayTraceResult.Type.values().length) return null;

        RayTraceResult.Type type = RayTraceResult.Type.values()[delayedImpactType];
        Vec3d hitVec = new Vec3d(delayedImpactX, delayedImpactY, delayedImpactZ);
        EnumFacing side = EnumFacing.getFront(delayedImpactSide);
        if (type == RayTraceResult.Type.BLOCK) {
            BlockPos blockPos = new BlockPos(delayedImpactBlockX, delayedImpactBlockY, delayedImpactBlockZ);
            return new RayTraceResult(type, hitVec, side, blockPos);
        }
        if (type == RayTraceResult.Type.ENTITY) {
            Entity hitEntity = delayedTarget;
            if (delayedImpactEntityId != null
                    && (hitEntity == null || !delayedImpactEntityId.equals(hitEntity.getUniqueID()))) {
                hitEntity = findEntity(delayedImpactEntityId);
            }
            return hitEntity == null ? null : new RayTraceResult(hitEntity, hitVec);
        }
        return new RayTraceResult(type, hitVec, side,
                new BlockPos(delayedImpactBlockX, delayedImpactBlockY, delayedImpactBlockZ));
    }

    private Entity findDelayedTarget() {
        if (delayedTargetId == null) return null;
        return findEntity(delayedTargetId);
    }

    @Nullable
    private Entity findEntity(UUID id) {
        if (id == null) return null;
        for (Entity entity : world.loadedEntityList) {
            if (id.equals(entity.getUniqueID())) return entity;
        }
        return null;
    }
}
