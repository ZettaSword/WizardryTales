package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import electroblob.wizardry.item.ItemWand;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.registry.WizardryItems;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import electroblob.wizardry.util.WandHelper;

import java.util.ArrayList;
import java.util.List;


/**
 * Wildfire Surge spell - Creates a cone-shaped burst of fireballs that spread out from the caster.
 * Fire, Advanced tier spell.
 */
public class WildfireSurge extends Spell {

    private static final float CONE_ANGLE = 60.0f;
    private static final int MAX_FIREBALLS = 8;

    public WildfireSurge() {
        super(WizardryTales.MODID, "wildfire_surge", SpellActions.POINT, false);
        this.addProperties(RANGE, DAMAGE);
        this.soundValues(1.2f, 0.9f, 0.3f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("WildfireSurge", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (!SpellErrorHandler.validatePlayer(caster, this)) {
                return false;
            }

            float damage = SpellErrorHandler.safeGetSpellProperty(this, Spell.DAMAGE, 6.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
            float range = SpellErrorHandler.safeGetSpellProperty(this, Spell.RANGE, 12.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, "range", 1.0f);
            damage = Math.max(3.0f, Math.min(damage, 20.0f));
            range = Math.max(6.0f, Math.min(range, 20.0f));

            try {
                Vec3d eyePos = caster.getPositionEyes(1.0f);
                Vec3d lookVec = caster.getLookVec();

                if (lookVec == null) {
                    SpellErrorHandler.logError("cast", "Could not get caster look vector", this);
                    return false;
                }

                int numFireballs = MAX_FIREBALLS;
                List<Vec3d> directions = new ArrayList<>(numFireballs);

                for (int i = 0; i < numFireballs; i++) {
                    try {
                        float fanPosition = i / (float) (numFireballs - 1) - 0.5F;
                        float spreadAngle = fanPosition * CONE_ANGLE * (float) Math.PI / 180.0F;
                        float yaw = caster.rotationYaw + spreadAngle * (180.0f / (float) Math.PI);
                        float pitch = caster.rotationPitch + ((i % 3) - 1) * 4.0F
                                + (world.rand.nextFloat() - 0.5f) * 4.0F;

                        float yawRad = yaw * (float) Math.PI / 180.0f;
                        float pitchRad = pitch * (float) Math.PI / 180.0f;

                        Vec3d direction = new Vec3d(
                                -MathHelper.sin(yawRad) * MathHelper.cos(pitchRad),
                                -MathHelper.sin(pitchRad),
                                MathHelper.cos(yawRad) * MathHelper.cos(pitchRad)
                        );

                        if (!Double.isFinite(direction.x) || !Double.isFinite(direction.y) || !Double.isFinite(direction.z)) {
                            continue;
                        }

                        if (!world.isRemote) directions.add(direction);

                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to process fireball " + i + ": " + e.getMessage(), this);
                    }
                }

                if (!world.isRemote) {
                    ItemStack castingItem = caster.getHeldItem(hand);
                    int cooldown = 0;
                    // The item normally assigns this after cast() returns. Set it
                    // here too so spell invocation paths using the same casting
                    // item cannot leave Wildfire Surge immediately reusable.
                    if (!caster.isCreative() && castingItem.getItem() instanceof ItemWand) {
                        float cooldownMultiplier = modifiers.get(WizardryItems.cooldown_upgrade);
                        cooldown = Math.max(1, (int) (this.getCooldown() * cooldownMultiplier));
                        WandHelper.setCurrentCooldown(castingItem, cooldown);
                    }
                    if (!WildfireSurgeBurstManager.schedule(caster, directions, hand, cooldown,
                            castingItem.getItem())) return false;
                }

                if (world.isRemote) {
                    try {
                        for (int i = 0; i < 30; i++) {
                            try {
                                double angle = world.rand.nextDouble() * Math.PI * 2.0;
                                double distance = world.rand.nextDouble() * 2.0;
                                double height = world.rand.nextDouble() * 1.5;

                                double x = caster.posX + Math.cos(angle) * distance;
                                double y = caster.posY + height;
                                double z = caster.posZ + Math.sin(angle) * distance;

                                if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                    ParticleBuilder.create(Type.MAGIC_FIRE)
                                            .pos(x, y, z)
                                            .vel((world.rand.nextDouble() - 0.5) * 0.3,
                                                    world.rand.nextDouble() * 0.4,
                                                    (world.rand.nextDouble() - 0.5) * 0.3)
                                            .time(40)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to spawn surge particles: " + e.getMessage(), this);
                    }
                }

                if (world.isRemote) {
                    try {
                        for (int i = 0; i < 15; i++) {
                            try {
                                float spreadAngle = (world.rand.nextFloat() - 0.5f) * CONE_ANGLE * (float) Math.PI / 180.0f;
                                float distance = 2.0f + world.rand.nextFloat() * (range - 2.0f);

                                float yaw = caster.rotationYaw + spreadAngle * (180.0f / (float) Math.PI);
                                float pitch = caster.rotationPitch + (world.rand.nextFloat() - 0.5f) * 30.0f;

                                float yawRad = yaw * (float) Math.PI / 180.0f;
                                float pitchRad = pitch * (float) Math.PI / 180.0f;

                                Vec3d particleDir = new Vec3d(
                                        -MathHelper.sin(yawRad) * MathHelper.cos(pitchRad),
                                        -MathHelper.sin(pitchRad),
                                        MathHelper.cos(yawRad) * MathHelper.cos(pitchRad)
                                );

                                Vec3d particlePos = eyePos.add(particleDir.scale(distance));

                                if (Double.isFinite(particlePos.x) && Double.isFinite(particlePos.y) && Double.isFinite(particlePos.z)) {
                                    ParticleBuilder.create(Type.MAGIC_FIRE)
                                            .pos(particlePos.x, particlePos.y, particlePos.z)
                                            .vel(0, 0, 0)
                                            .time(30)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to spawn cone particles: " + e.getMessage(), this);
                    }
                }

                try {
                    world.playSound(null, caster.posX, caster.posY, caster.posZ,
                            SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 1.0F, 1.2F);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play explosion sound: " + e.getMessage(), this);
                }

                try {
                    this.playSound(world, caster, ticksInUse, -1, modifiers);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play spell sound: " + e.getMessage(), this);
                }

                // Projectiles are spawned server-side, but both cast sides must
                // report success so the casting item completes its normal flow.
                return true;

            } catch (Exception e) {
                SpellErrorHandler.logError("cast", "Error in wildfire surge execution: " + e.getMessage(), this, e);
                return false;
            }
        });
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
