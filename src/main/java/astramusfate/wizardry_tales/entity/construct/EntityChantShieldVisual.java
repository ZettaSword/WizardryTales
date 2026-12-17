package astramusfate.wizardry_tales.entity.construct;

import astramusfate.wizardry_tales.chanting.ChantTheme;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;

import java.util.UUID;

/** Replicated translucent forcefield sphere used by the shield and reflect chants. */
public class EntityChantShieldVisual extends Entity {
    private static final DataParameter<Integer> OWNER_ID = EntityDataManager.createKey(
            EntityChantShieldVisual.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> CASTER_ID = EntityDataManager.createKey(
            EntityChantShieldVisual.class, DataSerializers.VARINT);
    private static final DataParameter<Float> RADIUS = EntityDataManager.createKey(
            EntityChantShieldVisual.class, DataSerializers.FLOAT);
    private static final DataParameter<Boolean> REFLECT_VISUAL = EntityDataManager.createKey(
            EntityChantShieldVisual.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Integer> LIFETIME_START = EntityDataManager.createKey(
            EntityChantShieldVisual.class, DataSerializers.VARINT);
    private static final DataParameter<Integer> LIFETIME_END = EntityDataManager.createKey(
            EntityChantShieldVisual.class, DataSerializers.VARINT);
    private static final DataParameter<Boolean> SECOND_VOICE_THEME = EntityDataManager.createKey(
            EntityChantShieldVisual.class, DataSerializers.BOOLEAN);
    private static final String NBT_RADIUS = "ShieldRadius";
    private static final String NBT_LIFETIME = "ShieldLifetime";
    private static final String NBT_OWNER = "ShieldOwner";
    private static final String NBT_CONTROLLER = "ShieldController";
    private static final String NBT_REFLECT = "ReflectVisual";

    private UUID ownerUuid;
    private UUID casterUuid;
    private int ownerLookupGrace = 40;

    public EntityChantShieldVisual(World world) {
        super(world);
        this.noClip = true;
        this.ignoreFrustumCheck = true;
        this.setSize(4.0F, 4.0F);
    }

    @Override
    protected void entityInit() {
        this.dataManager.register(OWNER_ID, 0);
        this.dataManager.register(CASTER_ID, 0);
        this.dataManager.register(RADIUS, 2.0F);
        this.dataManager.register(REFLECT_VISUAL, false);
        this.dataManager.register(LIFETIME_START, 0);
        this.dataManager.register(LIFETIME_END, 100);
        this.dataManager.register(SECOND_VOICE_THEME, false);
    }

    public void setShieldOwner(EntityLivingBase owner) {
        if (owner == null) return;
        this.ownerUuid = owner.getUniqueID();
        this.dataManager.set(OWNER_ID, owner.getEntityId());
        if (!this.world.isRemote) {
            this.dataManager.set(SECOND_VOICE_THEME, ChantTheme.isSecondVoiceCastActive(owner));
        }
        followOwner(owner);
    }

    public boolean hasSecondVoiceTheme() {
        return this.dataManager.get(SECOND_VOICE_THEME);
    }

    public EntityLivingBase getShieldOwner() {
        int ownerId = this.dataManager.get(OWNER_ID);
        Entity entity = ownerId > 0 ? this.world.getEntityByID(ownerId) : null;
        if (!(entity instanceof EntityLivingBase) && this.ownerUuid != null) {
            for (Entity loaded : this.world.loadedEntityList) {
                if (this.ownerUuid.equals(loaded.getUniqueID())) {
                    entity = loaded;
                    break;
                }
            }
        }
        return entity instanceof EntityLivingBase ? (EntityLivingBase) entity : null;
    }

    public void setCaster(EntityLivingBase caster) {
        if (caster == null) return;
        casterUuid = caster.getUniqueID();
        dataManager.set(CASTER_ID, caster.getEntityId());
    }

    public EntityLivingBase getCaster() {
        int id = dataManager.get(CASTER_ID);
        Entity entity = id > 0 ? world.getEntityByID(id) : null;
        if (!(entity instanceof EntityLivingBase) && casterUuid != null) {
            for (Entity loaded : world.loadedEntityList) {
                if (casterUuid.equals(loaded.getUniqueID())) { entity = loaded; break; }
            }
        }
        return entity instanceof EntityLivingBase ? (EntityLivingBase) entity : null;
    }

    public void setRadius(float radius) {
        float clamped = Math.max(1.0F, Math.min(16.0F, radius));
        this.dataManager.set(RADIUS, clamped);
        updateSizeForVisual();
        EntityLivingBase owner = getShieldOwner();
        if (owner != null) followOwner(owner);
    }

    public float getRadius() {
        return this.dataManager.get(RADIUS);
    }

    public void setReflectVisual(boolean reflectVisual) {
        this.dataManager.set(REFLECT_VISUAL, reflectVisual);
        updateSizeForVisual();
        EntityLivingBase owner = getShieldOwner();
        if (owner != null) followOwner(owner);
    }

    public boolean isReflectVisual() {
        return this.dataManager.get(REFLECT_VISUAL);
    }

    private void updateSizeForVisual() {
        if (isReflectVisual()) this.setSize(1.2F, 1.4F);
        else {
            float diameter = getRadius() * 2.0F;
            this.setSize(diameter, diameter);
        }
    }

    public void setLifetimeTicks(int ticks) {
        this.dataManager.set(LIFETIME_START, this.ticksExisted);
        this.dataManager.set(LIFETIME_END, this.ticksExisted + Math.max(1, ticks));
    }

    public int getLifetimeStartTick() {
        return this.dataManager.get(LIFETIME_START);
    }

    public int getLifetimeEndTick() {
        return this.dataManager.get(LIFETIME_END);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        EntityLivingBase owner = getShieldOwner();
        if (owner != null && !owner.isDead) {
            followOwner(owner);
            ownerLookupGrace = 40;
        } else if (!this.world.isRemote && ownerLookupGrace-- <= 0) {
            setDead();
            return;
        }

        if (!this.world.isRemote && this.ticksExisted >= getLifetimeEndTick()) setDead();
    }

    private void followOwner(EntityLivingBase owner) {
        if (isReflectVisual()) {
            setPosition(owner.posX, owner.posY, owner.posZ);
            setRotation(owner.renderYawOffset, 0.0F);
            return;
        }
        double centerY = owner.posY + owner.height * 0.5D;
        setPosition(owner.posX, centerY - getRadius(), owner.posZ);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return isReflectVisual() ? getEntityBoundingBox().grow(1.5D, 1.0D, 1.5D)
                : getEntityBoundingBox().grow(0.25D);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {
        if (compound.hasKey(NBT_RADIUS)) setRadius(compound.getFloat(NBT_RADIUS));
        if (compound.hasKey(NBT_LIFETIME)) {
            setLifetimeTicks(Math.max(1, compound.getInteger(NBT_LIFETIME)));
        }
        if (compound.hasUniqueId(NBT_OWNER)) ownerUuid = compound.getUniqueId(NBT_OWNER);
        if (compound.hasUniqueId(NBT_CONTROLLER)) casterUuid = compound.getUniqueId(NBT_CONTROLLER);
        if (compound.hasKey(NBT_REFLECT)) setReflectVisual(compound.getBoolean(NBT_REFLECT));
        if (compound.hasKey("secondVoiceTheme")) {
            this.dataManager.set(SECOND_VOICE_THEME, compound.getBoolean("secondVoiceTheme"));
        } else if (compound.hasKey("KonrasChantTheme")) {
            this.dataManager.set(SECOND_VOICE_THEME, compound.getBoolean("KonrasChantTheme"));
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {
        compound.setFloat(NBT_RADIUS, getRadius());
        compound.setInteger(NBT_LIFETIME, Math.max(1, getLifetimeEndTick() - ticksExisted));
        compound.setBoolean(NBT_REFLECT, isReflectVisual());
        compound.setBoolean("secondVoiceTheme", hasSecondVoiceTheme());
        if (ownerUuid != null) compound.setUniqueId(NBT_OWNER, ownerUuid);
        if (casterUuid != null) compound.setUniqueId(NBT_CONTROLLER, casterUuid);
    }
}
