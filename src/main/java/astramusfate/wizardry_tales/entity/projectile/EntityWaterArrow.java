package astramusfate.wizardry_tales.entity.projectile;

import astramusfate.wizardry_tales.spells.TalesSpells;
import electroblob.wizardry.entity.projectile.EntityMagicMissile;
import electroblob.wizardry.registry.WizardrySounds;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.MagicDamage;
import electroblob.wizardry.util.ParticleBuilder;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class EntityWaterArrow extends EntityMagicMissile {

    public EntityWaterArrow(World world) {
        super(world);
    }

    @Override
    public double getDamage() {
        return TalesSpells.water_arrow.getProperty(Spell.DAMAGE).floatValue();
    }

    @Override
    public int getLifetime() {
        return 12;
    }

    @Override
    public boolean doGravity() {
        return true;
    }

    @Override
    public boolean doDeceleration() {
        return false;
    }

    @Override
    public void onEntityHit(EntityLivingBase target) {
        playSound(WizardrySounds.ENTITY_BUBBLE_POP, 1.0F, 1.2F / (rand.nextFloat() * 0.2F + 0.9F));
        if (world.isRemote) ParticleBuilder.create(ParticleBuilder.Type.MAGIC_BUBBLE).pos(posX, posY, posZ)
                .clr(0.65f, 0.65f, 1.0f).spawn(world);
    }

    @Override
    public void onBlockHit(RayTraceResult hit) {
        if (world.isRemote) {
            Vec3d point = hit.hitVec.add(new Vec3d(hit.sideHit.getDirectionVec()).scale(0.15));
            ParticleBuilder.create(ParticleBuilder.Type.MAGIC_BUBBLE).pos(point)
                    .clr(0.65f, 0.65f, 1.0f).fade(0.5f, 0.5f, 0.86f).spawn(world);
            playSound(WizardrySounds.ENTITY_BUBBLE_POP, 1.0F, 1.2F / (rand.nextFloat() * 0.2F + 0.9F));
        }
    }

    public MagicDamage.DamageType getDamageType() {
        return MagicDamage.DamageType.POISON;
    }

    @Override
    public void tickInAir() {
        if (!world.isRemote) return;
        ParticleBuilder.create(ParticleBuilder.Type.MAGIC_BUBBLE, rand, posX, posY, posZ, 0.03, true)
                .clr(0.65f, 0.65f, 1.0f).fade(0.7f, 0, 1).time(rand.nextInt(11) + 10).spawn(world);
        if (ticksExisted > 1) {
            double x = posX - motionX / 2;
            double y = posY - motionY / 2;
            double z = posZ - motionZ / 2;
            ParticleBuilder.create(ParticleBuilder.Type.MAGIC_BUBBLE, rand, x, y, z, 0.03, true)
                    .clr(0.65f, 0.65f, 1.0f).fade(0.7f, 0, 1).time(rand.nextInt(11) + 10).spawn(world);
        }
    }

    @Override
    protected void entityInit() {
    }
}
