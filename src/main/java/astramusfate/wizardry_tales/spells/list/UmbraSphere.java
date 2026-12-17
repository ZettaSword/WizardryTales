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
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import electroblob.wizardry.registry.WizardryItems;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.IdentityHashMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Umbra Sphere spell - FIXED to actually reduce light levels instead of just applying blindness
 * From client requirements: "Creates a dome of darkness where light level is as low as possible"
 * Necromancy, Advanced, Utility
 */
@Mod.EventBusSubscriber
public class UmbraSphere extends Spell {

    private static final Set<ActiveSphere> activeSpheres = new HashSet<>();
    private static final Map<World, Map<BlockPos, int[]>> originalLightLevels = new IdentityHashMap<>();

    private static class ActiveSphere {
        final World world;
        final BlockPos center;
        final double radius;
        final UUID casterId;
        final long endTime;
        final Set<BlockPos> affectedBlocks;

        ActiveSphere(World world, BlockPos center, double radius, UUID casterId, long endTime) {
            this.world = world;
            this.center = center;
            this.radius = radius;
            this.casterId = casterId;
            this.endTime = endTime;
            this.affectedBlocks = new HashSet<>();
        }

        boolean isExpired() {
            return world.getTotalWorldTime() > endTime;
        }

        boolean contains(BlockPos pos) {
            return center.distanceSq(pos) <= radius * radius;
        }
    }

    public UmbraSphere() {
        super(WizardryTales.MODID, "umbra_sphere", SpellActions.SUMMON, false);
        this.addProperties(EFFECT_RADIUS, DURATION);
        this.soundValues(1.0f, 0.7f, 0.3f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("UmbraSphere", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (!SpellErrorHandler.validatePlayer(caster, this)) {
                return false;
            }

            double radius = SpellErrorHandler.safeGetSpellProperty(this, EFFECT_RADIUS, 8.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
            int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, DURATION, 300.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, "duration", 1.0f));

            radius = Math.max(3.0, Math.min(radius, 12.0));
            duration = Math.max(100, Math.min(duration, 2400));

            BlockPos center = caster.getPosition();
            if (center == null) {
                SpellErrorHandler.logError("cast", "Could not get caster position", this);
                return false;
            }

            if (!world.isRemote) {
                try {
                    synchronized (activeSpheres) {
                        activeSpheres.removeIf(s -> {
                            if (s.world == world && s.casterId.equals(caster.getUniqueID())) {
                                restoreLightLevels(s);
                                return true;
                            }
                            return false;
                        });

                        ActiveSphere sphere = new ActiveSphere(world, center, radius, caster.getUniqueID(),
                                world.getTotalWorldTime() + duration);
                        activeSpheres.add(sphere);

                        applyDarknessToArea(sphere);
                    }

                    try {
                        List<EntityLivingBase> entities = EntityUtils.getEntitiesWithinRadius(
                                radius, caster.posX, caster.posY, caster.posZ, world, EntityLivingBase.class
                        );

                        if (entities != null) {
                            int entitiesAffected = 0;
                            int maxEntities = 100;

                            for (EntityLivingBase entity : entities) {
                                if (entitiesAffected >= maxEntities) break;

                                if (entity != null && !entity.isDead && entity != caster) {
                                    try {
                                        entity.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, duration, 0));
                                        entitiesAffected++;
                                    } catch (Exception e) {
                                        SpellErrorHandler.logWarning("cast", "Failed to apply blindness to entity: " + e.getMessage(), this);
                                    }
                                }
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to get entities in radius: " + e.getMessage(), this);
                    }

                } catch (Exception e) {
                    SpellErrorHandler.logError("cast", "Error in server-side sphere creation: " + e.getMessage(), this, e);
                    return false;
                }
            }

            if (world.isRemote) {
                synchronized (activeSpheres) {
                    activeSpheres.removeIf(s -> {
                        if (s.world == world && s.casterId.equals(caster.getUniqueID())) {
                            restoreLightLevels(s);
                            return true;
                        }
                        return false;
                    });
                    ActiveSphere sphere = new ActiveSphere(world, center, radius, caster.getUniqueID(),
                            world.getTotalWorldTime() + duration);
                    activeSpheres.add(sphere);
                    applyDarknessToArea(sphere);
                }

                try {
                    int particleCount = Math.min(100, (int) (radius * 15));
                    for (int i = 0; i < particleCount; i++) {
                        try {
                            double angle = world.rand.nextDouble() * Math.PI * 2;
                            double height = world.rand.nextDouble() * radius * 2 - radius;
                            double distance = world.rand.nextDouble() * radius;

                            double x = caster.posX + Math.cos(angle) * distance;
                            double z = caster.posZ + Math.sin(angle) * distance;
                            double y = caster.posY + height;

                            if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                ParticleBuilder.create(Type.DARK_MAGIC)
                                        .pos(x, y, z)
                                        .vel(0, -0.01, 0)
                                        .clr(0.1f, 0.0f, 0.2f)
                                        .time(60)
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

    private static void applyDarknessToArea(ActiveSphere sphere) {
        try {
            int blocksProcessed = 0;
            int maxBlocks = 8000;

            for (int x = (int) -sphere.radius; x <= sphere.radius && blocksProcessed < maxBlocks; x++) {
                for (int y = (int) -sphere.radius; y <= sphere.radius && blocksProcessed < maxBlocks; y++) {
                    for (int z = (int) -sphere.radius; z <= sphere.radius && blocksProcessed < maxBlocks; z++) {
                        BlockPos pos = sphere.center.add(x, y, z);
                        if (pos != null && sphere.contains(pos)) {
                            try {
                                if (!sphere.world.isBlockLoaded(pos)) continue;

                                synchronized (originalLightLevels) {
                                    Map<BlockPos, int[]> worldLights = originalLightLevels.computeIfAbsent(
                                            sphere.world, ignored -> new HashMap<>());
                                    if (!worldLights.containsKey(pos)) {
                                        worldLights.put(pos, new int[]{
                                                sphere.world.getLightFor(EnumSkyBlock.BLOCK, pos),
                                                sphere.world.getLightFor(EnumSkyBlock.SKY, pos)});
                                    }
                                    sphere.affectedBlocks.add(pos);
                                }
                                boolean lightChanged = sphere.world.getLightFor(EnumSkyBlock.BLOCK, pos) != 0
                                        || sphere.world.getLightFor(EnumSkyBlock.SKY, pos) != 0;
                                if (lightChanged) {
                                    sphere.world.setLightFor(EnumSkyBlock.BLOCK, pos, 0);
                                    sphere.world.setLightFor(EnumSkyBlock.SKY, pos, 0);
                                    sphere.world.notifyLightSet(pos);
                                }

                                blocksProcessed++;
                            } catch (Exception e) {
                                WizardryTales.log.warn("[UmbraSphere] Failed to process block at " + pos + ": " + e.getMessage());
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            WizardryTales.log.error("[UmbraSphere] Error applying darkness to area: " + e.getMessage(), e);
        }
    }

    private static void restoreLightLevels(ActiveSphere sphere) {
        try {
            synchronized (originalLightLevels) {
                Map<BlockPos, int[]> worldLights = originalLightLevels.get(sphere.world);
                if (worldLights == null) return;
                for (BlockPos pos : sphere.affectedBlocks) {
                    try {
                        if (pos != null && sphere.world.isBlockLoaded(pos)) {
                            boolean stillDark = false;
                            for (ActiveSphere other : activeSpheres) {
                                if (other != sphere && other.world == sphere.world && !other.isExpired()
                                        && other.contains(pos)) {
                                    stillDark = true;
                                    break;
                                }
                            }
                            if (stillDark) {
                                sphere.world.setLightFor(EnumSkyBlock.BLOCK, pos, 0);
                                sphere.world.setLightFor(EnumSkyBlock.SKY, pos, 0);
                            } else {
                                int[] original = worldLights.remove(pos);
                                if (original != null) {
                                    sphere.world.setLightFor(EnumSkyBlock.BLOCK, pos, original[0]);
                                    sphere.world.setLightFor(EnumSkyBlock.SKY, pos, original[1]);
                                }
                                sphere.world.checkLight(pos);
                            }
                            sphere.world.notifyLightSet(pos);
                        }
                    } catch (Exception e) {
                        WizardryTales.log.warn("[UmbraSphere] Failed to restore light at " + pos + ": " + e.getMessage());
                    }
                }
                if (worldLights.isEmpty()) originalLightLevels.remove(sphere.world);
            }
        } catch (Exception e) {
            WizardryTales.log.error("[UmbraSphere] Error restoring light levels: " + e.getMessage(), e);
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        try {
            synchronized (activeSpheres) {
                Iterator<ActiveSphere> iterator = activeSpheres.iterator();
                while (iterator.hasNext()) {
                    try {
                        ActiveSphere sphere = iterator.next();
                        if (sphere != null && sphere.world == event.world) {
                            if (sphere.isExpired()) {
                                restoreLightLevels(sphere);
                                iterator.remove();
                            } else if (event.world.getTotalWorldTime() % 20 == 0) {
                                applyDarknessToArea(sphere);
                            }
                        }
                    } catch (Exception e) {
                        WizardryTales.log.warn("[UmbraSphere] Error during sphere cleanup: " + e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            WizardryTales.log.error("[UmbraSphere] Error in world tick event: " + e.getMessage(), e);
        }
    }

    /**
     * Continuously apply darkness effect to entities within active spheres
     */
    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        World world = entity.world;

        if (world.isRemote) return;

        for (ActiveSphere sphere : activeSpheres) {
            if (sphere.world == world && !sphere.isExpired()) {
                BlockPos entityPos = entity.getPosition();
                double distance = sphere.center.distanceSq(entityPos);

                if (distance <= sphere.radius * sphere.radius) {

                    if (world.getTotalWorldTime() % 20 == 0) {
                        entity.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 60, 2, false, false));
                    }

                    break;
                }
            }
        }
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
