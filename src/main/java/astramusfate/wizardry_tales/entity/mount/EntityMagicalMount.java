package astramusfate.wizardry_tales.entity.mount;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * Base class for all magical flying mounts
 */
public abstract class EntityMagicalMount extends Entity {

    protected static final double GRAVITY = -0.04D;
    protected double mountSpeed = 0.0D;
    protected double maxSpeed = 1.0D;
    protected boolean inputForward = false;
    protected boolean inputBack = false;
    protected boolean inputLeft = false;
    protected boolean inputRight = false;
    protected boolean inputUp = false;
    protected boolean inputDown = false;

    public EntityMagicalMount(World worldIn) {
        super(worldIn);
        this.preventEntitySpawning = true;
        this.setSize(1.5F, 0.6F);
    }

    @Override
    protected void entityInit() {
    }

    @Override
    public boolean canBeCollidedWith() {
        return !this.isDead;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public void applyEntityCollision(Entity entityIn) {
        // Players and mobs can still interact with the mount, but brushing past it
        // will not shove it away from where it is parked.
    }

    @Override
    public double getMountedYOffset() {
        return 0.0D;
    }

    @Override
    public boolean canRiderInteract() {
        return true;
    }

    @Override
    public boolean shouldDismountInWater(Entity rider) {
        return false;
    }

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        if (!this.world.isRemote && !player.isSneaking()) {
            player.startRiding(this);
            return true;
        }
        return false;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();

        if (this.world.isRemote && this.isBeingRidden()
                && this.getControllingPassenger() instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) this.getControllingPassenger();
            updateMotion(player);
        } else if (!this.world.isRemote) {
            if (!this.isBeingRidden()) {
                this.motionY += GRAVITY;
                this.motionX *= 0.98D;
                this.motionZ *= 0.98D;
            }
        }

        this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);

        if (this.collidedHorizontally) {
            this.motionX = 0;
            this.motionZ = 0;
        }

        if (this.collidedVertically) {
            this.motionY = 0;
        }

        if (!this.world.isRemote && this.posY < -64.0D) {
            this.outOfWorld();
        }
    }

    protected void updateMotion(EntityPlayer player) {
        this.rotationYaw = player.rotationYaw;
        this.rotationPitch = player.rotationPitch * 0.25F;
        this.setRotation(this.rotationYaw, this.rotationPitch);

        float forward = player.moveForward;
        float strafe = player.moveStrafing;

        float yawRadians = player.rotationYaw * 0.017453292F;
        double forwardX = -MathHelper.sin(yawRadians);
        double forwardZ = MathHelper.cos(yawRadians);
        double rightX = MathHelper.cos(yawRadians);
        double rightZ = MathHelper.sin(yawRadians);
        double inputX = forwardX * forward + rightX * strafe;
        double inputZ = forwardZ * forward + rightZ * strafe;
        double inputLength = Math.sqrt(inputX * inputX + inputZ * inputZ);
        if (inputLength > 1.0D) {
            inputX /= inputLength;
            inputZ /= inputLength;
        }

        double acceleration = getMountSpeed();
        this.motionX = this.motionX * 0.72D + inputX * acceleration;
        this.motionZ = this.motionZ * 0.72D + inputZ * acceleration;

        double verticalInput = 0.0D;
        if (forward > 0.0F && player.rotationPitch < -30.0F) verticalInput += 1.0D;
        if (player.isSneaking() || (forward > 0.0F && player.rotationPitch > 30.0F)) verticalInput -= 1.0D;
        this.motionY = this.motionY * 0.65D + verticalInput * getAscendSpeed();

        double horizontalSpeed = Math.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);
        if (horizontalSpeed > maxSpeed) {
            this.motionX = (this.motionX / horizontalSpeed) * maxSpeed;
            this.motionZ = (this.motionZ / horizontalSpeed) * maxSpeed;
        }

        this.motionY = MathHelper.clamp(this.motionY, -maxSpeed * 0.5D, maxSpeed * 0.5D);
    }

    protected double getAscendSpeed() {
        return getMountSpeed() * 0.65D;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.isEntityInvulnerable(source)) {
            return false;
        } else if (!this.world.isRemote && !this.isDead) {
            if (source.getTrueSource() instanceof EntityPlayer) {
                // Drop the mount as an item when broken
                this.dropAsItem();
                this.setDead();
                return true;
            }
        }
        return false;
    }

    /**
     * Drop this mount as an item
     */
    protected abstract void dropAsItem();

    /**
     * Get the movement speed of this mount
     */
    protected abstract double getMountSpeed();

    @Nullable
    @Override
    public Entity getControllingPassenger() {
        return this.getPassengers().isEmpty() ? null : this.getPassengers().get(0);
    }

    @Override
    public boolean canPassengerSteer() {
        Entity entity = this.getControllingPassenger();
        return entity instanceof EntityPlayer;
    }

    @Override
    public void updatePassenger(Entity passenger) {
        super.updatePassenger(passenger);
        if (passenger instanceof EntityPlayer && this.isBeingRidden()) {
            double yOffset = getMountedYOffset();
            passenger.setPosition(this.posX, this.posY + yOffset, this.posZ);

            passenger.rotationYaw = this.rotationYaw;
            passenger.prevRotationYaw = this.prevRotationYaw;
        }
    }


    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {
    }

    @Override
    public void fall(float distance, float damageMultiplier) {
    }

    @Override
    public boolean isInRangeToRenderDist(double distance) {
        return distance < 4096.0D;
    }


    @Override
    protected boolean canTriggerWalking() {
        return false;
    }
}
