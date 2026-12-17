package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.EntityUtils;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/**
 * NaturesBane - Withers plant life in area
 */
public class NaturesBane extends Spell {

    public NaturesBane() {
        super(WizardryTales.MODID, "natures_bane", SpellActions.POINT_DOWN, false);
        this.addProperties(EFFECT_RADIUS, EFFECT_DURATION);
        this.soundValues(1.0f, 0.6f, 0.2f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("NaturesBane", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (!SpellErrorHandler.validatePlayer(caster, this)) {
                return false;
            }

            double radius = SpellErrorHandler.safeGetSpellProperty(this, EFFECT_RADIUS, 5.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
            int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, EFFECT_DURATION, 200.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f));

            radius = Math.max(1.0, Math.min(radius, 20.0));
            duration = Math.max(20, Math.min(duration, 1200));

            BlockPos center = caster.getPosition();
            if (center == null) {
                SpellErrorHandler.logError("cast", "Could not get caster position", this);
                return false;
            }

            if (!world.isRemote) {
                try {
                    int blocksAffected = 0;
                    int maxBlocks = 500;

                    for (int x = (int) -radius; x <= radius && blocksAffected < maxBlocks; x++) {
                        for (int y = -2; y <= 2 && blocksAffected < maxBlocks; y++) {
                            for (int z = (int) -radius; z <= radius && blocksAffected < maxBlocks; z++) {
                                BlockPos pos = center.add(x, y, z);
                                if (pos == null) continue;

                                double distance = center.getDistance(pos.getX(), pos.getY(), pos.getZ());
                                if (distance <= radius) {
                                    try {
                                        if (!world.isBlockLoaded(pos)) continue;

                                        IBlockState state = world.getBlockState(pos);
                                        if (state == null) continue;

                                        Block block = state.getBlock();
                                        if (block == null) continue;

                                        if (block == Blocks.GRASS) {
                                            world.setBlockState(pos, Blocks.DIRT.getDefaultState());
                                            blocksAffected++;
                                        } else if (block instanceof BlockBush || block instanceof BlockCrops ||
                                                block instanceof BlockLeaves || block instanceof BlockFlower) {
                                            world.setBlockToAir(pos);
                                            blocksAffected++;
                                        } else if (block == Blocks.FARMLAND) {
                                            world.setBlockState(pos, Blocks.DIRT.getDefaultState());
                                            blocksAffected++;
                                        }
                                    } catch (Exception e) {
                                        SpellErrorHandler.logWarning("cast", "Failed to process block at " + pos + ": " + e.getMessage(), this);
                                    }
                                }
                            }
                        }
                    }

                    try {
                        List<EntityLivingBase> entities = EntityUtils.getEntitiesWithinRadius(
                                radius, caster.posX, caster.posY, caster.posZ, world, EntityLivingBase.class
                        );

                        if (entities != null) {
                            int entitiesAffected = 0;
                            int maxEntities = 50;

                            for (EntityLivingBase entity : entities) {
                                if (entitiesAffected >= maxEntities) break;

                                if (entity != null && !entity.isDead && entity instanceof EntityAnimal) {
                                    try {
                                        entity.addPotionEffect(new PotionEffect(MobEffects.POISON, duration, 0));
                                        entitiesAffected++;
                                    } catch (Exception e) {
                                        SpellErrorHandler.logWarning("cast", "Failed to apply poison to entity: " + e.getMessage(), this);
                                    }
                                }
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to get entities in radius: " + e.getMessage(), this);
                    }

                    try {
                        world.playSound(null, caster.posX, caster.posY, caster.posZ,
                                SoundEvents.BLOCK_GRASS_BREAK, SoundCategory.PLAYERS, 1.0F, 0.5F);
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to play sound: " + e.getMessage(), this);
                    }
                } catch (Exception e) {
                    SpellErrorHandler.logError("cast", "Error in server-side processing: " + e.getMessage(), this, e);
                    return false;
                }
            }

            if (world.isRemote) {
                try {
                    int particleCount = Math.min(50, (int) (radius * 10));
                    for (int i = 0; i < particleCount; i++) {
                        try {
                            double x = caster.posX + (world.rand.nextDouble() - 0.5) * radius * 2;
                            double z = caster.posZ + (world.rand.nextDouble() - 0.5) * radius * 2;
                            double y = world.getHeight((int) x, (int) z) + 0.1;

                            if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                ParticleBuilder.create(ParticleBuilder.Type.LEAF)
                                        .pos(x, y, z)
                                        .vel(0, 0.05, 0)
                                        .clr(0.2f, 0.1f, 0.0f)
                                        .time(40)
                                        .spawn(world);
                            }
                        } catch (Exception e) {
                            break;
                        }
                    }
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to spawn particles: " + e.getMessage(), this);
                }
            }

            try {
                this.playSound(world, caster, ticksInUse, -1, modifiers);
            } catch (Exception e) {
                SpellErrorHandler.logWarning("cast", "Failed to play spell sound: " + e.getMessage(), this);
            }

            return true;
        });
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
