package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import astramusfate.wizardry_tales.registry.TalesEffects;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.spell.SpellRay;
import electroblob.wizardry.util.EntityUtils;
import electroblob.wizardry.util.MagicDamage;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Chain Shackles spell - binds enemies with magical chains and chain texture overlay.
 * Sorcery, Apprentice tier spell.
 */
public class ChainShackles extends SpellRay {

    public ChainShackles() {
        super(WizardryTales.MODID, "chain_shackles", SpellActions.POINT, false);
        this.addProperties(RANGE, DAMAGE, EFFECT_DURATION, EFFECT_RADIUS, DURATION, EFFECT_STRENGTH);
        this.soundValues(0.8f, 1.1f, 0.2f);
    }

    @Override
    protected boolean onEntityHit(World world, Entity target, Vec3d hit, EntityLivingBase caster, Vec3d origin, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("ChainShackles", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (target == null) {
                SpellErrorHandler.logWarning("onEntityHit", "Target is null", this);
                return false;
            }

            if (!(target instanceof EntityLivingBase)) {
                SpellErrorHandler.logWarning("onEntityHit", "Target is not a living entity", this);
                return false;
            }

            EntityLivingBase livingTarget = (EntityLivingBase) target;
            if (!SpellErrorHandler.validateTarget(livingTarget, this)) {
                return false;
            }

            if (target instanceof EntitySlime) {
                return false;
            }

            float durationProperty = SpellErrorHandler.safeGetSpellProperty(this, Spell.DURATION, 100.0f);
            float strengthProperty = SpellErrorHandler.safeGetSpellProperty(this, Spell.EFFECT_STRENGTH, 1.0f);
            float potencyModifier = SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);

            int duration = Math.max(40, Math.min((int) (durationProperty * potencyModifier), 1200));
            double radius = Math.max(1.0, Math.min(3.0 * potencyModifier, 10.0));
            int strength = Math.max(0, Math.min((int) (strengthProperty * potencyModifier), 5));

            if (!world.isRemote) {
                try {
                    if (TalesEffects.chain_binding != null) {
                        livingTarget.addPotionEffect(new PotionEffect(TalesEffects.chain_binding, duration, strength, false, true));
                    } else {
                        livingTarget.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, duration, 2, false, true));
                        livingTarget.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, duration, 1, false, true));
                    }

                    livingTarget.addPotionEffect(new PotionEffect(MobEffects.MINING_FATIGUE, duration, 1, false, false));

                    try {
                        world.playSound(null, livingTarget.posX, livingTarget.posY, livingTarget.posZ,
                                SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 0.8F, 1.2F);
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("onEntityHit", "Failed to play binding sound: " + e.getMessage(), this);
                    }
                } catch (Exception e) {
                    SpellErrorHandler.logError("onEntityHit", "Failed to apply chain binding effects: " + e.getMessage(), this, e);
                    return false;
                }
            }

            if (world.isRemote) {
                try {
                    int particleCount = Math.min(60, (int) (radius * 15));

                    for (int layer = 0; layer < 3; layer++) {
                        double layerRadius = 0.3 + (layer * 0.2);
                        int layerParticles = particleCount / 3;

                        for (int i = 0; i < layerParticles; i++) {
                            try {
                                double angle = (i * Math.PI * 2) / layerParticles;
                                double offsetX = Math.cos(angle) * layerRadius;
                                double offsetZ = Math.sin(angle) * layerRadius;

                                double heightFraction = (double) i / layerParticles;
                                double y = livingTarget.posY + (heightFraction * livingTarget.height * 1.2);

                                double x = livingTarget.posX + offsetX;
                                double z = livingTarget.posZ + offsetZ;

                                if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                    ParticleBuilder.create(Type.SPARKLE)
                                            .pos(x, y, z)
                                            .vel(offsetX * 0.02, 0.01, offsetZ * 0.02)
                                            .clr(0.4f, 0.4f, 0.4f)
                                            .time(80)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }
                    }

                    for (int i = 0; i < 25; i++) {
                        try {
                            double angle = world.rand.nextDouble() * Math.PI * 2;
                            double distance = 0.5 + world.rand.nextDouble() * 0.8;
                            double offsetX = Math.cos(angle) * distance;
                            double offsetZ = Math.sin(angle) * distance;
                            double offsetY = world.rand.nextDouble() * livingTarget.height;

                            double x = livingTarget.posX + offsetX;
                            double y = livingTarget.posY + offsetY;
                            double z = livingTarget.posZ + offsetZ;

                            if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                ParticleBuilder.create(Type.SPARKLE)
                                        .pos(x, y, z)
                                        .vel(-offsetX * 0.05, 0.02, -offsetZ * 0.05)
                                        .clr(0.6f, 0.5f, 0.3f)
                                        .time(100)
                                        .spawn(world);
                            }
                        } catch (Exception e) {
                            break;
                        }
                    }

                    for (int i = 0; i < 15; i++) {
                        try {
                            double offsetX = (world.rand.nextDouble() - 0.5) * 2.5;
                            double offsetY = world.rand.nextDouble() * livingTarget.height * 1.1;
                            double offsetZ = (world.rand.nextDouble() - 0.5) * 2.5;

                            double x = livingTarget.posX + offsetX;
                            double y = livingTarget.posY + offsetY;
                            double z = livingTarget.posZ + offsetZ;

                            if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                ParticleBuilder.create(Type.SPARKLE)
                                        .pos(x, y, z)
                                        .vel(-offsetX * 0.1, 0.05, -offsetZ * 0.1)
                                        .clr(0.3f, 0.2f, 0.1f)
                                        .time(60)
                                        .spawn(world);
                            }
                        } catch (Exception e) {
                            break;
                        }
                    }
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("onEntityHit", "Failed to spawn chain particles: " + e.getMessage(), this);
                }
            }

            return true;
        });
    }

    @Override
    protected boolean onBlockHit(World world, BlockPos pos, EnumFacing side, Vec3d hit, EntityLivingBase caster, Vec3d origin, int ticksInUse, SpellModifiers modifiers) {
        return false;
    }

    @Override
    protected boolean onMiss(World world, EntityLivingBase caster, Vec3d origin, Vec3d direction, int ticksInUse, SpellModifiers modifiers) {
        return false;
    }


    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
