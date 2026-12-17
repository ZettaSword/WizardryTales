package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.SpellRay;
import electroblob.wizardry.util.MagicDamage;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.SpellModifiers;
import electroblob.wizardry.registry.WizardryItems;
import electroblob.wizardry.registry.WizardryPotions;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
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
 * SoulBurn - Necromancy spell that burns the target's soul energy
 */
public class SoulBurn extends SpellRay {

    public SoulBurn() {
        super(WizardryTales.MODID, "soul_burn", SpellActions.POINT, false);
        this.addProperties(RANGE, DAMAGE, EFFECT_DURATION);
        this.soundValues(0.8f, 1.1f, 0.3f);
    }

    @Override
    protected boolean onEntityHit(World world, Entity target, Vec3d hit, EntityLivingBase caster, Vec3d origin, int ticksInUse, SpellModifiers modifiers) {
        if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
            return false;
        }

        return SpellErrorHandler.safeExecute("SoulBurn", () -> {
            if (!(target instanceof EntityLivingBase)) {
                return false;
            }

            EntityLivingBase livingTarget = (EntityLivingBase) target;
            if (!SpellErrorHandler.validateTarget(livingTarget, this)) {
                return false;
            }

            float damage = SpellErrorHandler.safeGetSpellProperty(this, DAMAGE, 6.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
            int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, EFFECT_DURATION, 200.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f));

            damage = Math.max(1.0f, Math.min(damage, 50.0f));
            duration = Math.max(20, Math.min(duration, 1200));

            if (!world.isRemote) {
                try {
                    if (livingTarget.attackEntityFrom(
                            MagicDamage.causeDirectMagicDamage(caster, MagicDamage.DamageType.MAGIC),
                            damage)) {

                        if (WizardryPotions.decay != null) {
                            livingTarget.addPotionEffect(new PotionEffect(
                                    WizardryPotions.decay, duration, 0
                            ));
                        } else {
                            livingTarget.addPotionEffect(new PotionEffect(
                                    MobEffects.WITHER, duration / 2, 0
                            ));
                        }

                        world.playSound(null, livingTarget.posX, livingTarget.posY, livingTarget.posZ,
                                SoundEvents.ENTITY_BLAZE_HURT, SoundCategory.PLAYERS, 0.7F, 1.2F);
                    }
                } catch (Exception e) {
                    WizardryTales.log.error("Error applying SoulBurn effects: " + e.getMessage(), e);
                    return false;
                }
            }

            if (world.isRemote) {
                try {
                    for (int i = 0; i < 15; i++) {
                        double px = livingTarget.posX + (world.rand.nextDouble() - 0.5) * 2;
                        double py = livingTarget.posY + world.rand.nextDouble() * 2;
                        double pz = livingTarget.posZ + (world.rand.nextDouble() - 0.5) * 2;

                        ParticleBuilder.create(ParticleBuilder.Type.DARK_MAGIC)
                                .pos(px, py, pz)
                                .vel(0, 0.1, 0)
                                .clr(0.3f, 0.0f, 0.1f)
                                .time(30)
                                .spawn(world);
                    }
                } catch (Exception e) {
                    WizardryTales.log.error("Error spawning SoulBurn particles: " + e.getMessage(), e);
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
