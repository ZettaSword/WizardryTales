package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.ChantWorker;
import astramusfate.wizardry_tales.data.ResurrectionData;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.chanting.SpellParams;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.UUID;
import java.util.WeakHashMap;

/** Records and recreates mobs for the standalone Resurrect chant. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public final class ResurrectionManager {
    private static final String RECORD_ID_TAG = "wizardry_tales_resurrection_record";
    private static final String REVIVED_NO_DROPS_TAG = "wizardry_tales_resurrected_no_drops";
    private static final Map<EntityLivingBase, HealthSnapshot> RECENT_HEALTH =
            Collections.synchronizedMap(new WeakHashMap<EntityLivingBase, HealthSnapshot>());

    private ResurrectionManager() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void rememberRecentHealth(LivingHurtEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world.isRemote || entity instanceof EntityPlayer || event.getAmount() <= 0.0F) return;
        RECENT_HEALTH.put(entity, new HealthSnapshot(entity.getHealth(), entity.world.getTotalWorldTime()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void recordDeath(LivingDeathEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (event.isCanceled() || entity.world.isRemote || entity instanceof EntityPlayer || !Tales.chanting.resurrectEnabled
                || !canRecord(entity)) return;

        saveDeathRecord(entity);
    }

    /** Fallback for mods such as NTM that remove a mob without firing LivingDeathEvent. */
    public static void recordModdedRemoval(Object entityObject) {
        if (!(entityObject instanceof EntityLivingBase)) return;
        EntityLivingBase entity = (EntityLivingBase) entityObject;
        if (entity.world == null || entity.world.isRemote || entity instanceof EntityPlayer
                || !Tales.chanting.resurrectEnabled || !canRecord(entity)
                || !hasModdedRemovalCaller()) return;

        // A healthy mob can be removed for teleportation, transformation, or despawning. Only
        // treat that as a death when the removing mod's call stack identifies an explosive source.
        if (entity.getHealth() > 0.0F && !isExplosiveRemovalCaller()) return;
        saveDeathRecord(entity);
    }

    private static void saveDeathRecord(EntityLivingBase entity) {
        if (!entity.getEntityData().getString(RECORD_ID_TAG).isEmpty()) return;

        NBTTagCompound saved = new NBTTagCompound();
        try {
            if (!entity.writeToNBTOptional(saved) || saved.hasNoTags()) return;
            float health = entity.getHealth() > 0.0F ? entity.getHealth()
                    : Math.max(1.0F, entity.getMaxHealth() * 0.25F);
            HealthSnapshot previous = RECENT_HEALTH.remove(entity);
            long now = entity.world.getTotalWorldTime();
            if (previous != null && now - previous.time <= 20L && previous.health > 0.0F) {
                health = previous.health;
            }
            saved.setFloat("Health", health);
            saved.setShort("HurtTime", (short) 0);
            saved.setShort("DeathTime", (short) 0);

            String recordId = ResurrectionData.get(entity.world).addRecord(entity.dimension,
                    entity.posX, entity.posY, entity.posZ,
                    entity.rotationYaw, entity.rotationPitch, now, entity.getUniqueID(), health, saved);
            if (recordId != null) entity.getEntityData().setString(RECORD_ID_TAG, recordId);
        } catch (RuntimeException exception) {
            WizardryTales.log.warn("Could not save a mob death record for the Resurrect chant.", exception);
        }
    }

    private static boolean hasModdedRemovalCaller() {
        for (StackTraceElement frame : Thread.currentThread().getStackTrace()) {
            String name = frame.getClassName();
            if (isPlatformFrame(name)) continue;
            return true;
        }
        return false;
    }

    private static boolean isExplosiveRemovalCaller() {
        for (StackTraceElement frame : Thread.currentThread().getStackTrace()) {
            if (isPlatformFrame(frame.getClassName())) continue;
            String name = (frame.getClassName() + "." + frame.getMethodName()).toLowerCase(Locale.ROOT);
            if (name.contains("com.hbm.") || name.contains("explos") || name.contains("nuke")
                    || name.contains("nuclear") || name.contains("detonat") || name.contains("bomb")
                    || name.contains("tsar") || name.contains("dud")) return true;
        }
        return false;
    }

    private static boolean isPlatformFrame(String className) {
        return className.indexOf('.') < 0 || className.equals(Thread.class.getName())
                || className.equals(ResurrectionManager.class.getName())
                || className.startsWith("java.") || className.startsWith("javax.")
                || className.startsWith("sun.") || className.startsWith("net.minecraft.")
                || className.startsWith("net.minecraftforge.") || className.startsWith("cpw.mods.fml.");
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void avoidEquipmentDuplication(LivingDropsEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world.isRemote) return;
        String recordId = entity.getEntityData().getString(RECORD_ID_TAG);
        if (recordId.isEmpty()) return;

        List<ItemStack> dropped = new ArrayList<>();
        for (net.minecraft.entity.item.EntityItem drop : event.getDrops()) {
            if (drop != null && !drop.getItem().isEmpty()) dropped.add(drop.getItem().copy());
        }
        ResurrectionData.get(entity.world).removeDroppedEquipment(recordId, dropped);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void suppressRevivedMobDrops(LivingDropsEvent event) {
        if (event.getEntityLiving().getEntityData().getBoolean(REVIVED_NO_DROPS_TAG)) {
            event.getDrops().clear();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void suppressRevivedMobExperience(LivingExperienceDropEvent event) {
        if (event.getEntityLiving().getEntityData().getBoolean(REVIVED_NO_DROPS_TAG)) {
            event.setDroppedExperience(0);
        }
    }

    private static boolean canRecord(EntityLivingBase entity) {
        boolean boss = !entity.isNonBoss();
        if (boss && !Tales.chanting.resurrectAllowBosses) return false;

        boolean tamed = isTamed(entity);
        if (tamed && !Tales.chanting.resurrectAllowTamedMobs) return false;

        if (entity instanceof net.minecraft.entity.monster.IMob) {
            return Tales.chanting.resurrectAllowHostileMobs;
        }
        return Tales.chanting.resurrectAllowPassiveMobs;
    }

    private static boolean isTamed(EntityLivingBase entity) {
        if (entity instanceof EntityTameable && ((EntityTameable) entity).isTamed()) return true;
        // Vanilla horses/llamas and many modded companions expose one of these
        // public no-argument methods without extending EntityTameable.
        for (String methodName : new String[]{"isTame", "isTamed"}) {
            try {
                Object value = entity.getClass().getMethod(methodName).invoke(entity);
                if (Boolean.TRUE.equals(value)) return true;
            } catch (ReflectiveOperationException ignored) {
                // This entity type does not expose that tamed-state method.
            }
        }
        return false;
    }

    /** Finds and revives the nearest valid death record around the chant's target point. */
    public static boolean resurrect(EntityPlayer caster, SpellParams spell) {
        if (caster == null || spell == null || caster.world.isRemote) return false;
        if (!Tales.chanting.resurrectEnabled) {
            caster.sendMessage(new TextComponentString("The Resurrect chant is disabled in the config."));
            return false;
        }

        World world = caster.world;
        ResurrectionData data = ResurrectionData.get(world);
        for (NBTTagCompound record : getCandidates(caster, spell, data)) {
            EntityLivingBase living = prepareEntity(world, data, record);
            if (living == null) continue;
            if (!ChantWorker.useMana(spell.focal, 15.0D, true)) return false;
            try {
                if (!world.spawnEntity(living)) return false;
                data.removeRecord(record.getString("RecordId"));
                caster.sendMessage(new TextComponentString(living.getName() + " has been resurrected."));
                return true;
            } catch (RuntimeException exception) {
                WizardryTales.log.warn("Could not spawn a resurrected mob.", exception);
                return false;
            }
        }
        caster.sendMessage(new TextComponentString("No valid mob death record was found within range."));
        return false;
    }

    /**
     * Returns the number of mobs this power can actually bring back. The current
     * Resurrect chant revives one nearest valid record per cast, so its workload
     * is either zero or one regardless of how many records are in range.
     * This preview intentionally does not recreate entities or remove records.
     */
    public static int countEligibleResurrections(EntityPlayer caster, SpellParams spell) {
        if (caster == null || spell == null || caster.world.isRemote || !Tales.chanting.resurrectEnabled) return 0;
        World world = caster.world;
        ResurrectionData data = (ResurrectionData) world.getPerWorldStorage().getOrLoadData(
                ResurrectionData.class, WizardryTales.MODID + "_resurrection_v1");
        if (data == null) return 0;

        for (NBTTagCompound record : getCandidates(caster, spell, data)) {
            if (canSafelyRecreateRecord(world, record)) return 1;
        }
        return 0;
    }

    private static List<NBTTagCompound> getCandidates(EntityPlayer caster, SpellParams spell, ResurrectionData data) {
        World world = caster.world;
        long now = world.getTotalWorldTime();
        long maxAge = Math.max(1, Tales.chanting.resurrectMaxAgeMinutes) * 1200L;
        double[] center = getTargetPoint(caster, spell);
        double range = Math.max(1.0D, Math.min(128.0D, spell.range.num()));
        double rangeSq = range * range;
        List<NBTTagCompound> candidates = new ArrayList<>();
        for (NBTTagCompound record : data.getRecords(now, maxAge)) {
            if (record.getInteger("Dimension") != world.provider.getDimension()) continue;
            BlockPos deathPos = BlockPos.fromLong(record.getLong("Position"));
            if (!world.isBlockLoaded(deathPos)) continue;
            if (distanceSq(recordX(record), recordY(record), recordZ(record),
                    center[0], center[1], center[2]) <= rangeSq) candidates.add(record);
        }
        candidates.sort(Comparator
                .comparingDouble((NBTTagCompound record) -> distanceSq(recordX(record), recordY(record), recordZ(record),
                        center[0], center[1], center[2]))
                .thenComparing(record -> record.getString("RecordId")));
        return candidates;
    }

    /** Side-effect-free equivalent of the record/entity/safe-position checks used by prepareEntity. */
    private static boolean canSafelyRecreateRecord(World world, NBTTagCompound record) {
        Entity entity;
        try {
            entity = EntityList.createEntityFromNBT(record.getCompoundTag("Entity").copy(), world);
        } catch (RuntimeException exception) {
            return false;
        }
        if (!(entity instanceof EntityLivingBase) || entity instanceof EntityPlayer) return false;

        UUID entityUuid;
        try {
            entityUuid = UUID.fromString(record.getString("EntityUUID"));
        } catch (IllegalArgumentException exception) {
            return false;
        }
        for (Entity loaded : world.loadedEntityList) {
            if (entityUuid.equals(loaded.getUniqueID()) && !loaded.isDead) return false;
        }

        EntityLivingBase living = (EntityLivingBase) entity;
        living.setHealth(Math.max(1.0F, Math.min(living.getMaxHealth(), record.getFloat("Health"))));
        BlockPos deathPos = BlockPos.fromLong(record.getLong("Position"));
        return findSafePosition(world, living, deathPos, record.getFloat("Yaw"), record.getFloat("Pitch"));
    }

    private static EntityLivingBase prepareEntity(World world, ResurrectionData data, NBTTagCompound record) {
        String recordId = record.getString("RecordId");
        NBTTagCompound saved = record.getCompoundTag("Entity").copy();
        Entity entity;
        try {
            entity = EntityList.createEntityFromNBT(saved, world);
        } catch (RuntimeException exception) {
            WizardryTales.log.warn("Could not recreate a mob from its Resurrect record.", exception);
            data.removeRecord(recordId);
            return null;
        }
        if (!(entity instanceof EntityLivingBase) || entity instanceof EntityPlayer) {
            data.removeRecord(recordId);
            return null;
        }

        UUID entityUuid;
        try {
            entityUuid = UUID.fromString(record.getString("EntityUUID"));
        } catch (IllegalArgumentException exception) {
            data.removeRecord(recordId);
            return null;
        }
        for (Entity loaded : new ArrayList<>(world.loadedEntityList)) {
            if (!entityUuid.equals(loaded.getUniqueID())) continue;
            if (!loaded.isDead) {
                data.removeRecord(recordId);
                return null;
            }
            world.removeEntity(loaded);
        }

        EntityLivingBase living = (EntityLivingBase) entity;
        living.isDead = false;
        living.getEntityData().removeTag(RECORD_ID_TAG);
        living.getEntityData().setBoolean(REVIVED_NO_DROPS_TAG, true);
        living.setHealth(Math.max(1.0F, Math.min(living.getMaxHealth(), record.getFloat("Health"))));
        living.setRotationYawHead(record.getFloat("Yaw"));
        living.setRenderYawOffset(record.getFloat("Yaw"));
        BlockPos deathPos = BlockPos.fromLong(record.getLong("Position"));
        return findSafePosition(world, living, deathPos, record.getFloat("Yaw"), record.getFloat("Pitch"))
                ? living : null;
    }

    private static boolean findSafePosition(World world, EntityLivingBase entity, BlockPos origin,
                                           float yaw, float pitch) {
        double x = origin.getX() + 0.5D;
        for (int rise = 1; rise <= 16; rise++) {
            BlockPos feet = origin.up(rise);
            if (!world.isBlockLoaded(feet) || !world.isBlockLoaded(feet.up())) return false;
            entity.setLocationAndAngles(x, feet.getY(), origin.getZ() + 0.5D, yaw, pitch);
            if (world.getCollisionBoxes(entity, entity.getEntityBoundingBox()).isEmpty()) return true;
        }
        return false;
    }

    private static double[] getTargetPoint(EntityPlayer caster, SpellParams spell) {
        if (spell.target != null) return new double[]{spell.target.posX, spell.target.posY, spell.target.posZ};
        if (spell.ray != null) {
            if (spell.ray.typeOfHit == RayTraceResult.Type.ENTITY && spell.ray.entityHit != null) {
                Entity hit = spell.ray.entityHit;
                return new double[]{hit.posX, hit.posY, hit.posZ};
            }
            if (spell.ray.typeOfHit == RayTraceResult.Type.BLOCK && spell.ray.getBlockPos() != null) {
                BlockPos pos = spell.ray.getBlockPos();
                return new double[]{pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D};
            }
        }
        if (spell.pos != null) return new double[]{spell.pos.x, spell.pos.y, spell.pos.z};
        return new double[]{caster.posX, caster.posY, caster.posZ};
    }

    private static double distanceSq(double x, double y, double z, double otherX, double otherY, double otherZ) {
        double dx = x - otherX;
        double dy = y - otherY;
        double dz = z - otherZ;
        return dx * dx + dy * dy + dz * dz;
    }

    private static double recordX(NBTTagCompound record) {
        return record.hasKey("X") ? record.getDouble("X") : BlockPos.fromLong(record.getLong("Position")).getX() + 0.5D;
    }

    private static double recordY(NBTTagCompound record) {
        return record.hasKey("Y") ? record.getDouble("Y") : BlockPos.fromLong(record.getLong("Position")).getY();
    }

    private static double recordZ(NBTTagCompound record) {
        return record.hasKey("Z") ? record.getDouble("Z") : BlockPos.fromLong(record.getLong("Position")).getZ() + 0.5D;
    }

    public static void pruneWorld(World world) {
        if (world == null || world.isRemote || world.getTotalWorldTime() % 200L != 0L) return;
        ResurrectionData data = (ResurrectionData) world.getPerWorldStorage().getOrLoadData(
                ResurrectionData.class, WizardryTales.MODID + "_resurrection_v1");
        if (data != null) {
            long age = Math.max(1, Tales.chanting.resurrectMaxAgeMinutes) * 1200L;
            data.prune(world.getTotalWorldTime(), age);
        }
    }

    private static final class HealthSnapshot {
        final float health;
        final long time;

        HealthSnapshot(float health, long time) {
            this.health = health;
            this.time = time;
        }
    }
}
