package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityVex;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.List;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Frozen Echo spell - creates an ice clone decoy that lasts for a short duration.
 * Ice, Apprentice tier spell.
 */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public class FrozenEcho extends Spell {

    private static final Map<UUID, EchoData> ACTIVE_ECHOES = new HashMap<>();

    private static final class EchoData {
        private final UUID casterId;
        private final double radius;
        private final long expiresAt;

        private EchoData(UUID casterId, double radius, long expiresAt) {
            this.casterId = casterId;
            this.radius = radius;
            this.expiresAt = expiresAt;
        }
    }

    public FrozenEcho() {
        super(WizardryTales.MODID, "frozen_echo", SpellActions.SUMMON, false);
        this.addProperties(DURATION, EFFECT_RADIUS);
        this.soundValues(1.0f, 1.1f, 0.3f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("FrozenEcho", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (!SpellErrorHandler.validatePlayer(caster, this)) {
                return false;
            }

            int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, Spell.DURATION, 120.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, "duration", 1.0f));
            double radius = SpellErrorHandler.safeGetSpellProperty(this, Spell.EFFECT_RADIUS, 8.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);

            duration = Math.max(60, Math.min(duration, 600));
            radius = Math.max(3.0, Math.min(radius, 15.0));

            try {
                Vec3d spawnPos = null;
                int attempts = 0;
                int maxAttempts = 20;

                while (spawnPos == null && attempts < maxAttempts) {
                    try {
                        double angle = world.rand.nextDouble() * Math.PI * 2;
                        double distance = radius * 0.5 + world.rand.nextDouble() * radius * 0.5;

                        if (!Double.isFinite(angle) || !Double.isFinite(distance)) {
                            attempts++;
                            continue;
                        }

                        double x = caster.posX + Math.cos(angle) * distance;
                        double z = caster.posZ + Math.sin(angle) * distance;

                        if (!Double.isFinite(x) || !Double.isFinite(z)) {
                            attempts++;
                            continue;
                        }

                        BlockPos pos = new BlockPos(x, caster.posY, z);

                        if (world.isBlockLoaded(pos) && world.isAirBlock(pos) && world.isAirBlock(pos.up())) {
                            spawnPos = new Vec3d(x, caster.posY, z);
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed spawn position attempt " + attempts + ": " + e.getMessage(), this);
                    }
                    attempts++;
                }

                if (spawnPos == null) {
                    spawnPos = caster.getPositionVector();
                }

                if (!world.isRemote) {
                    try {
                        EntityVex iceClone = new EntityVex(world);

                        iceClone.setPosition(spawnPos.x, spawnPos.y, spawnPos.z);
                        iceClone.setLimitedLife(duration);

                        try {
                            NBTTagCompound nbt = new NBTTagCompound();
                            nbt.setString("id", "minecraft:player");
                            nbt.setString("Name", caster.getName());
                            nbt.setString("UUID", caster.getUniqueID().toString());
                            iceClone.getEntityData().setTag("FrozenEchoSkin", nbt);

                            iceClone.setCustomNameTag(caster.getName() + "'s Ice Echo");
                            iceClone.setAlwaysRenderNameTag(true);
                        } catch (Exception e) {
                            SpellErrorHandler.logWarning("cast", "Failed to set clone appearance: " + e.getMessage(), this);
                        }

                        try {
                            iceClone.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(20.0);
                            iceClone.setHealth(20.0f);

                            iceClone.getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(0.0);

                            iceClone.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.1);

                            iceClone.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(0.0);
                        } catch (Exception e) {
                            SpellErrorHandler.logWarning("cast", "Failed to set clone attributes: " + e.getMessage(), this);
                        }

                        boolean spawned = world.spawnEntity(iceClone);
                        if (!spawned) {
                            SpellErrorHandler.logWarning("cast", "Failed to spawn ice clone in world", this);
                            return false;
                        }

                        synchronized (ACTIVE_ECHOES) {
                            ACTIVE_ECHOES.put(iceClone.getUniqueID(), new EchoData(caster.getUniqueID(), radius,
                                    world.getTotalWorldTime() + duration));
                        }

                        try {
                            iceClone.setAttackTarget(null);
                            iceClone.setRevengeTarget(null);

                            iceClone.setNoAI(false);

                            iceClone.getEntityData().setBoolean("FrozenEchoDecoy", true);
                            iceClone.getEntityData().setString("FrozenEchoCaster", caster.getUniqueID().toString());
                        } catch (Exception e) {
                            SpellErrorHandler.logWarning("cast", "Failed to configure clone AI: " + e.getMessage(), this);
                        }

                        try {
                            AxisAlignedBB box = new AxisAlignedBB(
                                    caster.posX - radius, caster.posY - 3, caster.posZ - radius,
                                    caster.posX + radius, caster.posY + 3, caster.posZ + radius
                            );

                            List<EntityLiving> mobs = world.getEntitiesWithinAABB(EntityLiving.class, box,
                                    entity -> entity instanceof IMob && entity != iceClone);

                            int mobsLured = 0;
                            for (EntityLiving mob : mobs) {
                                if (mob == null || mob.isDead || mob == iceClone) continue;
                                try {
                                    boolean shouldLure = false;

                                    if (mob.getAttackTarget() == caster || mob.getRevengeTarget() == caster) {
                                        shouldLure = true;
                                    } else if (mob.getDistance(caster) <= radius * 0.75) {
                                        shouldLure = true;
                                    }

                                    if (shouldLure) {
                                        mob.setAttackTarget(null);
                                        mob.setRevengeTarget(null);

                                        mob.setAttackTarget(iceClone);
                                        mob.setRevengeTarget(iceClone);

                                        mob.getNavigator().clearPath();
                                        mob.getNavigator().tryMoveToEntityLiving(iceClone, 1.2);

                                        mobsLured++;
                                    }
                                } catch (Exception inner) {
                                    SpellErrorHandler.logWarning("cast", "Failed to lure individual mob: " + inner.getMessage(), this);
                                }
                            }

                            if (mobsLured > 0) {
                                SpellErrorHandler.logWarning("cast", "Successfully lured " + mobsLured + " mobs to ice clone", this);
                            }

                        } catch (Exception e) {
                            SpellErrorHandler.logWarning("cast", "Failed to lure mobs: " + e.getMessage(), this);
                        }

                    } catch (Exception e) {
                        SpellErrorHandler.logError("cast", "Failed to create ice clone: " + e.getMessage(), this, e);
                        return false;
                    }
                }

                if (world.isRemote) {
                    spawnIceCloneParticles(world, spawnPos);
                }

                try {
                    world.playSound(null, spawnPos.x, spawnPos.y, spawnPos.z,
                            SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 0.8F, 1.5F);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play summoning sound: " + e.getMessage(), this);
                }

                try {
                    this.playSound(world, caster, ticksInUse, -1, modifiers);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play spell sound: " + e.getMessage(), this);
                }

                return true;

            } catch (Exception e) {
                SpellErrorHandler.logError("cast", "Error in frozen echo execution: " + e.getMessage(), this, e);
                return false;
            }
        });
    }

    private void spawnIceCloneParticles(World world, Vec3d pos) {
        try {
            for (int i = 0; i < 20; i++) {
                try {
                    double x = pos.x + (world.rand.nextDouble() - 0.5) * 2.0;
                    double y = pos.y + world.rand.nextDouble() * 2.0;
                    double z = pos.z + (world.rand.nextDouble() - 0.5) * 2.0;

                    ParticleBuilder.create(Type.SPARKLE)
                            .pos(x, y, z)
                            .vel(0, 0.05, 0)
                            .clr(0.7f, 0.9f, 1.0f)
                            .time(40)
                            .spawn(world);
                } catch (Exception e) {
                    break;
                }
            }
        } catch (Exception e) {
            SpellErrorHandler.logWarning("spawnIceCloneParticles", "Failed to spawn ice particles: " + e.getMessage(), this);
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        World world = event.world;
        if (event.phase != TickEvent.Phase.END || world.isRemote || world.getTotalWorldTime() % 10 != 0) return;

        synchronized (ACTIVE_ECHOES) {
            Iterator<Map.Entry<UUID, EchoData>> iterator = ACTIVE_ECHOES.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, EchoData> entry = iterator.next();
                EchoData data = entry.getValue();
                if (world.getTotalWorldTime() >= data.expiresAt) {
                    iterator.remove();
                    continue;
                }

                EntityVex echo = null;
                for (Entity loaded : world.loadedEntityList) {
                    if (entry.getKey().equals(loaded.getUniqueID()) && loaded instanceof EntityVex) {
                        echo = (EntityVex) loaded;
                        break;
                    }
                }
                EntityPlayer caster = world.getPlayerEntityByUUID(data.casterId);
                if (echo == null || echo.isDead || caster == null) {
                    if (echo == null || echo.isDead) iterator.remove();
                    continue;
                }

                final EntityVex echoEntity = echo;
                AxisAlignedBB area = echoEntity.getEntityBoundingBox().grow(data.radius, 3.0, data.radius);
                List<EntityLiving> mobs = world.getEntitiesWithinAABB(EntityLiving.class, area,
                        entity -> entity instanceof IMob && entity != echoEntity);
                for (EntityLiving mob : mobs) {
                    if (mob.isDead || mob.getDistance(echoEntity) > data.radius) continue;
                    if (mob.getDistance(echoEntity) <= mob.getDistance(caster) || mob.getAttackTarget() == caster) {
                        mob.setAttackTarget(echoEntity);
                        mob.setRevengeTarget(echoEntity);
                        mob.getNavigator().tryMoveToEntityLiving(echoEntity, 1.0);
                    }
                }
            }
        }
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
