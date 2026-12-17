package astramusfate.wizardry_tales.potion;

import astramusfate.wizardry_tales.WizardryTales;
import electroblob.wizardry.potion.PotionMagicEffect;
import electroblob.wizardry.util.ParticleBuilder;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

public class AngelBlessEffect extends PotionMagicEffect {

    private static final double Y_NUDGE_ACCELERATION = 0.075D;

    public AngelBlessEffect() {
        super(true, 0xFFA500, new ResourceLocation(WizardryTales.MODID, "textures/potions/angels_bless.png"));
        setPotionName("potion." + WizardryTales.MODID + ":angels_bless");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity.motionY < 0.0D) entity.motionY *= 0.8D;

        if (!entity.onGround && entity.isSprinting() && !entity.isInWater() && !entity.isInLava()
                && !entity.isElytraFlying()) {
            double speed = 0.5D;
            double acceleration = 0.05D;
            if ((Math.abs(entity.motionX) < speed || entity.motionX / entity.getLookVec().x < 0)
                    && (Math.abs(entity.motionZ) < speed || entity.motionZ / entity.getLookVec().z < 0)) {
                entity.addVelocity(entity.getLookVec().x * acceleration, 0,
                        entity.getLookVec().z * acceleration);
            }
            if (Math.abs(entity.motionY) < speed || entity.motionY / entity.getLookVec().y < 0) {
                entity.motionY += entity.getLookVec().y * acceleration + Y_NUDGE_ACCELERATION;
            }
        }

        entity.fallDistance = 0;
        if (entity.world.isRemote && entity.ticksExisted % 2 == 0 && !entity.onGround && entity.isAirBorne) {
            World world = entity.world;
            double x = entity.posX + world.rand.nextDouble() * 3.0D - 1.5D;
            double y = entity.posY + entity.getEyeHeight() + world.rand.nextDouble() * 0.25D - 1.5D;
            double z = entity.posZ + world.rand.nextDouble() * 3.0D - 1.5D;
            ParticleBuilder.create(ParticleBuilder.Type.SPARKLE).pos(x, y, z).vel(0, -0.1, 0)
                    .time(15).clr(0.8f, 1, 0.5f).spawn(world);
        }
    }
}
