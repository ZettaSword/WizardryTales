package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.SpellRay;
import electroblob.wizardry.util.MagicDamage;
import electroblob.wizardry.util.MagicDamage.DamageType;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.block.Block;
import net.minecraft.block.BlockTNT;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * Combustion Ray spell - Fires a long, narrow beam of fire that ignites enemies and blocks in a straight line.
 * Fire, Apprentice tier spell.
 */
public class CombustionRay extends SpellRay {

    public CombustionRay() {
        super(WizardryTales.MODID, "combustion_ray", SpellActions.POINT, true);
        this.addProperties(DAMAGE, BURN_DURATION, RANGE);
        this.soundValues(1.0f, 1.2f, 0.1f);
    }

    @Override
    protected void spawnParticle(World world, double x, double y, double z, double vx, double vy, double vz) {
        if (world.isRemote) {
            try {
                ParticleBuilder.create(Type.MAGIC_FIRE)
                        .pos(x, y, z)
                        .vel(vx * 0.1, vy * 0.1, vz * 0.1)
                        .time(15)
                        .spawn(world);

                if (world.rand.nextDouble() < 0.7) {
                    ParticleBuilder.create(Type.SPARKLE)
                            .pos(x + (world.rand.nextDouble() - 0.5) * 0.3,
                                    y + (world.rand.nextDouble() - 0.5) * 0.3,
                                    z + (world.rand.nextDouble() - 0.5) * 0.3)
                            .vel((world.rand.nextDouble() - 0.5) * 0.05,
                                    world.rand.nextDouble() * 0.02,
                                    (world.rand.nextDouble() - 0.5) * 0.05)
                            .clr(1.0f, 0.5f, 0.0f)
                            .time(12)
                            .spawn(world);
                }

                if (world.rand.nextDouble() < 0.06) {
                    world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL,
                            x + (world.rand.nextDouble() - 0.5) * 0.2,
                            y + (world.rand.nextDouble() - 0.5) * 0.2,
                            z + (world.rand.nextDouble() - 0.5) * 0.2,
                            0, 0.02, 0);
                }
            } catch (Exception e) {
                SpellErrorHandler.logWarning("spawnParticle", "Failed to spawn beam particles: " + e.getMessage(), this);
            }
        }
    }

    @Override
    protected boolean onEntityHit(World world, Entity target, Vec3d hit, @Nullable EntityLivingBase caster, Vec3d origin, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("CombustionRay", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (caster == null || target == null) {
                return false;
            }

            try {
                boolean success = false;

                if (target instanceof EntityLivingBase) {
                    EntityLivingBase livingTarget = (EntityLivingBase) target;

                    try {
                        float damage = SpellErrorHandler.safeGetSpellProperty(this, DAMAGE, 6.0f) *
                                SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
                        int burnDuration = (int) (SpellErrorHandler.safeGetSpellProperty(this, BURN_DURATION, 80.0f) *
                                SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f));

                        damage = Math.max(3.0f, Math.min(damage, 18.0f));
                        burnDuration = Math.max(20, Math.min(burnDuration, 300));

                        if (!world.isRemote) {
                            boolean damageDealt = livingTarget.attackEntityFrom(
                                    MagicDamage.causeDirectMagicDamage(caster, DamageType.FIRE), damage);

                            if (damageDealt) {
                                livingTarget.setFire(burnDuration / 20);
                                success = true;

                                world.playSound(null, livingTarget.posX, livingTarget.posY, livingTarget.posZ,
                                        SoundEvents.ITEM_FLINTANDSTEEL_USE, SoundCategory.PLAYERS, 1.0F, 1.3F);
                            }
                        } else {
                            success = true;
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("onEntityHit", "Failed to damage entity: " + e.getMessage(), this);
                    }
                }

                if (world.isRemote && hit != null) {
                    try {
                        for (int i = 0; i < 20; i++) {
                            try {
                                double offsetX = (world.rand.nextDouble() - 0.5) * 1.2;
                                double offsetY = (world.rand.nextDouble() - 0.5);
                                double offsetZ = (world.rand.nextDouble() - 0.5) * 1.2;

                                if (Double.isFinite(hit.x + offsetX) && Double.isFinite(hit.y + offsetY) && Double.isFinite(hit.z + offsetZ)) {
                                    ParticleBuilder.create(Type.MAGIC_FIRE)
                                            .pos(hit.x + offsetX, hit.y + offsetY, hit.z + offsetZ)
                                            .vel((world.rand.nextDouble() - 0.5) * 0.2,
                                                    world.rand.nextDouble() * 0.15,
                                                    (world.rand.nextDouble() - 0.5) * 0.2)
                                            .time(40)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }

                        for (int i = 0; i < 8; i++) {
                            try {
                                double offsetX = (world.rand.nextDouble() - 0.5) * 0.8;
                                double offsetY = (world.rand.nextDouble() - 0.5) * 0.8;
                                double offsetZ = (world.rand.nextDouble() - 0.5) * 0.8;

                                if (Double.isFinite(hit.x + offsetX) && Double.isFinite(hit.y + offsetY) && Double.isFinite(hit.z + offsetZ)) {
                                    ParticleBuilder.create(Type.SPARKLE)
                                            .pos(hit.x + offsetX, hit.y + offsetY, hit.z + offsetZ)
                                            .vel((world.rand.nextDouble() - 0.5) * 0.1,
                                                    world.rand.nextDouble() * 0.08,
                                                    (world.rand.nextDouble() - 0.5) * 0.1)
                                            .clr(1.0f, 0.3f, 0.0f)
                                            .time(25)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("onEntityHit", "Failed to spawn fire particles: " + e.getMessage(), this);
                    }
                }

                return success;

            } catch (Exception e) {
                SpellErrorHandler.logError("onEntityHit", "Error in combustion ray entity hit: " + e.getMessage(), this, e);
                return false;
            }
        });
    }

    @Override
    protected boolean onBlockHit(World world, BlockPos pos, EnumFacing side, Vec3d hit, @Nullable EntityLivingBase caster, Vec3d origin, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("CombustionRay", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (pos == null || !world.isBlockLoaded(pos)) {
                return false;
            }

            try {
                boolean success = false;

                if (!world.isRemote) {
                    try {
                        IBlockState state = world.getBlockState(pos);
                        Block block = state.getBlock();

                        if (block instanceof BlockTNT && caster != null) {
                            try {
                                ((BlockTNT) block).explode(world, pos, state, caster);
                                success = true;

                                world.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                                        SoundEvents.ITEM_FLINTANDSTEEL_USE, SoundCategory.BLOCKS, 1.0F, 0.9F);
                            } catch (Exception e) {
                                SpellErrorHandler.logWarning("onBlockHit", "Failed to explode TNT: " + e.getMessage(), this);
                            }
                        } else if (canIgniteBlock(world, pos, state)) {
                            try {
                                BlockPos firePos = pos.up();

                                if (world.isAirBlock(firePos)) {
                                    world.setBlockState(firePos, Blocks.FIRE.getDefaultState());
                                    success = true;
                                } else if (isFlammableBlock(state)) {
                                    world.setBlockState(pos, Blocks.FIRE.getDefaultState());
                                    success = true;
                                }

                                if (success) {
                                    world.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                                            SoundEvents.ITEM_FLINTANDSTEEL_USE, SoundCategory.BLOCKS, 0.8F, 1.1F);
                                }
                            } catch (Exception e) {
                                SpellErrorHandler.logWarning("onBlockHit", "Failed to set fire: " + e.getMessage(), this);
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("onBlockHit", "Failed to process block state: " + e.getMessage(), this);
                    }
                }

                if (world.isRemote && hit != null) {
                    try {
                        for (int i = 0; i < 25; i++) {
                            try {
                                double offsetX = (world.rand.nextDouble() - 0.5) * 1.8;
                                double offsetY = world.rand.nextDouble() * 1.2;
                                double offsetZ = (world.rand.nextDouble() - 0.5) * 1.8;

                                if (Double.isFinite(hit.x + offsetX) && Double.isFinite(hit.y + offsetY) && Double.isFinite(hit.z + offsetZ)) {
                                    ParticleBuilder.create(Type.MAGIC_FIRE)
                                            .pos(hit.x + offsetX, hit.y + offsetY, hit.z + offsetZ)
                                            .vel((world.rand.nextDouble() - 0.5) * 0.25,
                                                    world.rand.nextDouble() * 0.2,
                                                    (world.rand.nextDouble() - 0.5) * 0.25)
                                            .time(45)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }

                        for (int i = 0; i < 3; i++) {
                            try {
                                double offsetX = (world.rand.nextDouble() - 0.5) * 1.5;
                                double offsetY = world.rand.nextDouble();
                                double offsetZ = (world.rand.nextDouble() - 0.5) * 1.5;

                                if (Double.isFinite(hit.x + offsetX) && Double.isFinite(hit.y + offsetY) && Double.isFinite(hit.z + offsetZ)) {
                                    ParticleBuilder.create(Type.CLOUD)
                                            .pos(hit.x + offsetX, hit.y + offsetY, hit.z + offsetZ)
                                            .vel((world.rand.nextDouble() - 0.5) * 0.1,
                                                    world.rand.nextDouble() * 0.12,
                                                    (world.rand.nextDouble() - 0.5) * 0.1)
                                            .time(28)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("onBlockHit", "Failed to spawn block hit particles: " + e.getMessage(), this);
                    }
                }

                return success;

            } catch (Exception e) {
                SpellErrorHandler.logError("onBlockHit", "Error in combustion ray block hit: " + e.getMessage(), this, e);
                return false;
            }
        });
    }

    @Override
    protected boolean onMiss(World world, EntityLivingBase caster, Vec3d origin, Vec3d direction, int ticksInUse, SpellModifiers modifiers) {
        return false;
    }

    /**
     * Check if a block can be ignited by the combustion ray
     */
    private boolean canIgniteBlock(World world, BlockPos pos, IBlockState state) {
        try {
            Block block = state.getBlock();

            if (block instanceof BlockTNT) {
                return true;
            }

            if (state.isOpaqueCube() && world.isAirBlock(pos.up())) {
                return true;
            }

            return isFlammableBlock(state);

        } catch (Exception e) {
            SpellErrorHandler.logWarning("canIgniteBlock", "Error checking if block can be ignited: " + e.getMessage(), this);
            return false;
        }
    }

    /**
     * Check if a block is flammable
     */
    private boolean isFlammableBlock(IBlockState state) {
        try {
            Material material = state.getMaterial();
            return material == Material.WOOD ||
                    material == Material.LEAVES ||
                    material == Material.CLOTH ||
                    material == Material.VINE ||
                    material == Material.WEB ||
                    material == Material.PLANTS ||
                    material == Material.CARPET;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
