package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.registry.TalesItems;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.AllyDesignationSystem;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/**
 * Ravine spell - Creates gaps and chasms in a straight line
 * Earth, Master tier spell.
 */
public class Ravine extends Spell {

    public static final String RAVINE_LENGTH = "ravine_length";
    public static final String RAVINE_DEPTH = "ravine_depth";
    public static final String RAVINE_WIDTH = "ravine_width";

    public Ravine() {
        super(WizardryTales.MODID, "ravine", SpellActions.POINT, false);
        this.addProperties(RAVINE_LENGTH, RAVINE_DEPTH, RAVINE_WIDTH, DAMAGE);
        this.soundValues(1.2f, 0.8f, 0.3f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("Ravine", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (!SpellErrorHandler.validatePlayer(caster, this)) {
                return false;
            }

            float lengthProperty = SpellErrorHandler.safeGetSpellProperty(this, RAVINE_LENGTH, 15.0f);
            float depthProperty = SpellErrorHandler.safeGetSpellProperty(this, RAVINE_DEPTH, 8.0f);
            float widthProperty = SpellErrorHandler.safeGetSpellProperty(this, RAVINE_WIDTH, 3.0f);
            float damageProperty = SpellErrorHandler.safeGetSpellProperty(this, Spell.DAMAGE, 10.0f);
            float potencyModifier = SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);

            int length = Math.max(5, Math.min((int) (lengthProperty * potencyModifier), 50));
            int depth = Math.max(3, Math.min((int) (depthProperty * potencyModifier), 20));
            int width = Math.max(1, Math.min((int) (widthProperty * potencyModifier), 8));
            float damage = Math.max(5.0f, Math.min(damageProperty * potencyModifier, 30.0f));

            Vec3d lookVec = caster.getLookVec();
            if (lookVec == null) {
                SpellErrorHandler.logError("cast", "Could not get caster look vector", this);
                return false;
            }

            BlockPos startPos = caster.getPosition();
            int blocksDestroyed = 0;
            int maxBlocks = 2000;

            try {
                for (int i = 1; i <= length && blocksDestroyed < maxBlocks; i++) {
                    double x = startPos.getX() + lookVec.x * i;
                    double z = startPos.getZ() + lookVec.z * i;

                    if (!Double.isFinite(x) || !Double.isFinite(z)) continue;

                    BlockPos centerPos = new BlockPos(x, startPos.getY(), z);

                    for (int w = -width / 2; w <= width / 2 && blocksDestroyed < maxBlocks; w++) {
                        double perpX = -lookVec.z * w;
                        double perpZ = lookVec.x * w;

                        double blockX = centerPos.getX() + perpX;
                        double blockZ = centerPos.getZ() + perpZ;

                        if (!Double.isFinite(blockX) || !Double.isFinite(blockZ)) continue;

                        for (int d = 0; d < depth && blocksDestroyed < maxBlocks; d++) {
                            BlockPos pos = new BlockPos(blockX, centerPos.getY() - d, blockZ);

                            try {
                                if (!world.isBlockLoaded(pos)) continue;

                                IBlockState state = world.getBlockState(pos);
                                if (state == null) continue;

                                Block block = state.getBlock();
                                if (block == null) continue;

                                if (block.getBlockHardness(state, world, pos) < 0) continue;

                                if (state.getMaterial() == Material.WATER || state.getMaterial() == Material.LAVA)
                                    continue;

                                if (!world.isRemote) {
                                    if (world.setBlockToAir(pos)) {
                                        blocksDestroyed++;

                                        if (world.rand.nextFloat() < 0.3f) {
                                            try {
                                                double particleX = pos.getX() + 0.5 + (world.rand.nextDouble() - 0.5);
                                                double particleY = pos.getY() + 0.5;
                                                double particleZ = pos.getZ() + 0.5 + (world.rand.nextDouble() - 0.5);

                                                if (Double.isFinite(particleX) && Double.isFinite(particleY) && Double.isFinite(particleZ)) {
                                                    world.spawnParticle(EnumParticleTypes.BLOCK_CRACK,
                                                            particleX, particleY, particleZ,
                                                            0.0, -0.3, 0.0,
                                                            Block.getStateId(state));
                                                }
                                            } catch (Exception e) {
                                            }
                                        }
                                    }
                                }

                            } catch (Exception e) {
                                SpellErrorHandler.logWarning("cast", "Failed to process block at " + pos + ": " + e.getMessage(), this);
                            }
                        }
                    }
                }

                if (!world.isRemote) {
                    try {
                        double endX = startPos.getX() + lookVec.x * length;
                        double endZ = startPos.getZ() + lookVec.z * length;
                        AxisAlignedBB damageArea = new AxisAlignedBB(
                                Math.min(startPos.getX(), endX) - width, startPos.getY() - depth,
                                Math.min(startPos.getZ(), endZ) - width,
                                Math.max(startPos.getX(), endX) + width, startPos.getY() + 2,
                                Math.max(startPos.getZ(), endZ) + width
                        );

                        List<EntityLivingBase> entities = world.getEntitiesWithinAABB(EntityLivingBase.class, damageArea);
                        if (entities != null) {
                            int entitiesDamaged = 0;
                            int maxEntities = 50;

                            for (EntityLivingBase entity : entities) {
                                if (entitiesDamaged >= maxEntities) break;

                                try {
                                    if (entity == null || entity.isDead || entity == caster) continue;

                                    if (AllyDesignationSystem.isValidTarget(caster, entity)) {
                                        entity.attackEntityFrom(DamageSource.MAGIC, damage);
                                        entitiesDamaged++;
                                    }
                                } catch (Exception e) {
                                    SpellErrorHandler.logWarning("cast", "Failed to damage entity: " + e.getMessage(), this);
                                }
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to damage entities in ravine: " + e.getMessage(), this);
                    }
                }

                try {
                    world.playSound(null, caster.posX, caster.posY, caster.posZ,
                            SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 2.0F, 0.5F);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play earthquake sound: " + e.getMessage(), this);
                }

                if (world.isRemote) {
                    try {
                        int particleCount = Math.min(100, blocksDestroyed / 5);
                        for (int i = 0; i < particleCount; i++) {
                            try {
                                double particleX = startPos.getX() + lookVec.x * world.rand.nextInt(length) + (world.rand.nextDouble() - 0.5) * width * 2;
                                double particleZ = startPos.getZ() + lookVec.z * world.rand.nextInt(length) + (world.rand.nextDouble() - 0.5) * width * 2;
                                double particleY = startPos.getY() + world.rand.nextDouble() * 2.0;

                                if (Double.isFinite(particleX) && Double.isFinite(particleY) && Double.isFinite(particleZ)) {
                                    ParticleBuilder.create(Type.SPARK)
                                            .pos(particleX, particleY, particleZ)
                                            .vel((world.rand.nextDouble() - 0.5) * 0.2, world.rand.nextDouble() * 0.3, (world.rand.nextDouble() - 0.5) * 0.2)
                                            .clr(0.6f, 0.4f, 0.2f)
                                            .time(60)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to spawn earthquake particles: " + e.getMessage(), this);
                    }
                }

                try {
                    this.playSound(world, caster, ticksInUse, -1, modifiers);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play spell sound: " + e.getMessage(), this);
                }

                return blocksDestroyed > 0;

            } catch (Exception e) {
                SpellErrorHandler.logError("cast", "Error in ravine spell execution: " + e.getMessage(), this, e);
                return false;
            }
        });
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
