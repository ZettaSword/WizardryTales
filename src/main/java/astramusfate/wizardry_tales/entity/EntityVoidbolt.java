package astramusfate.wizardry_tales.entity;

import electroblob.wizardry.constants.Element;
import electroblob.wizardry.entity.projectile.EntityMagicProjectile;
import electroblob.wizardry.registry.WizardryPotions;
import electroblob.wizardry.registry.WizardrySounds;
import electroblob.wizardry.util.MagicDamage;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

public class EntityVoidbolt extends EntityMagicProjectile {

    public EntityVoidbolt(World world) {
        super(world);
        this.setSize(0.3f, 0.3f);
    }

    public void setDamageMultiplier(float multiplier) {
        this.damageMultiplier = multiplier;
    }

    @Override
    public int getLifetime() {
        return 60;
    }

    @Override
    protected void onImpact(RayTraceResult rayTraceResult) {

        if (rayTraceResult.entityHit instanceof EntityLivingBase) {
            EntityLivingBase target = (EntityLivingBase) rayTraceResult.entityHit;

            float damage = 6.0f * this.damageMultiplier;
            target.attackEntityFrom(MagicDamage.causeDirectMagicDamage(this.getThrower(), MagicDamage.DamageType.WITHER), damage);

            target.addPotionEffect(new PotionEffect(MobEffects.WITHER, 60, 0, false, false));

            if (this.rand.nextFloat() < 0.25f) {
                target.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 40, 0, false, false));
            }
        }

        if (world.isRemote) {
            for (int i = 0; i < 15; i++) {
                double vx = (this.rand.nextDouble() - 0.5) * 0.8;
                double vy = this.rand.nextDouble() * 0.5;
                double vz = (this.rand.nextDouble() - 0.5) * 0.8;

                ParticleBuilder.create(Type.DARK_MAGIC, this.rand, this.posX, this.posY, this.posZ, 0.5, true)
                        .vel(vx, vy, vz)
                        .clr(0.3f, 0.0f, 0.5f)
                        .spawn(world);
            }

            for (int i = 0; i < 10; i++) {
                ParticleBuilder.create(Type.SPARKLE, this.rand, this.posX, this.posY, this.posZ, 0.5, true)
                        .clr(0.5f, 0.0f, 0.8f)
                        .spawn(world);
            }

            ParticleBuilder.create(Type.FLASH)
                    .pos(this.posX, this.posY, this.posZ)
                    .clr(0.4f, 0.0f, 0.6f)
                    .spawn(world);
        }

        if (!world.isRemote) {
            this.playSound(WizardrySounds.ENTITY_DARKNESS_ORB_HIT, 1.0F, 0.8F + this.rand.nextFloat() * 0.3F);
        }

        this.setDead();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();

        if (world.isRemote && this.ticksExisted > 1) {
            for (int i = 0; i < 2; i++) {
                double offsetX = (this.rand.nextDouble() - 0.5) * 0.1;
                double offsetY = (this.rand.nextDouble() - 0.5) * 0.1;
                double offsetZ = (this.rand.nextDouble() - 0.5) * 0.1;

                ParticleBuilder.create(Type.DARK_MAGIC)
                        .pos(this.posX + offsetX - this.motionX * 0.5,
                                this.posY + offsetY - this.motionY * 0.5,
                                this.posZ + offsetZ - this.motionZ * 0.5)
                        .vel(0, 0, 0)
                        .clr(0.3f, 0.0f, 0.5f)
                        .fade(0.5f, 0.0f, 0.7f)
                        .spawn(world);
            }

            if (this.rand.nextInt(3) == 0) {
                ParticleBuilder.create(Type.SPARKLE)
                        .pos(this.posX, this.posY, this.posZ)
                        .vel(0, 0, 0)
                        .clr(0.6f, 0.0f, 0.9f)
                        .spawn(world);
            }

            if (this.rand.nextInt(5) == 0) {
                world.spawnParticle(EnumParticleTypes.PORTAL,
                        this.posX + (this.rand.nextDouble() - 0.5) * 0.3,
                        this.posY,
                        this.posZ + (this.rand.nextDouble() - 0.5) * 0.3,
                        (this.rand.nextDouble() - 0.5) * 0.1,
                        -0.1,
                        (this.rand.nextDouble() - 0.5) * 0.1);
            }
        }
    }

    @Override
    protected float getGravityVelocity() {
        return 0.0f;
    }

    @Override
    public boolean hasNoGravity() {
        return true;
    }
}
