package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.Tenebria;
import astramusfate.wizardry_tales.data.ChantWorker;
import astramusfate.wizardry_tales.data.ExplosionRepairData;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.chanting.SpellParams;
import astramusfate.wizardry_tales.chanting.MagicalLoad;
import astramusfate.wizardry_tales.chanting.ChantPowerVisuals;
import astramusfate.wizardry_tales.chanting.beam.ChantBeamManager;
import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityRestoreSigil;
import electroblob.wizardry.constants.Element;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBucket;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.lang.reflect.Field;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/** Records eligible block changes and restores them in bounded server-tick batches. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public final class ExplosionRepairManager {
    private static final int MAX_RECORDED_EXPLOSION_BLOCKS = 250000;
    private static final Map<World, List<RestoreJob>> JOBS =
            Collections.synchronizedMap(new WeakHashMap<World, List<RestoreJob>>());
    private static final Map<World, List<RestoreSession>> RESTORE_SESSIONS =
            Collections.synchronizedMap(new WeakHashMap<World, List<RestoreSession>>());
    private ExplosionRepairManager() {}

    /** Captures non-vanilla block removals that bypass Forge's explosion and harvest events. */
    public static void recordModdedBlockRemoval(Object worldObject, Object posObject, Object replacementObject) {
        World world;
        if (worldObject instanceof World) world = (World) worldObject;
        else if (worldObject instanceof net.minecraft.world.chunk.Chunk) {
            world = ((net.minecraft.world.chunk.Chunk) worldObject).getWorld();
        } else return;
        if (!(posObject instanceof BlockPos) || !(replacementObject instanceof IBlockState)) return;
        IBlockState replacement = (IBlockState) replacementObject;
        if (replacement.getBlock() != Blocks.AIR) return;
        if (!(posObject instanceof BlockPos)) return;
        BlockPos pos = (BlockPos) posObject;
        if (world.isRemote) return;
        IBlockState original = world.getBlockState(pos);
        if (original.getBlock() == Blocks.AIR) return;
        if (!Tales.chanting.restoreEnabled || !Tales.chanting.restoreModdedDestruction) return;
        ExplosionRepairData data = ExplosionRepairData.get(world);
        if (data.hasSnapshot(pos) || !isModdedDestructionCall()) return;
        record(world, pos, original, replacement, "modded", false);
    }

    private static boolean isModdedDestructionCall() {
        for (StackTraceElement frame : Thread.currentThread().getStackTrace()) {
            String name = frame.getClassName();
            if (name.indexOf('.') < 0 || name.equals(Thread.class.getName())
                    || name.equals(ExplosionRepairManager.class.getName())
                    || name.startsWith("java.") || name.startsWith("javax.") || name.startsWith("sun.")
                    || name.startsWith("net.minecraft.") || name.startsWith("net.minecraftforge.")
                    || name.startsWith("cpw.mods.fml.")) continue;
            return true;
        }
        return false;
    }

    /** Called for vanilla fire's actual flammability checks; non-burned candidates are never overwritten. */
    public static void recordFireBurnAttempt(Object worldObject, Object posObject, Object facingObject) {
        if (!(worldObject instanceof World) || !(posObject instanceof BlockPos)
                || !(facingObject instanceof net.minecraft.util.EnumFacing)) return;
        World world = (World) worldObject;
        BlockPos pos = (BlockPos) posObject;
        net.minecraft.util.EnumFacing face = (net.minecraft.util.EnumFacing) facingObject;
        try {
            if (world.isRemote || !Tales.chanting.restoreEnabled || !Tales.chanting.restoreFire) return;
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock().getFlammability(world, pos, face) <= 0) return;
            record(world, pos, state, Blocks.AIR.getDefaultState(), "fire", false);
        } catch (RuntimeException exception) {
            WizardryTales.log.warn("Could not record a fire-damaged block.", exception);
        }
    }

    /** Records the original block before a vanilla water or lava bucket places its source fluid. */
    public static void recordBucketLiquidPlacement(Object bucketObject, Object worldObject, Object posObject) {
        if (!(bucketObject instanceof ItemBucket) || !(worldObject instanceof World)
                || !(posObject instanceof BlockPos)) return;
        World world = (World) worldObject;
        if (world.isRemote || !Tales.chanting.restoreEnabled) return;

        Block containedBlock = getContainedBucketBlock((ItemBucket) bucketObject);
        if (containedBlock == null) return;
        IBlockState expected = containedBlock.getDefaultState();
        Material material = expected.getMaterial();
        String category;
        if (material == Material.WATER && Tales.chanting.restoreWater) category = "water";
        else if (material == Material.LAVA && Tales.chanting.restoreLava) category = "lava";
        else return;

        BlockPos pos = (BlockPos) posObject;
        IBlockState original = world.getBlockState(pos);
        if (!isSameState(original, expected)) record(world, pos, original, expected, category, true);
    }

    private static Block getContainedBucketBlock(ItemBucket bucket) {
        for (Field field : ItemBucket.class.getDeclaredFields()) {
            if (!Block.class.isAssignableFrom(field.getType())) continue;
            try {
                field.setAccessible(true);
                Object value = field.get(bucket);
                if (value instanceof Block) return (Block) value;
            } catch (ReflectiveOperationException | SecurityException exception) {
                WizardryTales.log.warn("Could not inspect the liquid held by a bucket.", exception);
            }
        }
        return null;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void recordExplosion(ExplosionEvent.Detonate event) {
        World world = event.getWorld();
        if (world == null || world.isRemote || event.getAffectedBlocks().isEmpty()) return;

        ExplosionRepairData data = ExplosionRepairData.get(world);
        Explosion explosion = event.getExplosion();
        boolean moddedExplosion = explosion != null && !explosion.getClass().getName().startsWith("net.minecraft.");
        boolean recordDamage = Tales.chanting.restoreEnabled
                && (moddedExplosion ? Tales.chanting.restoreModdedDestruction : Tales.chanting.restoreExplosions);
        long now = world.getTotalWorldTime();
        List<NBTTagCompound> records = new ArrayList<>();
        int maxRecords = Math.max(1, Math.min(MAX_RECORDED_EXPLOSION_BLOCKS,
                Tales.chanting.restoreMaxRecordedBlocks));
        Iterator<BlockPos> affected = event.getAffectedBlocks().iterator();
        while (affected.hasNext()) {
            BlockPos pos = affected.next();
            if (data.isFortified(pos, now)) {
                affected.remove();
                continue;
            }
            if (!recordDamage) continue;
            if (records.size() >= maxRecords) continue;
            IBlockState state = world.getBlockState(pos);
            NBTTagCompound record = createRecord(world, pos, state, Blocks.AIR.getDefaultState(), "explosion", now, false);
            if (record != null) records.add(record);
        }
        data.recordBlocks(records);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void recordFluidDamage(BlockEvent.FluidPlaceBlockEvent event) {
        World world = event.getWorld();
        if (world.isRemote || !Tales.chanting.restoreEnabled) return;
        BlockPos pos = event.getPos();
        IBlockState original = event.getOriginalState();
        IBlockState replacement = event.getNewState();
        BlockPos liquidPos = event.getLiquidPos();
        if (pos == null || original == null || replacement == null || liquidPos == null) return;

        Material liquid = world.getBlockState(liquidPos).getMaterial();
        boolean water = liquid == Material.WATER;
        boolean lava = liquid == Material.LAVA;
        if (!water && !lava) return;
        String category = water ? "water" : "lava";
        if (isCrop(original)) {
            if (!Tales.chanting.restoreCropDamage) return;
            category = "crop";
        } else if (water && !Tales.chanting.restoreWater || lava && !Tales.chanting.restoreLava) {
            return;
        }
        if (isSameState(original, replacement)) return;
        // Flowing liquids normally replace air. Preserve that original state so Restore can remove
        // the water or lava cell without rolling back unrelated neighboring blocks.
        record(world, pos, original, replacement, category, true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void recordTrampledFarmland(BlockEvent.FarmlandTrampleEvent event) {
        World world = event.getWorld();
        if (world.isRemote || !Tales.chanting.restoreEnabled || !Tales.chanting.restoreCropDamage) return;
        record(world, event.getPos(), event.getState(), Blocks.DIRT.getDefaultState(), "crop", false);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void recordMobGriefing(LivingDestroyBlockEvent event) {
        World world = event.getEntityLiving().world;
        if (world.isRemote || !Tales.chanting.restoreEnabled) return;
        EntityLivingBase actor = event.getEntityLiving();
        IBlockState state = event.getState();
        String category;
        if (actor instanceof EntityWither) {
            if (!Tales.chanting.restoreWitherDamage) return;
            category = "wither";
        } else if (isCrop(state)) {
            if (!Tales.chanting.restoreCropDamage) return;
            category = "crop";
        } else {
            if (!Tales.chanting.restoreMobGriefing) return;
            boolean modded = isModded(actor) || isModded(state.getBlock());
            if (modded && !Tales.chanting.restoreModdedDestruction) return;
            category = modded ? "modded" : "mob";
        }
        record(world, event.getPos(), state, Blocks.AIR.getDefaultState(), category, false);
    }

    /** Best-effort hook for leaf decay and other environmental destruction reported as block drops. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void recordEnvironmentalDrops(BlockEvent.HarvestDropsEvent event) {
        World world = event.getWorld();
        if (world.isRemote || !Tales.chanting.restoreEnabled || event.getHarvester() != null) return;
        IBlockState state = event.getState();
        Block block = state.getBlock();
        String category = null;
        if (block instanceof BlockLeaves) {
            if (Tales.chanting.restoreLeafDecay) category = "leaf";
        } else if (isCrop(state)) {
            if (Tales.chanting.restoreCropDamage) category = "crop";
        } else if (Tales.chanting.restoreFire && isNearFireOrLava(world, event.getPos())) {
            category = "fire";
        } else if (isModded(block) && Tales.chanting.restoreModdedDestruction) {
            category = "modded";
        }
        if (category != null) record(world, event.getPos(), state, Blocks.AIR.getDefaultState(), category, false);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void protectOrRecordPlayerBreak(BlockEvent.BreakEvent event) {
        World world = event.getWorld();
        if (world.isRemote || event.getPos() == null) return;
        ExplosionRepairData data = ExplosionRepairData.get(world);
        if (data.isFortified(event.getPos(), world.getTotalWorldTime())) {
            event.setCanceled(true);
            return;
        }
        if (Tales.chanting.restoreEnabled && Tales.chanting.restorePlayerMining) {
            record(world, event.getPos(), event.getState(), Blocks.AIR.getDefaultState(), "player_mining", false);
        } else {
            data.removeSnapshot(event.getPos());
        }
    }

    @SubscribeEvent
    public static void handlePlayerPlacement(BlockEvent.PlaceEvent event) {
        World world = event.getWorld();
        if (world.isRemote || event.getPos() == null) return;
        ExplosionRepairData data = ExplosionRepairData.get(world);
        BlockPos pos = event.getPos();
        if (Tales.chanting.restoreEnabled && Tales.chanting.restorePlayerPlacement) {
            IBlockState oldState = event.getBlockSnapshot().getReplacedBlock();
            record(world, pos, oldState, event.getPlacedBlock(), "player_placement", true);
        } else {
            data.removeSnapshot(pos);
        }
        data.clearFortification(pos);
    }

    public static void fortifyBlock(World world, BlockPos pos, int seconds) {
        if (world == null || world.isRemote || pos == null || world.isAirBlock(pos)) return;
        ExplosionRepairData.get(world).fortify(pos, world.getTotalWorldTime() + Math.max(1, seconds) * 20L);
    }

    public static boolean queueRestore(EntityPlayer caster, SpellParams spell) {
        if (caster == null || caster.world.isRemote || spell.world != caster.world) return false;
        if (!Tales.chanting.restoreEnabled) {
            caster.sendMessage(new TextComponentString("The Restore chant is disabled in the config."));
            return false;
        }
        if (!spell.conditionTriggered && MagicalLoad.isRestoreStrainFull(caster)) {
            caster.sendMessage(new TextComponentString("Restore stopped because your magical strain is full."));
            return false;
        }
        if (spell.processingTargetedBlocks) return false;
        if (spell.focal instanceof astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityCircleAreaOnceCast) {
            Entity area = spell.focal;
            if (area.getEntityData().getBoolean("wizardry_tales_restore_queued")) return false;
            area.getEntityData().setBoolean("wizardry_tales_restore_queued", true);
        }

        World world = caster.world;
        ExplosionRepairData data = ExplosionRepairData.get(world);
        boolean zoneCast = "zone".equalsIgnoreCase(spell.shape.val());
        BlockPos center = getTargetPosition(caster, spell);
        int radius = Math.max(1, Math.min(128, zoneCast ? Math.round(spell.size.num()) : Math.round(spell.range.num())));
        int verticalRange = Math.max(1, Math.min(128, Math.round(spell.range.num())));
        MagicalLoad.RestoreStrainCost strainCost = MagicalLoad.getRestoreStrainCost(caster, spell);

        if (spell.durationSpecified) {
            long now = world.getTotalWorldTime();
            int durationTicks = Math.max(1, Math.round(spell.duration.num())) * 20;
            RestoreSession session = new RestoreSession(caster.getUniqueID(), center, radius, verticalRange,
                    now + durationTicks, now + 20L, true, strainCost, spell.conditionTriggered, spell.hasEffects);
            List<RestoreSession> sessions = RESTORE_SESSIONS.computeIfAbsent(world,
                    ignored -> new ArrayList<RestoreSession>());
            synchronized (sessions) {
                sessions.add(session);
            }
            if (spell.hasEffects) spawnRestoreSigil(caster, durationTicks);
            return queueRestoreBatch(world, data, caster, session) > 0;
        } else {
            RestoreSession area = new RestoreSession(caster.getUniqueID(), center, radius, verticalRange,
                    world.getTotalWorldTime(), Long.MAX_VALUE, false, strainCost, spell.conditionTriggered, spell.hasEffects);
            int queued = queueRestoreBatch(world, data, caster, area);
            if (queued == 0) caster.sendMessage(new TextComponentString(
                    "No recorded repairable block damage was found in the targeted area."));
            return queued > 0;
        }
    }

    private static void spawnRestoreSigil(EntityPlayer caster, int durationTicks) {
        EntityRestoreSigil sigil = new EntityRestoreSigil(caster.world);
        sigil.configure(caster, Element.EARTH.func_176610_l(), durationTicks);
        Tenebria.create(caster.world, sigil);
    }

    private static int queueRestoreBatch(World world, ExplosionRepairData data, EntityPlayer caster,
                                         RestoreSession session) {
        if ((!session.strainFree && MagicalLoad.isRestoreStrainFull(caster))
                || !session.queuedRecords.isEmpty()) return 0;
        List<NBTTagCompound> candidates = new ArrayList<>();
        BlockPos scanCenter = session.followCaster ? caster.getPosition() : session.center;
        double radiusSq = session.radius * (double) session.radius;
        for (NBTTagCompound record : data.getSnapshots()) {
            String id = getRecordKey(record);
            if (session.queuedRecords.contains(id)) continue;
            BlockPos pos = BlockPos.fromLong(record.getLong("Position"));
            double dx = pos.getX() + 0.5D - (scanCenter.getX() + 0.5D);
            double dy = pos.getY() + 0.5D - (scanCenter.getY() + 0.5D);
            double dz = pos.getZ() + 0.5D - (scanCenter.getZ() + 0.5D);
            if (dx * dx + dz * dz > radiusSq || Math.abs(dy) > session.verticalRange
                    || !world.isBlockLoaded(pos)) continue;

            IBlockState current = world.getBlockState(pos);
            if (!matchesExpected(current, record)) {
                data.removeSnapshot(pos);
                continue;
            }
            if (!isRestorableState(readState(record))) {
                data.removeSnapshot(pos);
                continue;
            }
            candidates.add(record);
        }

        candidates.sort(Comparator
                .comparingInt((NBTTagCompound entry) -> BlockPos.fromLong(entry.getLong("Position")).getY())
                .thenComparingDouble(entry -> BlockPos.fromLong(entry.getLong("Position")).distanceSq(scanCenter)));
        int maxBlocks = Math.max(1, Math.min(50000, Tales.chanting.restoreMaxBlocksPerCast));
        if (session.expiresAt > world.getTotalWorldTime()) {
            int tickBudget = Math.max(1, Math.min(1000, Tales.chanting.restoreBlocksPerTick));
            maxBlocks = Math.min(maxBlocks, tickBudget * 20);
        }
        maxBlocks = MagicalLoad.limitRestoreBlocks(caster, session.strainCost,
                !session.strainActionCharged, maxBlocks);
        if (maxBlocks <= 0) return 0;
        if (candidates.size() > maxBlocks) candidates = new ArrayList<>(candidates.subList(0, maxBlocks));
        if (candidates.isEmpty()) return 0;

        List<RestoreJob> jobs = JOBS.computeIfAbsent(world, ignored -> new ArrayList<RestoreJob>());
        synchronized (jobs) {
            int queuedBlocks = 0;
            for (RestoreJob job : jobs) queuedBlocks += job.blocks.size() - job.index;
            int maxQueuedBlocks = Math.max(16384, maxBlocks);
            if (queuedBlocks + candidates.size() > maxQueuedBlocks) return 0;
            if (!ChantWorker.useMana(caster, 5.0D + candidates.size() * 0.25D, true)) return 0;
            for (NBTTagCompound candidate : candidates) session.queuedRecords.add(getRecordKey(candidate));
            jobs.add(new RestoreJob(candidates, session));
        }
        return candidates.size();
    }

    public static void tickWorld(World world) {
        if (world == null || world.isRemote) return;
        ExplosionRepairData data = ExplosionRepairData.get(world);
        // Expired fortifications are also removed lazily when queried. A periodic
        // sweep is enough to clean unused entries without walking the whole map each tick.
        if (world.getTotalWorldTime() % 20L == 0L) {
            data.pruneExpiredFortifications(world.getTotalWorldTime());
        }
        emitFortificationVisuals(world, data);
        if (!Tales.chanting.restoreEnabled) return;

        long now = world.getTotalWorldTime();
        List<RestoreSession> sessions = RESTORE_SESSIONS.get(world);
        if (sessions != null) {
            synchronized (sessions) {
                Iterator<RestoreSession> sessionIterator = sessions.iterator();
                while (sessionIterator.hasNext()) {
                    RestoreSession session = sessionIterator.next();
                    if (now >= session.expiresAt) {
                        sessionIterator.remove();
                        continue;
                    }
                    EntityPlayer caster = world.getPlayerEntityByUUID(session.owner);
                    if (caster == null || (!session.strainFree
                            && MagicalLoad.isRestoreStrainFull(caster))) {
                        sessionIterator.remove();
                        continue;
                    }
                    if (!session.queuedRecords.isEmpty()) continue;
                    if (now < session.nextScan) continue;
                    session.nextScan = now + 20L;
                    queueRestoreBatch(world, data, caster, session);
                }
                if (sessions.isEmpty()) RESTORE_SESSIONS.remove(world);
            }
        }

        List<RestoreJob> jobs = JOBS.get(world);
        if (jobs == null) return;
        synchronized (jobs) {
            int budget = Math.max(1, Math.min(1000, Tales.chanting.restoreBlocksPerTick));
            Iterator<RestoreJob> iterator = jobs.iterator();
            while (iterator.hasNext() && budget > 0) {
                RestoreJob job = iterator.next();
                boolean layerAnimation = Tales.chanting.restoreSequentialAnimation;
                if (job.index >= job.blocks.size()) continue;
                if (layerAnimation && job.layerY != BlockPos.fromLong(
                        job.blocks.get(job.index).getLong("Position")).getY()) job.beginCurrentLayer();
                if (layerAnimation && now < job.nextLayerTick) continue;

                int activeLayerY = job.layerY;
                boolean cancelled = false;
                int operationBudget = layerAnimation ? job.layerEndIndex - job.index : budget;
                while (job.index < job.blocks.size() && budget > 0 && operationBudget > 0) {
                    EntityPlayer caster = world.getPlayerEntityByUUID(job.session.owner);
                    if (caster == null || (!job.session.strainFree
                            && MagicalLoad.isRestoreStrainFull(caster))) {
                        cancelRestoreForOwner(world, job.session.owner);
                        cancelled = true;
                        break;
                    }
                    if (layerAnimation && BlockPos.fromLong(
                            job.blocks.get(job.index).getLong("Position")).getY() != activeLayerY) break;
                    NBTTagCompound record = job.blocks.get(job.index++);
                    boolean restored = restoreOne(world, data, record);
                    if (job.session != null) job.session.queuedRecords.remove(getRecordKey(record));
                    if (restored) {
                        boolean actionCostPending = !job.session.strainActionCharged;
                        boolean strainFull = MagicalLoad.recordRestoreBlock(caster, job.session.strainCost,
                                actionCostPending);
                        job.session.strainActionCharged = true;
                        if (strainFull) {
                            cancelRestoreForOwner(world, job.session.owner);
                            break;
                        }
                    }
                    budget--;
                    operationBudget--;
                }
                if (layerAnimation && !cancelled && job.index == job.layerEndIndex) {
                    animateRestoredLayer(world, job.blocks, job.layerStartIndex, job.layerEndIndex,
                            activeLayerY, job.session == null || job.session.effectsEnabled);
                    if (job.index < job.blocks.size()) {
                        job.beginCurrentLayer();
                        job.nextLayerTick = now + Math.max(1, Math.min(20, Tales.chanting.restoreLayerDelayTicks));
                    }
                }
            }
            iterator = jobs.iterator();
            while (iterator.hasNext()) {
                RestoreJob job = iterator.next();
                if (job.index >= job.blocks.size()) iterator.remove();
            }
            if (jobs.isEmpty()) JOBS.remove(world);
        }
    }

    /** A slow, sparse shimmer marks the outside edge of each fortified region. */
    private static void emitFortificationVisuals(World world, ExplosionRepairData data) {
        long now = world.getTotalWorldTime();
        if (!(world instanceof WorldServer) || now % 10L != 0L) return;
        int emitted = 0;
        for (BlockPos pos : data.getFortifiedPositions(now, 2048)) {
            if (emitted >= 256) break;
            if (!world.isBlockLoaded(pos)) continue;
            boolean edge = false;
            for (net.minecraft.util.EnumFacing facing : net.minecraft.util.EnumFacing.values()) {
                if (!data.isFortified(pos.offset(facing), now)) {
                    edge = true;
                    break;
                }
            }
            if (!edge) continue;
            // Refresh a short-lived client overlay on actual fortified blocks.
            // The server-authoritative fortification data remains the source of truth.
            ChantPowerVisuals.emitBlockEffect(world, "fortify", pos, 30, 2);
            emitted++;
        }
    }

    private static boolean restoreOne(World world, ExplosionRepairData data, NBTTagCompound record) {
        BlockPos pos = BlockPos.fromLong(record.getLong("Position"));
        if (!world.isBlockLoaded(pos) || !data.hasSnapshot(pos, record)) return false;
        if (astramusfate.wizardry_tales.chanting.BarricadeManager.isManagedPosition(world, pos)) return false;
        if (!matchesExpected(world.getBlockState(pos), record)) {
            data.removeSnapshot(pos);
            return false;
        }

        IBlockState original = readState(record);
        if (!isRestorableState(original)
                || original.getBlock() != Blocks.AIR && !original.getBlock().canPlaceBlockAt(world, pos)) {
            data.removeSnapshot(pos);
            return false;
        }
        if (world.setBlockState(pos, original, 3)) {
            data.removeSnapshot(pos);
            return true;
        }
        return false;
    }

    /** Emits a sweep around the completed horizontal layer before Restore advances upward. */
    private static void animateRestoredLayer(World world, List<NBTTagCompound> blocks,
                                             int start, int end, int layerY, boolean effectsEnabled) {
        if (!(world instanceof WorldServer)) return;
        if (!effectsEnabled || start < 0 || end <= start || end > blocks.size()) return;
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (int i = start; i < end; i++) {
            BlockPos pos = BlockPos.fromLong(blocks.get(i).getLong("Position"));
            minX = Math.min(minX, pos.getX());
            maxX = Math.max(maxX, pos.getX());
            minZ = Math.min(minZ, pos.getZ());
            maxZ = Math.max(maxZ, pos.getZ());
        }
        double centerX = (minX + maxX + 1.0D) * 0.5D;
        double centerZ = (minZ + maxZ + 1.0D) * 0.5D;
        double radius = Math.max(0.5D, Math.min(24.0D,
                Math.sqrt((maxX - minX + 1.0D) * (maxX - minX + 1.0D)
                        + (maxZ - minZ + 1.0D) * (maxZ - minZ + 1.0D)) * 0.5D));
        double y = layerY + 0.55D;
        int visualRange = Math.max(1, Math.min(10, (int) Math.ceil(radius / 2.4D)));
        ChantPowerVisuals.emitWorldEffect(world, "restore_wave", centerX, y, centerZ, 30, visualRange);
    }

    private static void cancelRestoreForOwner(World world, UUID owner) {
        List<RestoreSession> sessions = RESTORE_SESSIONS.get(world);
        if (sessions != null) {
            synchronized (sessions) {
                Iterator<RestoreSession> iterator = sessions.iterator();
                while (iterator.hasNext()) {
                    if (owner.equals(iterator.next().owner)) iterator.remove();
                }
                if (sessions.isEmpty()) RESTORE_SESSIONS.remove(world);
            }
        }
        List<RestoreJob> jobs = JOBS.get(world);
        if (jobs != null) {
            synchronized (jobs) {
                for (RestoreJob job : jobs) {
                    if (owner.equals(job.session.owner)) {
                        job.session.queuedRecords.clear();
                        job.index = job.blocks.size();
                    }
                }
            }
        }
    }

    private static void record(World world, BlockPos pos, IBlockState original,
                               IBlockState expected, String category, boolean allowAirOriginal) {
        if (world == null || world.isRemote || pos == null || original == null || expected == null) return;
        NBTTagCompound snapshot = createRecord(world, pos, original, expected, category,
                world.getTotalWorldTime(), allowAirOriginal);
        if (snapshot != null) ExplosionRepairData.get(world).recordBlocks(Collections.singletonList(snapshot));
    }

    private static NBTTagCompound createRecord(World world, BlockPos pos, IBlockState original,
                                               IBlockState expected, String category, long now,
                                               boolean allowAirOriginal) {
        if (!isSafeToRecord(world, pos, original, allowAirOriginal) || expected == null
                || !isSafeExpectedState(expected)) return null;
        NBTTagCompound record = new NBTTagCompound();
        record.setLong("Position", pos.toLong());
        record.setString("RecordId", UUID.randomUUID().toString());
        record.setLong("Time", now);
        record.setString("Cause", category);
        record.setTag("State", NBTUtil.writeBlockState(new NBTTagCompound(), original));
        record.setTag("Expected", NBTUtil.writeBlockState(new NBTTagCompound(), expected));
        return record;
    }

    private static boolean isSafeToRecord(World world, BlockPos pos, IBlockState state, boolean allowAir) {
        if (state == null) return false;
        Block block = state.getBlock();
        if (block == Blocks.AIR) return allowAir;
        if (block instanceof BlockContainer || block.hasTileEntity(state)) return false;
        return world.getTileEntity(pos) == null;
    }

    private static boolean isSafeExpectedState(IBlockState state) {
        if (state == null || state.getBlock() == Blocks.AIR) return state != null;
        Block block = state.getBlock();
        return !(block instanceof BlockContainer) && !block.hasTileEntity(state);
    }

    private static boolean isRestorableState(IBlockState state) {
        if (state == null) return false;
        if (state.getBlock() == Blocks.AIR) return true;
        Block block = state.getBlock();
        return !(block instanceof BlockContainer) && !block.hasTileEntity(state);
    }

    private static boolean matchesExpected(IBlockState current, NBTTagCompound record) {
        if (record.hasKey("Expected", 10)) {
            String cause = record.getString("Cause");
            if (("explosion".equals(cause) || "fire".equals(cause))
                    && current.getBlock() == Blocks.FIRE) return true;
            try {
                IBlockState expected = NBTUtil.readBlockState(record.getCompoundTag("Expected"));
                Material expectedMaterial = expected.getMaterial();
                if (expectedMaterial == Material.WATER || expectedMaterial == Material.LAVA) {
                    return current.getMaterial() == expectedMaterial;
                }
                return isSameState(current, expected);
            } catch (RuntimeException exception) {
                return false;
            }
        }
        // Old explosion records used the air-or-fire check.
        return current.getBlock() == Blocks.AIR || current.getBlock() == Blocks.FIRE;
    }

    private static IBlockState readState(NBTTagCompound record) {
        try {
            return NBTUtil.readBlockState(record.getCompoundTag("State"));
        } catch (RuntimeException exception) {
            return Blocks.AIR.getDefaultState();
        }
    }

    private static boolean isSameState(IBlockState first, IBlockState second) {
        return first != null && second != null && first.getBlock() == second.getBlock()
                && first.getProperties().equals(second.getProperties());
    }

    private static boolean isCrop(IBlockState state) {
        return state != null && (state.getBlock() instanceof BlockCrops || state.getBlock() instanceof BlockNetherWart);
    }

    private static boolean isModded(Entity entity) {
        if (entity == null || entity.getClass().getName().startsWith("net.minecraft.")) return false;
        return true;
    }

    private static boolean isModded(Block block) {
        return block != null && block.getRegistryName() != null
                && !"minecraft".equals(block.getRegistryName().getResourceDomain());
    }

    private static boolean isNearFireOrLava(World world, BlockPos pos) {
        for (BlockPos check : BlockPos.getAllInBox(pos.add(-1, -1, -1), pos.add(1, 1, 1))) {
            Material material = world.getBlockState(check).getMaterial();
            if (material == Material.FIRE || material == Material.LAVA) return true;
        }
        return false;
    }

    private static BlockPos getTargetPosition(EntityPlayer caster, SpellParams spell) {
        if (spell.ray != null && spell.ray.typeOfHit == RayTraceResult.Type.BLOCK
                && spell.ray.getBlockPos() != null) return spell.ray.getBlockPos();
        if (spell.target != null) return spell.target.getPosition();
        return spell.pos == null ? caster.getPosition() : new BlockPos(spell.pos);
    }

    private static String getRecordKey(NBTTagCompound record) {
        return record.hasKey("RecordId") ? record.getString("RecordId")
                : Long.toString(record.getLong("Position"));
    }

    private static final class RestoreSession {
        final UUID owner;
        final BlockPos center;
        final int radius;
        final int verticalRange;
        final long expiresAt;
        final boolean followCaster;
        final MagicalLoad.RestoreStrainCost strainCost;
        final boolean strainFree;
        final boolean effectsEnabled;
        final Set<String> queuedRecords = new HashSet<>();
        boolean strainActionCharged;
        long nextScan;

        RestoreSession(UUID owner, BlockPos center, int radius, int verticalRange, long expiresAt,
                       long nextScan, boolean followCaster, MagicalLoad.RestoreStrainCost strainCost,
                       boolean strainFree, boolean effectsEnabled) {
            this.owner = owner;
            this.center = center.toImmutable();
            this.radius = radius;
            this.verticalRange = verticalRange;
            this.expiresAt = expiresAt;
            this.nextScan = nextScan;
            this.followCaster = followCaster;
            this.strainCost = strainCost;
            this.strainFree = strainFree;
            this.effectsEnabled = effectsEnabled;
        }
    }

    private static final class RestoreJob {
        final List<NBTTagCompound> blocks;
        final RestoreSession session;
        int index;
        int layerStartIndex;
        int layerEndIndex;
        int layerY;
        long nextLayerTick;

        RestoreJob(List<NBTTagCompound> blocks, RestoreSession session) {
            this.blocks = new ArrayList<>(blocks);
            this.session = session;
            beginCurrentLayer();
        }

        void beginCurrentLayer() {
            layerStartIndex = index;
            if (index >= blocks.size()) {
                layerEndIndex = index;
                return;
            }
            layerY = BlockPos.fromLong(blocks.get(index).getLong("Position")).getY();
            layerEndIndex = index;
            while (layerEndIndex < blocks.size()
                    && BlockPos.fromLong(blocks.get(layerEndIndex).getLong("Position")).getY() == layerY) {
                layerEndIndex++;
            }
        }
    }
}
