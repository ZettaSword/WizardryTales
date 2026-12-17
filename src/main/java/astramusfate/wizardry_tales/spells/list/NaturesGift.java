package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;

import java.util.List;

/**
 * Nature's Gift spell - Heals and buffs nearby friendly entities (animals, villagers)
 * Nature, Apprentice tier spell.
 */
public class NaturesGift extends Spell {

    public NaturesGift() {
        super(WizardryTales.MODID, "natures_gift", SpellActions.POINT_UP, false);
        this.addProperties(EFFECT_RADIUS, HEALTH);
        this.soundValues(1.0f, 1.0f, 0.1f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("NaturesGift", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (!SpellErrorHandler.validatePlayer(caster, this)) {
                return false;
            }

            try {
                double radius = SpellErrorHandler.safeGetSpellProperty(this, EFFECT_RADIUS, 8.0f) *
                        SpellErrorHandler.safeGetSpellModifier(modifiers, "range", 1.0f);
                float healAmount = SpellErrorHandler.safeGetSpellProperty(this, HEALTH, 6.0f) *
                        SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);

                radius = Math.max(3.0, Math.min(radius, 15.0));
                healAmount = Math.max(2.0f, Math.min(healAmount, 20.0f));

                int entitiesHealed = 0;
                int maxEntities = 20;

                try {
                    AxisAlignedBB searchBox = caster.getEntityBoundingBox().grow(radius);
                    List<EntityLivingBase> entities = world.getEntitiesWithinAABB(EntityLivingBase.class, searchBox,
                            entity -> entity != null && entity.isEntityAlive()
                                    && (entity == caster || isValidTarget(entity)));

                    if (entities.isEmpty()) {
                        return false;
                    }

                    for (EntityLivingBase entity : entities) {
                        if (entitiesHealed >= maxEntities) break;

                        try {
                            if (entity == null || entity.isDead) continue;

                            if (!world.isRemote) {
                                try {
                                    entity.heal(healAmount);
                                } catch (Exception e) {
                                    SpellErrorHandler.logWarning("cast", "Failed to heal entity: " + e.getMessage(), this);
                                }

                                try {
                                    if (entity == caster) {
                                        entity.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 200, 0));
                                    } else if (entity instanceof EntityAnimal) {
                                        entity.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 200, 0));
                                        entity.addPotionEffect(new PotionEffect(MobEffects.SPEED, 400, 0));
                                    } else if (entity instanceof EntityVillager) {
                                        entity.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 300, 0));
                                        entity.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 600, 0));
                                    } else if (entity instanceof EntityWaterMob) {
                                        entity.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 200, 0));
                                        entity.addPotionEffect(new PotionEffect(MobEffects.WATER_BREATHING, 1200, 0));
                                    }
                                } catch (Exception e) {
                                    SpellErrorHandler.logWarning("cast", "Failed to apply beneficial effects: " + e.getMessage(), this);
                                }
                            }

                            if (world.isRemote) {
                                try {
                                    for (int i = 0; i < 8; i++) {
                                        try {
                                            double offsetX = (world.rand.nextDouble() - 0.5) * 2.0;
                                            double offsetY = world.rand.nextDouble() * 2.5;
                                            double offsetZ = (world.rand.nextDouble() - 0.5) * 2.0;

                                            double x = entity.posX + offsetX;
                                            double y = entity.posY + offsetY;
                                            double z = entity.posZ + offsetZ;

                                            if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                                ParticleBuilder.create(Type.SPARKLE)
                                                        .pos(x, y, z)
                                                        .vel(0, 0.1, 0)
                                                        .time(30)
                                                        .spawn(world);
                                            }
                                        } catch (Exception e) {
                                            break;
                                        }
                                    }
                                } catch (Exception e) {
                                    SpellErrorHandler.logWarning("cast", "Failed to spawn healing particles for entity: " + e.getMessage(), this);
                                }
                            }

                            entitiesHealed++;

                        } catch (Exception e) {
                            SpellErrorHandler.logWarning("cast", "Failed to process entity healing: " + e.getMessage(), this);
                        }
                    }

                } catch (Exception e) {
                    SpellErrorHandler.logError("cast", "Failed to find entities in radius: " + e.getMessage(), this, e);
                    return false;
                }

                if (world.isRemote && entitiesHealed > 0) {
                    try {
                        for (int i = 0; i < 20; i++) {
                            try {
                                double angle = (double) i / 20.0 * Math.PI * 2.0;
                                double distance = radius * (0.5 + world.rand.nextDouble() * 0.5);
                                double height = world.rand.nextDouble() * 3.0;

                                double x = caster.posX + Math.cos(angle) * distance;
                                double y = caster.posY + height;
                                double z = caster.posZ + Math.sin(angle) * distance;

                                if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                    ParticleBuilder.create(Type.LEAF)
                                            .pos(x, y, z)
                                            .vel(0, 0.05, 0)
                                            .time(40)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to spawn nature blessing particles: " + e.getMessage(), this);
                    }
                }

                try {
                    world.playSound(null, caster.posX, caster.posY, caster.posZ,
                            SoundEvents.BLOCK_GRASS_STEP, SoundCategory.PLAYERS, 1.0F, 1.2F);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play nature sound: " + e.getMessage(), this);
                }

                try {
                    this.playSound(world, caster, ticksInUse, -1, modifiers);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play spell sound: " + e.getMessage(), this);
                }

                return entitiesHealed > 0;

            } catch (Exception e) {
                SpellErrorHandler.logError("cast", "Error in nature's gift execution: " + e.getMessage(), this, e);
                return false;
            }
        });
    }

    /**
     * Safely determines if an entity is a valid target for nature's gift
     */
    private boolean isValidTarget(EntityLivingBase entity) {
        try {
            return entity instanceof EntityAnimal ||
                    entity instanceof EntityVillager ||
                    entity instanceof EntityWaterMob;
        } catch (Exception e) {
            SpellErrorHandler.logWarning("isValidTarget", "Failed to check target validity: " + e.getMessage(), this);
            return false;
        }
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
