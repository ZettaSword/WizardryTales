package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.constants.SpellType;
import electroblob.wizardry.constants.Tier;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.SpellRay;
import electroblob.wizardry.util.MagicDamage;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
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
 * Mind Jab spell - causes slowness and nausea debuffs on target.
 * Necromancy, Novice tier spell.
 */
public class MindJab extends SpellRay {

    public MindJab() {
        super(WizardryTales.MODID, "mind_jab", SpellActions.POINT, false);
        this.addProperties(RANGE, DAMAGE, EFFECT_DURATION, EFFECT_STRENGTH);
        this.soundValues(1.0f, 1.4f, 0.1f);
    }

    @Override
    protected boolean onEntityHit(World world, Entity target, Vec3d hit, EntityLivingBase caster, Vec3d origin, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("MindJab", () -> {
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

            int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, EFFECT_DURATION, 60.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, "duration", 1.0f));
            int strength = (int) (SpellErrorHandler.safeGetSpellProperty(this, EFFECT_STRENGTH, 1.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f));

            duration = Math.max(100, Math.min(duration, 600));
            strength = Math.max(0, Math.min(strength, 3));

            try {
                if (!world.isRemote) {
                    try {
                        livingTarget.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, duration, strength, false, true));
                        livingTarget.addPotionEffect(new PotionEffect(MobEffects.NAUSEA, duration, 0, false, true));
                        livingTarget.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, duration, Math.max(0, strength - 1), false, true));

                        float damage = SpellErrorHandler.safeGetSpellProperty(this, DAMAGE, 3.0f)
                                * SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
                        livingTarget.attackEntityFrom(
                                MagicDamage.causeDirectMagicDamage(caster, MagicDamage.DamageType.MAGIC), damage);
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("onEntityHit", "Failed to apply mental effects: " + e.getMessage(), this);
                        return false;
                    }

                    try {
                        world.playSound(null, livingTarget.posX, livingTarget.posY, livingTarget.posZ,
                                SoundEvents.ENTITY_GHAST_SCREAM, SoundCategory.HOSTILE, 0.5F, 2.0F);
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("onEntityHit", "Failed to play mind jab sound: " + e.getMessage(), this);
                    }
                }

                if (world.isRemote) {
                    try {
                        int particleCount = Math.min(15, strength * 5 + 5);
                        for (int i = 0; i < particleCount; i++) {
                            try {
                                double offsetX = (world.rand.nextDouble() - 0.5) * 2.0;
                                double offsetY = world.rand.nextDouble() * livingTarget.height;
                                double offsetZ = (world.rand.nextDouble() - 0.5) * 2.0;

                                double x = livingTarget.posX + offsetX;
                                double y = livingTarget.posY + offsetY;
                                double z = livingTarget.posZ + offsetZ;

                                if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                    ParticleBuilder.create(Type.DARK_MAGIC)
                                            .pos(x, y, z)
                                            .vel(-offsetX * 0.1, 0.05, -offsetZ * 0.1)
                                            .clr(0.4f, 0.0f, 0.4f)
                                            .time(30)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }

                        for (int i = 0; i < 8; i++) {
                            try {
                                double angle = (i * Math.PI * 2) / 8;
                                double radius = 0.8;

                                double x = livingTarget.posX + Math.cos(angle) * radius;
                                double z = livingTarget.posZ + Math.sin(angle) * radius;
                                double y = livingTarget.posY + livingTarget.getEyeHeight() + 0.3;

                                if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                    ParticleBuilder.create(Type.SPARKLE)
                                            .pos(x, y, z)
                                            .vel(-Math.cos(angle) * 0.05, 0.02, -Math.sin(angle) * 0.05)
                                            .clr(0.6f, 0.0f, 0.6f)
                                            .time(40)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("onEntityHit", "Failed to spawn mind jab particles: " + e.getMessage(), this);
                    }
                }

                return true;

            } catch (Exception e) {
                SpellErrorHandler.logError("onEntityHit", "Error in mind jab execution: " + e.getMessage(), this, e);
                return false;
            }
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
