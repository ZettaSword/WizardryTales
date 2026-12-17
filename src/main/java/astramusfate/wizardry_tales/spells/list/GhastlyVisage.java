package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import astramusfate.wizardry_tales.particle.TalesFx;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ghastly Visage spell - Creates a ghostly face that causes mobs to flee.
 * Now with enhanced particle effects using custom ghost face texture.
 * Necromancy, Advanced tier spell.
 */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public class GhastlyVisage extends Spell {

    private static final Map<UUID, FleeingEntityData> fleeingEntities = new HashMap<>();

    private static class FleeingEntityData {
        public final UUID casterUUID;
        public final long effectEndTime;
        public final float fleeSpeed;
        public final double radius;

        public FleeingEntityData(UUID casterUUID, long effectEndTime, float fleeSpeed, double radius) {
            this.casterUUID = casterUUID;
            this.effectEndTime = effectEndTime;
            this.fleeSpeed = fleeSpeed;
            this.radius = radius;
        }
    }

    public GhastlyVisage() {
        super(WizardryTales.MODID, "ghastly_visage", SpellActions.SUMMON, false);
        this.addProperties(EFFECT_RADIUS, DURATION, EFFECT_DURATION, EFFECT_STRENGTH);
        this.soundValues(1.5f, 0.6f, 0.4f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("GhastlyVisage", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (!SpellErrorHandler.validatePlayer(caster, this)) {
                return false;
            }

            double radius = SpellErrorHandler.safeGetSpellProperty(this, Spell.EFFECT_RADIUS, 12.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
            int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, Spell.DURATION, 200.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, "duration", 1.0f));
            float strength = SpellErrorHandler.safeGetSpellProperty(this, Spell.EFFECT_STRENGTH, 1.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);

            radius = Math.max(5.0, Math.min(radius, 25.0));
            duration = Math.max(60, Math.min(duration, 1200));
            strength = Math.max(0.5f, Math.min(strength, 3.0f));

            try {
                if (world.isRemote) {
                    createGhastlyVisageEffect(world, caster, radius, duration, strength);
                }

                AxisAlignedBB searchArea = caster.getEntityBoundingBox().grow(radius);
                List<EntityLivingBase> entities = world.getEntitiesWithinAABB(EntityLivingBase.class, searchArea);

                if (entities.isEmpty()) {
                    return true;
                }

                int entitiesAffected = 0;
                int maxEntities = 50;
                long effectEndTime = world.getTotalWorldTime() + duration;

                for (EntityLivingBase entity : entities) {
                    if (entitiesAffected >= maxEntities) break;

                    try {
                        if (entity == null || entity.isDead || entity == caster) continue;

                        if (world.isRemote) {
                            createFearParticlesAroundEntity(world, entity, strength);
                            continue;
                        }

                        if (!(entity instanceof EntityMob || entity instanceof EntityCreature)) continue;

                        double distance = caster.getDistance(entity);
                        if (distance > radius) continue;

                        UUID entityId = entity.getUniqueID();

                        try {
                            EntityLiving livingEntity = (EntityLiving) entity;

                            float fleeSpeed = 1.4f + strength * 0.3f;

                            synchronized (fleeingEntities) {
                                fleeingEntities.put(entityId, new FleeingEntityData(
                                        caster.getUniqueID(), effectEndTime, fleeSpeed, radius));
                            }

                            livingEntity.setAttackTarget(null);
                            livingEntity.setRevengeTarget(null);

                            forceEntityToFlee(livingEntity, caster, fleeSpeed);

                            entitiesAffected++;
                        } catch (Exception e) {
                            SpellErrorHandler.logWarning("cast", "Failed to apply AI modifications to entity: " + e.getMessage(), this);
                        }

                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to process entity for fear effect: " + e.getMessage(), this);
                    }
                }

                if (!world.isRemote) {
                    world.playSound(null, caster.getPosition(), SoundEvents.ENTITY_GHAST_AMBIENT, SoundCategory.PLAYERS,
                            1.0f + strength * 0.5f, 0.5f + world.rand.nextFloat() * 0.3f);
                }

                return true;

            } catch (Exception e) {
                SpellErrorHandler.logError("cast", "Critical error in ghastly visage casting: " + e.getMessage(), this);
                return false;
            }
        });
    }

    private void createGhastlyVisageEffect(World world, EntityPlayer caster, double radius, int duration, float strength) {
        try {
            Vec3d eyePos = caster.getPositionEyes(1.0f);

            int numFaces = Math.min(3 + (int) (strength), 5);

            for (int face = 0; face < numFaces; face++) {
                double angle = (face * Math.PI * 2.0) / numFaces;
                double faceDistance = 2.0 + world.rand.nextDouble() * 2.0;
                double height = 1.5 + world.rand.nextDouble() * 2.0;

                double x = eyePos.x + Math.cos(angle) * faceDistance;
                double y = eyePos.y + height;
                double z = eyePos.z + Math.sin(angle) * faceDistance;

                double motionX = (world.rand.nextDouble() - 0.5) * 0.02;
                double motionY = 0.01 + world.rand.nextDouble() * 0.02;
                double motionZ = (world.rand.nextDouble() - 0.5) * 0.02;

                float scale = 3.0f + strength * 2.0f + world.rand.nextFloat() * 2.0f;
                int maxAge = (int) (duration * 0.8f + world.rand.nextInt(duration / 2));

                TalesFx.spawnGhostFace(world, x, y, z, motionX, motionY, motionZ, scale, maxAge);
            }

            createDarkAuraEffect(world, caster, radius, strength);

            createAtmosphericEffects(world, eyePos, radius, strength);

        } catch (Exception e) {
            SpellErrorHandler.logWarning("createGhastlyVisageEffect", "Failed to create ghastly visage effect: " + e.getMessage(), this);
        }
    }

    /**
     * Creates a dense dark aura around the caster
     */
    private void createDarkAuraEffect(World world, EntityPlayer caster, double radius, float strength) {
        try {
            Vec3d pos = caster.getPositionVector();
            int particleCount = (int) (radius * 8 + strength * 20);

            for (int i = 0; i < particleCount; i++) {
                double theta = world.rand.nextDouble() * Math.PI * 2;
                double phi = world.rand.nextDouble() * Math.PI;
                double r = world.rand.nextDouble() * radius;

                double x = pos.x + r * Math.sin(phi) * Math.cos(theta);
                double y = pos.y + r * Math.cos(phi) + caster.height * 0.5;
                double z = pos.z + r * Math.sin(phi) * Math.sin(theta);

                double motionX = (pos.x - x) * 0.05 + (world.rand.nextDouble() - 0.5) * 0.02;
                double motionY = (world.rand.nextDouble() - 0.5) * 0.03;
                double motionZ = (pos.z - z) * 0.05 + (world.rand.nextDouble() - 0.5) * 0.02;

                float alpha = 0.6f + strength * 0.2f + world.rand.nextFloat() * 0.3f;

                TalesFx.spawnDarkAura(world, x, y, z, motionX, motionY, motionZ, alpha);
            }
        } catch (Exception e) {
            SpellErrorHandler.logWarning("createDarkAuraEffect", "Failed to create dark aura effect: " + e.getMessage(), this);
        }
    }

    /**
     * Creates additional atmospheric effects using standard particles
     */
    private void createAtmosphericEffects(World world, Vec3d centerPos, double radius, float strength) {
        try {
            int atmosphericCount = (int) (radius * 3 + strength * 10);

            for (int i = 0; i < atmosphericCount; i++) {
                double angle = world.rand.nextDouble() * Math.PI * 2;
                double distance = world.rand.nextDouble() * radius;
                double height = world.rand.nextDouble() * 3.0;

                double x = centerPos.x + Math.cos(angle) * distance;
                double y = centerPos.y + height;
                double z = centerPos.z + Math.sin(angle) * distance;

                ParticleBuilder.create(Type.DARK_MAGIC)
                        .pos(x, y, z)
                        .vel((world.rand.nextDouble() - 0.5) * 0.05,
                                world.rand.nextDouble() * 0.02,
                                (world.rand.nextDouble() - 0.5) * 0.05)
                        .clr(0.05f, 0.0f, 0.1f)
                        .time(80 + world.rand.nextInt(40))
                        .spawn(world);

                if (world.rand.nextFloat() < 0.5f) {
                    ParticleBuilder.create(Type.DARK_MAGIC)
                            .pos(x, y, z)
                            .vel((world.rand.nextDouble() - 0.5) * 0.03,
                                    0.01 + world.rand.nextDouble() * 0.02,
                                    (world.rand.nextDouble() - 0.5) * 0.03)
                            .clr(0.1f, 0.05f, 0.15f)
                            .time(100 + world.rand.nextInt(60))
                            .spawn(world);
                }
            }
        } catch (Exception e) {
            SpellErrorHandler.logWarning("createAtmosphericEffects", "Failed to create atmospheric effects: " + e.getMessage(), this);
        }
    }

    /**
     * Creates enhanced fear particles around affected entities
     */
    private void createFearParticlesAroundEntity(World world, EntityLivingBase entity, float strength) {
        try {
            int particleCount = (int) (8 + strength * 4);

            for (int i = 0; i < particleCount; i++) {
                double angle = (i * Math.PI * 2) / particleCount + world.rand.nextDouble() * 0.5;
                double particleRadius = 1.2 + world.rand.nextDouble() * 0.8;

                double x = entity.posX + Math.cos(angle) * particleRadius;
                double z = entity.posZ + Math.sin(angle) * particleRadius;
                double y = entity.posY + world.rand.nextDouble() * entity.height + 0.3;

                if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                    double motionX = (entity.posX - x) * 0.08;
                    double motionY = 0.03 + world.rand.nextDouble() * 0.02;
                    double motionZ = (entity.posZ - z) * 0.08;

                    float alpha = 0.5f + strength * 0.3f;

                    TalesFx.spawnDarkAura(world, x, y, z, motionX, motionY, motionZ, alpha);

                    if (world.rand.nextFloat() < 0.3f) {
                        ParticleBuilder.create(Type.DARK_MAGIC)
                                .pos(x, y, z)
                                .vel(motionX, motionY, motionZ)
                                .clr(0.02f, 0.0f, 0.05f)
                                .time(60)
                                .spawn(world);
                    }
                }
            }
        } catch (Exception e) {
            SpellErrorHandler.logWarning("createFearParticlesAroundEntity", "Failed to create fear particles: " + e.getMessage(), this);
        }
    }

    private void forceEntityToFlee(EntityLiving entity, EntityPlayer caster, double speed) {
        try {
            double deltaX = entity.posX - caster.posX;
            double deltaZ = entity.posZ - caster.posZ;
            double distance = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);

            if (distance > 0.1) {
                double fleeX = (deltaX / distance) * 3.0;
                double fleeZ = (deltaZ / distance) * 3.0;

                BlockPos fleePos = new BlockPos(entity.posX + fleeX, entity.posY, entity.posZ + fleeZ);

                World world = entity.world;
                if (world.isBlockLoaded(fleePos)) {
                    while (fleePos.getY() > 0 && world.isAirBlock(fleePos.down())) {
                        fleePos = fleePos.down();
                    }

                    if (world.isAirBlock(fleePos) && world.isAirBlock(fleePos.up())) {
                        PathNavigate navigator = entity.getNavigator();
                        if (navigator != null) {
                            navigator.clearPath();
                            navigator.tryMoveToXYZ(fleePos.getX() + 0.5, fleePos.getY(), fleePos.getZ() + 0.5, speed);
                        }
                    }
                }

                entity.motionX += (deltaX / distance) * 0.3;
                entity.motionZ += (deltaZ / distance) * 0.3;
                entity.velocityChanged = true;
            }
        } catch (Exception e) {
            SpellErrorHandler.logWarning("forceEntityToFlee", "Failed to force entity flee: " + e.getMessage(), this);
        }
    }

    private static void forceEntityToFleeStatic(EntityLiving entity, EntityPlayer caster, double speed) {
        try {
            double deltaX = entity.posX - caster.posX;
            double deltaZ = entity.posZ - caster.posZ;
            double distance = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);

            if (distance > 0.1) {
                double fleeX = (deltaX / distance) * 4.0;
                double fleeZ = (deltaZ / distance) * 4.0;

                BlockPos fleePos = new BlockPos(entity.posX + fleeX, entity.posY, entity.posZ + fleeZ);

                World world = entity.world;
                if (world.isBlockLoaded(fleePos)) {
                    while (fleePos.getY() > 0 && world.isAirBlock(fleePos.down())) {
                        fleePos = fleePos.down();
                    }

                    if (world.isAirBlock(fleePos) && world.isAirBlock(fleePos.up())) {
                        PathNavigate navigator = entity.getNavigator();
                        if (navigator != null) {
                            navigator.clearPath();
                            navigator.tryMoveToXYZ(fleePos.getX() + 0.5, fleePos.getY(), fleePos.getZ() + 0.5, speed);
                        }
                    }
                }

                entity.motionX += (deltaX / distance) * 0.2;
                entity.motionZ += (deltaZ / distance) * 0.2;
                entity.velocityChanged = true;
            }
        } catch (Exception e) {
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        World world = event.world;
        if (event.phase != TickEvent.Phase.END || world.isRemote || world.getTotalWorldTime() % 10 != 0) return;

        synchronized (fleeingEntities) {
            Iterator<Map.Entry<UUID, FleeingEntityData>> iterator = fleeingEntities.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, FleeingEntityData> entry = iterator.next();
                FleeingEntityData data = entry.getValue();
                if (world.getTotalWorldTime() >= data.effectEndTime) {
                    iterator.remove();
                    continue;
                }

                EntityPlayer caster = world.getPlayerEntityByUUID(data.casterUUID);
                if (caster == null) continue;

                EntityLiving target = null;
                for (Entity loaded : world.loadedEntityList) {
                    if (entry.getKey().equals(loaded.getUniqueID()) && loaded instanceof EntityLiving) {
                        target = (EntityLiving) loaded;
                        break;
                    }
                }
                if (target == null || target.isDead) {
                    iterator.remove();
                    continue;
                }

                if (target.getDistance(caster) <= data.radius * 1.2) {
                    if (target.getAttackTarget() == caster) target.setAttackTarget(null);
                    if (target.getRevengeTarget() == caster) target.setRevengeTarget(null);
                    forceEntityToFleeStatic(target, caster, data.fleeSpeed);
                }
            }
        }
    }

    @Override
    public boolean applicableForItem(Item item) {
        return astramusfate.wizardry_tales.spells.SpellItemCompatibility.isItemApplicable(item);
    }

}

