package astramusfate.wizardry_tales.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import astramusfate.wizardry_tales.WizardryTales;

/**
 * Custom potion effect for Chain Shackles that applies visual chain overlay
 */
public class ChainBindingEffect extends Potion {

    public static final ResourceLocation CHAIN_OVERLAY_TEXTURE = new ResourceLocation(WizardryTales.MODID, "textures/effects/chain_overlay.png");

    public ChainBindingEffect() {
        super(true, 0x8B4513);
        this.setPotionName("effect." + WizardryTales.MODID + ".chain_binding");
        this.setIconIndex(0, 0);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (!entity.world.isRemote) {
            // Prevent movement by drastically reducing motion
            entity.motionX *= 0.02;
            entity.motionZ *= 0.02;

            if (entity.motionY > 0.05) {
                entity.motionY = 0;
            }

            if (entity.world.rand.nextInt(3) == 0) {
                int particleCount = 2 + amplifier;

                for (int i = 0; i < particleCount; i++) {
                    double angle = entity.world.rand.nextDouble() * Math.PI * 2;
                    double radius = 0.3 + entity.world.rand.nextDouble() * 0.5;
                    double offsetX = Math.cos(angle) * radius;
                    double offsetZ = Math.sin(angle) * radius;
                    double offsetY = entity.world.rand.nextDouble() * entity.height;

                    double x = entity.posX + offsetX;
                    double y = entity.posY + offsetY;
                    double z = entity.posZ + offsetZ;

                    if (i % 2 == 0) {
                        entity.world.spawnParticle(net.minecraft.util.EnumParticleTypes.CRIT,
                                x, y, z, -offsetX * 0.1, 0.02, -offsetZ * 0.1);
                    } else {
                        entity.world.spawnParticle(net.minecraft.util.EnumParticleTypes.SMOKE_NORMAL,
                                x, y, z, 0, 0.05, 0);
                    }
                }
            }

            if (entity.ticksExisted % 10 == 0) {
                int ringParticles = 8;
                for (int i = 0; i < ringParticles; i++) {
                    double angle = (i * Math.PI * 2) / ringParticles;
                    double radius = 0.6;
                    double offsetX = Math.cos(angle) * radius;
                    double offsetZ = Math.sin(angle) * radius;
                    double y = entity.posY + entity.height * 0.5;

                    double x = entity.posX + offsetX;
                    double z = entity.posZ + offsetZ;

                    entity.world.spawnParticle(net.minecraft.util.EnumParticleTypes.VILLAGER_ANGRY,
                            x, y, z, 0, 0.01, 0);
                }
            }
        } else {
            if (entity.world.rand.nextInt(2) == 0) {
                double x = entity.posX + (entity.world.rand.nextDouble() - 0.5) * entity.width * 1.5;
                double y = entity.posY + entity.world.rand.nextDouble() * entity.height;
                double z = entity.posZ + (entity.world.rand.nextDouble() - 0.5) * entity.width * 1.5;

                entity.world.spawnParticle(net.minecraft.util.EnumParticleTypes.FIREWORKS_SPARK, x, y, z, 0, 0, 0);
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasStatusIcon() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getStatusIconIndex() {
        Minecraft.getMinecraft().getTextureManager().bindTexture(CHAIN_OVERLAY_TEXTURE);
        return super.getStatusIconIndex();
    }
}
