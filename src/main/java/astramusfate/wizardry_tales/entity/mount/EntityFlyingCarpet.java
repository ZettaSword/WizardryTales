package astramusfate.wizardry_tales.entity.mount;

import astramusfate.wizardry_tales.registry.TalesItems;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;

/**
 * Flying Carpet mount entity
 * A magical carpet that allows flight
 */
public class EntityFlyingCarpet extends EntityMagicalMount {

    public EntityFlyingCarpet(World worldIn) {
        super(worldIn);
        this.setSize(1.92F, 0.56F);
        this.mountSpeed = 0.15D;
        this.maxSpeed = 0.8D;
    }

    @Override
    public double getMountedYOffset() {
        return -0.1D;
    }

    @Override
    protected double getMountSpeed() {
        return this.mountSpeed;
    }

    @Override
    protected void dropAsItem() {
        if (!this.world.isRemote) {
            this.entityDropItem(new ItemStack(TalesItems.flying_carpet), 0.0F);
        }
    }

    @Override
    public void onUpdate() {
        super.onUpdate();

        if (this.world.isRemote) {
            boolean isMoving = Math.abs(this.motionX) > 0.01 || Math.abs(this.motionZ) > 0.01 || Math.abs(this.motionY) > 0.01;

            if (this.isBeingRidden() && isMoving) {
                for (int i = 0; i < 4; i++) {
                    double offsetX = (this.rand.nextDouble() - 0.5D) * 2.4D;
                    double offsetZ = (this.rand.nextDouble() - 0.5D) * 2.4D;
                    double offsetY = this.rand.nextDouble() * 0.5D;

                    this.world.spawnParticle(
                            EnumParticleTypes.SPELL_MOB,
                            this.posX + offsetX,
                            this.posY - 0.2D + offsetY,
                            this.posZ + offsetZ,
                            0.6D + this.rand.nextFloat() * 0.4D,
                            0.4D + this.rand.nextFloat() * 0.4D,
                            0.8D + this.rand.nextFloat() * 0.2D
                    );
                }

                double angle = this.ticksExisted * 0.1D;
                for (int i = 0; i < 2; i++) {
                    double radius = 1.2D + Math.sin(this.ticksExisted * 0.05D) * 0.24D;
                    double x = this.posX + Math.cos(angle + i * Math.PI) * radius;
                    double z = this.posZ + Math.sin(angle + i * Math.PI) * radius;

                    this.world.spawnParticle(
                            EnumParticleTypes.ENCHANTMENT_TABLE,
                            x, this.posY + 0.1D, z,
                            0.0D, 0.05D, 0.0D
                    );
                }

                if (this.rand.nextInt(3) == 0) {
                    this.world.spawnParticle(
                            EnumParticleTypes.PORTAL,
                            this.posX + (this.rand.nextDouble() - 0.5D) * 2.0D,
                            this.posY - 0.1D,
                            this.posZ + (this.rand.nextDouble() - 0.5D) * 2.0D,
                            (this.rand.nextDouble() - 0.5D) * 0.1D,
                            -0.05D - this.rand.nextDouble() * 0.05D,
                            (this.rand.nextDouble() - 0.5D) * 0.1D
                    );
                }
            } else if (this.isBeingRidden()) {
                if (this.rand.nextInt(8) == 0) {
                    double offsetX = (this.rand.nextDouble() - 0.5D) * 2.0D;
                    double offsetZ = (this.rand.nextDouble() - 0.5D) * 2.0D;

                    this.world.spawnParticle(
                            EnumParticleTypes.ENCHANTMENT_TABLE,
                            this.posX + offsetX,
                            this.posY - 0.1D,
                            this.posZ + offsetZ,
                            0.0D, 0.02D, 0.0D
                    );
                }
            }
        }
    }

    @Override
    protected void updateMotion(EntityPlayer player) {
        super.updateMotion(player);
    }

    @Override
    protected double getAscendSpeed() {
        return this.mountSpeed * 0.65D;
    }
}
