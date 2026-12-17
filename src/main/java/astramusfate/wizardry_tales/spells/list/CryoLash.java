package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.constants.SpellType;
import electroblob.wizardry.constants.Tier;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.EntityUtils;
import electroblob.wizardry.util.MagicDamage;
import electroblob.wizardry.util.MagicDamage.DamageType;
import electroblob.wizardry.registry.WizardryPotions;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Cryo Lash spell - Creates a frost whip in an arc that slows enemies and freezes water.
 * Ice, Advanced tier spell.
 */
public class CryoLash extends Spell {

    private static final float ARC_ANGLE = 120.0f;
    private static final float WHIP_LENGTH = 8.0f;

    public CryoLash() {
        super(WizardryTales.MODID, "cryo_lash", SpellActions.POINT, false);
        this.addProperties(DAMAGE, RANGE, EFFECT_DURATION, EFFECT_STRENGTH);
        this.soundValues(1.0f, 1.2f, 0.3f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("CryoLash", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (!SpellErrorHandler.validatePlayer(caster, this)) {
                return false;
            }

            float damage = SpellErrorHandler.safeGetSpellProperty(this, Spell.DAMAGE, 6.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
            float range = SpellErrorHandler.safeGetSpellProperty(this, Spell.RANGE, 8.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
            int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, Spell.EFFECT_DURATION, 100.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, "duration", 1.0f));
            float strength = SpellErrorHandler.safeGetSpellProperty(this, Spell.EFFECT_STRENGTH, 1.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);

            damage = Math.max(2.0f, Math.min(damage, 20.0f));
            range = Math.max(4.0f, Math.min(range, 15.0f));
            duration = Math.max(40, Math.min(duration, 600));
            strength = Math.max(0.5f, Math.min(strength, 3.0f));

            Vec3d lookVec = caster.getLookVec();
            if (lookVec == null) {
                SpellErrorHandler.logError("cast", "Could not get caster look vector", this);
                return false;
            }

            Vec3d eyePos = caster.getPositionEyes(1.0f);
            if (eyePos == null) {
                SpellErrorHandler.logError("cast", "Could not get caster eye position", this);
                return false;
            }

            try {
                int arcSegments = Math.min(24, (int) (range * 2));
                float angleStep = ARC_ANGLE / arcSegments;
                float startAngle = -ARC_ANGLE / 2.0f;

                int entitiesHit = 0;
                int blocksAffected = 0;
                int maxEntities = 30;
                int maxBlocks = 100;
                Set<UUID> hitEntities = new HashSet<>();

                for (int i = 0; i <= arcSegments && entitiesHit < maxEntities && blocksAffected < maxBlocks; i++) {
                    try {
                        float currentAngle = startAngle + (angleStep * i);

                        if (!Float.isFinite(currentAngle)) continue;

                        double yaw = Math.toRadians(caster.rotationYaw + currentAngle);
                        double pitch = Math.toRadians(caster.rotationPitch);

                        if (!Double.isFinite(yaw) || !Double.isFinite(pitch)) continue;

                        Vec3d segmentDirection = new Vec3d(
                                -Math.sin(yaw) * Math.cos(pitch),
                                -Math.sin(pitch),
                                Math.cos(yaw) * Math.cos(pitch)
                        );

                        if (!Double.isFinite(segmentDirection.x) ||
                                !Double.isFinite(segmentDirection.y) ||
                                !Double.isFinite(segmentDirection.z)) continue;

                        for (float distance = 1.0f; distance <= range; distance += 0.5f) {
                            try {
                                Vec3d segmentPos = eyePos.add(segmentDirection.scale(distance));

                                if (!Double.isFinite(segmentPos.x) ||
                                        !Double.isFinite(segmentPos.y) ||
                                        !Double.isFinite(segmentPos.z)) continue;

                                BlockPos blockPos = new BlockPos(segmentPos);

                                if (blocksAffected < maxBlocks && world.isBlockLoaded(blockPos)) {
                                    try {
                                        IBlockState state = world.getBlockState(blockPos);
                                        if (state != null && state.getBlock() != null) {
                                            Block block = state.getBlock();

                                            if (block == Blocks.WATER || block == Blocks.FLOWING_WATER) {
                                                if (!world.isRemote) {
                                                    world.setBlockState(blockPos, Blocks.ICE.getDefaultState());
                                                    blocksAffected++;
                                                }
                                            }
                                        }
                                    } catch (Exception e) {
                                    }
                                }

                                if (entitiesHit < maxEntities) {
                                    try {
                                        List<EntityLivingBase> entities = EntityUtils.getEntitiesWithinRadius(
                                                1.0, segmentPos.x, segmentPos.y, segmentPos.z, world, EntityLivingBase.class
                                        );

                                        if (entities != null) {
                                            for (EntityLivingBase entity : entities) {
                                                if (entitiesHit >= maxEntities) break;

                                                try {
                                                    if (entity == null || entity.isDead || entity == caster || world.isRemote
                                                            || !hitEntities.add(entity.getUniqueID())) continue;

                                                    entity.attackEntityFrom(MagicDamage.causeDirectMagicDamage(caster, DamageType.FROST), damage);

                                                    if (!MagicDamage.isEntityImmune(DamageType.FROST, entity)) {
                                                        entity.addPotionEffect(new PotionEffect(WizardryPotions.frost, duration, 0, false, false));
                                                    }

                                                    int slowAmplifier = Math.max(0, Math.min((int) strength, 3));
                                                    entity.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, duration, slowAmplifier, false, false));

                                                    entitiesHit++;
                                                } catch (Exception e) {
                                                    SpellErrorHandler.logWarning("cast", "Failed to damage entity: " + e.getMessage(), this);
                                                }
                                            }
                                        }
                                    } catch (Exception e) {
                                    }
                                }

                                if (world.isRemote && world.rand.nextFloat() < 0.7f) {
                                    try {
                                        double offsetX = (world.rand.nextDouble() - 0.5) * 0.5;
                                        double offsetY = (world.rand.nextDouble() - 0.5) * 0.5;
                                        double offsetZ = (world.rand.nextDouble() - 0.5) * 0.5;

                                        double x = segmentPos.x + offsetX;
                                        double y = segmentPos.y + offsetY;
                                        double z = segmentPos.z + offsetZ;

                                        if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                            ParticleBuilder.create(Type.SPARKLE)
                                                    .pos(x, y, z)
                                                    .vel(segmentDirection.x * 0.1, segmentDirection.y * 0.1, segmentDirection.z * 0.1)
                                                    .clr(0.6f, 0.9f, 1.0f)
                                                    .time(30)
                                                    .spawn(world);
                                        }
                                    } catch (Exception e) {
                                    }
                                }

                            } catch (Exception e) {
                                continue;
                            }
                        }

                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to process arc segment " + i + ": " + e.getMessage(), this);
                    }
                }

                try {
                    world.playSound(null, caster.posX, caster.posY, caster.posZ,
                            SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1.2F, 0.8F);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play ice sound: " + e.getMessage(), this);
                }

                if (world.isRemote) {
                    try {
                        int extraParticles = Math.min(20, (int) (range * 2));
                        for (int i = 0; i < extraParticles; i++) {
                            try {
                                double angle = (i * Math.PI * 2) / extraParticles;
                                double radius = 1.0 + world.rand.nextDouble() * 0.5;

                                double x = caster.posX + Math.cos(angle) * radius;
                                double z = caster.posZ + Math.sin(angle) * radius;
                                double y = caster.posY + world.rand.nextDouble() * 2.0;

                                if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                    ParticleBuilder.create(Type.SPARKLE)
                                            .pos(x, y, z)
                                            .vel(lookVec.x * 0.2, 0.05, lookVec.z * 0.2)
                                            .clr(0.7f, 0.95f, 1.0f)
                                            .time(40)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to spawn extra visual effects: " + e.getMessage(), this);
                    }
                }

                try {
                    this.playSound(world, caster, ticksInUse, -1, modifiers);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play spell sound: " + e.getMessage(), this);
                }

                // This spell has no projectile entity. The client pass only draws the
                // lash, so hit counters are populated on the server only. Return success
                // on both sides or Wizardry cancels the cast before the server can apply it.
                return true;

            } catch (Exception e) {
                SpellErrorHandler.logError("cast", "Error in cryo lash execution: " + e.getMessage(), this, e);
                return false;
            }
        });
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
