package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.entity.construct.EntityChantBlockMover;
import astramusfate.wizardry_tales.events.ExplosionRepairManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/** Moves real non-tile environmental blocks into temporary barricades and persists their return locations. */
public final class BarricadeManager {
    private static final String DATA_NAME = WizardryTales.MODID + "_chant_barricades_v1";
    private static final int MAX_RECORDS = 512;
    private static final int MAX_SCAN = 50000;
    // A maximum-size rounded enclosure needs about 135 blocks. Keep a little
    // headroom so the guard never rejects a normal complete cage.
    private static final int MAX_BLOCKS_PER_CAST = 256;

    public static boolean buildBlock(World world, EntityLivingBase caster, BlockPos hit, RayTraceResult ray,
                                     int size, int range, int power, int duration,
                                     BooleanSupplier pay) {
        Plan plan = makePlan(world, caster, hit, ray, null, size, range, power, false);
        return execute(plan, caster, duration, pay);
    }

    public static boolean buildCage(World world, EntityLivingBase caster, Entity target, int size,
                                    int range, int power, int duration, BooleanSupplier pay) {
        if (target == null) return false;
        Plan plan = makePlan(world, caster, target.getPosition(), null, target, size, range, power, true);
        return execute(plan, caster, duration, pay);
    }

    private static Plan makePlan(World world, EntityLivingBase caster, BlockPos hit, RayTraceResult ray,
                                 Entity cageTarget, int rawSize, int rawRange, int rawPower,
                                 boolean completeOperation) {
        if (world == null || world.isRemote || caster == null || hit == null) return null;
        int size = Math.max(1, Math.min(4, rawSize));
        int range = Math.max(1, Math.min(32, rawRange));
        int power = Math.max(1, Math.min(100, rawPower));
        if (completeOperation && cageTarget != null) {
            return makeCagePlan(world, caster, cageTarget, size, range, power);
        }
        List<BlockPos> targets;
        if (cageTarget == null) {
            targets = wallTargets(caster, hit, ray, size);
        } else {
            // BlockPos floors entity coordinates. A radius-one wall often clips the
            // target's real bounding box (or the nearby caster), so find the nearest
            // complete perimeter that can be built without intersecting any entity.
            double minimumRadius = Math.max(2.0D, size + 0.5D);
            targets = Collections.emptyList();
            for (double radius = minimumRadius; radius <= 4.5D; radius += 1.0D) {
                List<BlockPos> candidate = cageTargets(cageTarget, radius);
                if (!intersectsAnyEntity(world, candidate)) {
                    targets = candidate;
                    break;
                }
            }
        }
        if (targets.isEmpty()) return null;

        List<BlockPos> destinations = new ArrayList<>();
        for (BlockPos pos : targets) {
            if (!world.isBlockLoaded(pos)) {
                if (completeOperation) return null;
                continue;
            }
            if (isManagedPosition(world, pos)) {
                // Existing managed destination blocks already close this part of the wall.
                // An empty managed source cannot count as enclosure material.
                if (completeOperation && world.isAirBlock(pos)) return null;
                continue;
            }
            if (!world.isAirBlock(pos)) {
                Material existingMaterial = world.getBlockState(pos).getMaterial();
                if (!completeOperation || existingMaterial.isSolid() || existingMaterial.isLiquid()
                        || world.getTileEntity(pos) != null
                        || !world.getBlockState(pos).getBlock().isReplaceable(world, pos)) continue;
            }
            if (intersectsEntity(world, pos)) {
                if (completeOperation) return null;
                continue;
            }
            if (caster instanceof EntityPlayer && (!world.isBlockModifiable((EntityPlayer) caster, pos)
                    || (!completeOperation && !electroblob.wizardry.util.BlockUtils.canPlaceBlock(
                    (EntityPlayer) caster, world, pos)))) {
                if (completeOperation) return null;
                continue;
            }
            destinations.add(pos.toImmutable());
        }
        if (destinations.isEmpty()) return null;

        double maximumHardness = power * 2.5D;
        List<BlockPos> sources = new ArrayList<>();
        int radius = range;
        BlockPos origin = cageTarget == null ? caster.getPosition() : cageTarget.getPosition();
        int visited = 0;
        outer:
        for (int shell = 0; shell <= radius; shell++) {
            for (int dy = -shell; dy <= shell; dy++) {
                for (int dx = -shell; dx <= shell; dx++) {
                    for (int dz = -shell; dz <= shell; dz++) {
                    if (Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) != shell) continue;
                    if (++visited > MAX_SCAN) break outer;
                    if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
                    BlockPos pos = origin.add(dx, dy, dz);
                    if (!world.isBlockLoaded(pos) || isReservedPosition(world, pos)
                            || targets.contains(pos) || world.isAirBlock(pos)
                            || world.getTileEntity(pos) != null) continue;
                    IBlockState state = world.getBlockState(pos);
                    Block block = state.getBlock();
                    Material material = state.getMaterial();
                    if (block instanceof BlockContainer || block instanceof BlockFalling
                            || material.isLiquid() || !material.isSolid()
                            || block.getBlockHardness(state, world, pos) < 0.0F
                            || block.getBlockHardness(state, world, pos) > maximumHardness) continue;
                    if (caster instanceof EntityPlayer && !ChantBlockPermissions.canTargetBlock(
                            (EntityPlayer) caster, world, pos)) continue;
                    sources.add(pos.toImmutable());
                    if (sources.size() >= MAX_BLOCKS_PER_CAST) break outer;
                    }
                }
            }
        }
        if (sources.isEmpty()) return null;
        Collections.sort(sources, Comparator.comparingDouble(pos -> pos.distanceSq(origin)));
        if (completeOperation && sources.size() < destinations.size()) return null;
        int count = Math.min(MAX_BLOCKS_PER_CAST, Math.min(destinations.size(), sources.size()));
        if (count <= 0) return null;
        return new Plan(world, destinations.subList(0, count), sources.subList(0, count), power,
                completeOperation);
    }

    private static Plan makeCagePlan(World world, EntityLivingBase caster, Entity target,
                                     int size, int range, int power) {
        BlockPos origin = target.getPosition();
        List<BlockPos> sourceCandidates = scanCageSources(world, caster, target, origin, range, power);
        List<Double> radii = new ArrayList<>();
        double requestedRadius = Math.max(2.0D, size + 0.5D);
        radii.add(requestedRadius);
        for (double radius = requestedRadius + 0.5D; radius <= 4.5D; radius += 0.5D) radii.add(radius);
        for (double radius = requestedRadius - 0.5D; radius >= 2.0D; radius -= 0.5D) radii.add(radius);

        boolean foundClearShell = false;
        boolean foundUsableFootprint = false;
        boolean enoughMaterialButOverLimit = false;
        int fewestRequired = Integer.MAX_VALUE;
        int mostAvailable = 0;
        for (double radius : radii) {
            List<BlockPos> targets = cageTargets(target, radius);
            if (targets.isEmpty() || intersectsAnyEntity(world, targets)) continue;
            foundClearShell = true;

            List<BlockPos> destinations = new ArrayList<>();
            Set<BlockPos> targetSet = new HashSet<>(targets);
            boolean valid = true;
            for (BlockPos pos : targets) {
                if (!world.isBlockLoaded(pos) || isManagedPosition(world, pos)) {
                    valid = false;
                    break;
                }
                IBlockState state = world.getBlockState(pos);
                if (!world.isAirBlock(pos)) {
                    Material material = state.getMaterial();
                    if (material.isSolid()) continue; // Existing terrain already closes this part.
                    if (material.isLiquid() || world.getTileEntity(pos) != null
                            || !state.getBlock().isReplaceable(world, pos)) {
                        valid = false;
                        break;
                    }
                }
                if (caster instanceof EntityPlayer
                        && !world.isBlockModifiable((EntityPlayer) caster, pos)) {
                    valid = false;
                    break;
                }
                destinations.add(pos.toImmutable());
            }
            if (!valid || destinations.isEmpty()) continue;
            foundUsableFootprint = true;

            List<BlockPos> sources = new ArrayList<>();
            for (BlockPos source : sourceCandidates) {
                if (!targetSet.contains(source)) sources.add(source);
            }
            fewestRequired = Math.min(fewestRequired, destinations.size());
            mostAvailable = Math.max(mostAvailable, sources.size());
            if (destinations.size() > MAX_BLOCKS_PER_CAST && sources.size() >= destinations.size()) {
                enoughMaterialButOverLimit = true;
                continue;
            }
            if (sources.size() < destinations.size()) continue;
            return new Plan(world, destinations, sources.subList(0, destinations.size()), power, true);
        }

        if (caster instanceof EntityPlayer) {
            String reason = !foundClearShell
                    ? "No rounded Barricade shell fits without intersecting nearby entities."
                    : !foundUsableFootprint
                    ? "The rounded Barricade footprint is protected, unloaded, or already managed."
                    : enoughMaterialButOverLimit
                    ? "The rounded Barricade exceeds the per-cast limit of " + MAX_BLOCKS_PER_CAST + " blocks."
                    : "The rounded Barricade needs " + (fewestRequired == Integer.MAX_VALUE ? 0 : fewestRequired)
                    + " eligible nearby blocks; only " + mostAvailable + " were found.";
            caster.sendMessage(new net.minecraft.util.text.TextComponentString(reason));
        }
        return null;
    }

    private static List<BlockPos> scanCageSources(World world, EntityLivingBase caster, Entity target,
                                                   BlockPos origin, int range, int power) {
        List<BlockPos> sources = new ArrayList<>();
        double maximumHardness = Math.max(2.5D, power * 2.5D);
        int visited = 0;
        outer:
        for (int shell = 0; shell <= range; shell++) {
            for (int dy = -shell; dy <= shell; dy++) {
                for (int dx = -shell; dx <= shell; dx++) {
                    for (int dz = -shell; dz <= shell; dz++) {
                        if (Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) != shell) continue;
                        if (++visited > MAX_SCAN) break outer;
                        if (dx * dx + dy * dy + dz * dz > range * range) continue;
                        BlockPos pos = origin.add(dx, dy, dz);
                        if (!world.isBlockLoaded(pos) || isReservedPosition(world, pos)
                                || world.isAirBlock(pos) || world.getTileEntity(pos) != null) continue;
                        // Keep the ground and blocks touching the creature intact. They are
                        // nearby material, but taking them would make it fall before the shell
                        // has finished forming.
                        if (new AxisAlignedBB(pos).intersects(target.getEntityBoundingBox().grow(0.1D))) continue;
                        IBlockState state = world.getBlockState(pos);
                        Block block = state.getBlock();
                        Material material = state.getMaterial();
                        float hardness = block.getBlockHardness(state, world, pos);
                        if (block instanceof BlockContainer || block instanceof BlockFalling
                                || material.isLiquid() || !material.isSolid()
                                || hardness < 0.0F || hardness > maximumHardness) continue;
                        if (caster instanceof EntityPlayer && !ChantBlockPermissions.canRelocateBlock(
                                (EntityPlayer) caster, world, pos)) continue;
                        sources.add(pos.toImmutable());
                    }
                }
            }
        }
        Collections.sort(sources, Comparator.comparingDouble(pos -> pos.distanceSq(origin)));
        return sources;
    }

    private static List<BlockPos> wallTargets(EntityLivingBase caster, BlockPos hit, RayTraceResult ray, int size) {
        List<BlockPos> result = new ArrayList<>();
        EnumFacing toward = ray != null && ray.sideHit != null && ray.sideHit.getAxis().isHorizontal()
                ? ray.sideHit : EnumFacing.fromAngle(caster.rotationYaw).getOpposite();
        BlockPos plane = hit.offset(toward);
        boolean alongX = toward.getAxis() == EnumFacing.Axis.Z;
        int width = size * 2 + 1;
        for (int y = -size; y <= size; y++) {
            for (int offset = -size; offset <= size; offset++) {
                result.add(alongX ? plane.add(offset, y, 0) : plane.add(0, y, offset));
            }
        }
        return result;
    }

    /** Builds a voxelized hemispherical shell with an open ground plane. */
    private static List<BlockPos> cageTargets(Entity target, double radius) {
        List<BlockPos> result = new ArrayList<>();
        BlockPos base = target.getPosition();
        int reach = (int) Math.ceil(radius) + 1;
        int topLayer = Math.max(0, (int) Math.ceil(radius));
        double innerRadius = Math.max(0.0D, radius - 1.0D);
        for (int layer = 0; layer <= topLayer; layer++) {
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    double x = base.getX() + dx + 0.5D - target.posX;
                    double z = base.getZ() + dz + 0.5D - target.posZ;
                    double y = layer + 0.5D;
                    double nearestX = Math.max(0.0D, Math.abs(x) - 0.5D);
                    double nearestY = Math.max(0.0D, Math.abs(y) - 0.5D);
                    double nearestZ = Math.max(0.0D, Math.abs(z) - 0.5D);
                    double farthestX = Math.abs(x) + 0.5D;
                    double farthestY = Math.abs(y) + 0.5D;
                    double farthestZ = Math.abs(z) + 0.5D;
                    double nearestSquared = nearestX * nearestX + nearestY * nearestY + nearestZ * nearestZ;
                    double farthestSquared = farthestX * farthestX + farthestY * farthestY + farthestZ * farthestZ;
                    if (nearestSquared <= radius * radius && farthestSquared >= innerRadius * innerRadius) {
                        result.add(base.add(dx, layer, dz));
                    }
                }
            }
        }
        return result;
    }

    private static boolean execute(Plan plan, EntityLivingBase caster, int duration, BooleanSupplier pay) {
        if (plan == null || caster == null || pay == null) return false;
        World world = plan.world;
        SavedData data = SavedData.get(world);
        List<Move> moves = new ArrayList<>();
        for (int i = 0; i < plan.sources.size(); i++) {
            BlockPos source = plan.sources.get(i);
            BlockPos destination = plan.destinations.get(i);
            if (!world.isBlockLoaded(source) || !world.isBlockLoaded(destination)
                    || !isDestinationAvailable(world, destination, plan.completeOperation)
                    || intersectsEntity(world, destination)
                    || isManagedPosition(world, source) || isManagedPosition(world, destination)
                    || caster instanceof EntityPlayer && (!world.isBlockModifiable((EntityPlayer) caster, destination)
                    || (!plan.completeOperation && !electroblob.wizardry.util.BlockUtils.canPlaceBlock(
                    (EntityPlayer) caster, world, destination)))) {
                if (plan.completeOperation) return false;
                continue;
            }
            IBlockState state = world.getBlockState(source);
            if (!eligibleState(world, source, state, caster, plan.power, plan.completeOperation)) {
                if (plan.completeOperation) return false;
                continue;
            }
            moves.add(new Move(source, destination, state));
        }
        if (moves.isEmpty() || (plan.completeOperation && moves.size() != plan.destinations.size())
                || data.size() + moves.size() > MAX_RECORDS || !pay.getAsBoolean()) return false;

        UUID operation = UUID.randomUUID();
        int moved = 0;
        for (Move move : moves) {
            BlockPos source = move.source;
            BlockPos destination = move.destination;
            IBlockState state = move.state;
            int travelTicks = !plan.completeOperation
                    && new ChunkPos(source).equals(new ChunkPos(destination)) ? 6 : 0;
            UUID mover = travelTicks > 0 ? UUID.randomUUID() : null;
            Relocation relocation = new Relocation(operation, caster.getUniqueID(), source, destination,
                    state, world.getTotalWorldTime(), Math.max(1, duration) * 20L, travelTicks, mover,
                    plan.completeOperation);
            data.add(relocation);
            if (!world.setBlockToAir(source)) {
                data.remove(relocation);
                continue;
            }
            if (travelTicks > 0) {
                EntityChantBlockMover visual = new EntityChantBlockMover(world, state, source, destination,
                        relocation.startedAt, travelTicks, operation);
                visual.setUniqueId(mover);
                if (!world.spawnEntity(visual)) {
                    world.setBlockState(source, state, 3);
                    data.remove(relocation);
                    continue;
                }
            } else if (world.setBlockState(destination, state, 3)) {
                relocation.activate(world.getTotalWorldTime());
                data.changed();
                ChantPowerVisuals.emitBlockEffect(world, "barricade", destination,
                        Math.max(12, Math.min(1200, duration * 20)), 3);
            } else {
                world.setBlockState(source, state, 3);
                data.remove(relocation);
                continue;
            }
            moved++;
        }
        if (moved == 0) return false;
        if (plan.completeOperation && moved != moves.size()) {
            cancelOperation(world, data, operation);
            return false;
        }
        if (moved < plan.destinations.size()) {
            caster.sendMessage(new net.minecraft.util.text.TextComponentString(
                    "Barricade moved " + moved + " blocks; only eligible nearby material was used."));
        }
        return true;
    }

    /** Called by the moving block after its visual reaches the barrier. */
    public static void completeMover(EntityChantBlockMover mover) {
        if (mover == null || mover.world.isRemote || mover.getOperationId() == null) return;
        SavedData data = SavedData.get(mover.world);
        Relocation record = data.find(mover.getOperationId(), mover.getUniqueID());
        if (record == null) { mover.setDead(); return; }
        World world = mover.world;
        if (record.cancelRequested) {
            if (record.completeOperation) cancelOperation(world, data, record.operation);
            else restore(world, data, record);
            mover.setDead();
            return;
        }
        if (!world.isBlockLoaded(record.destination)) return;
        if (isDestinationAvailable(world, record.destination, record.completeOperation)
                && !intersectsEntity(world, record.destination)
                && world.setBlockState(record.destination, record.state, 3)) {
            record.activate(world.getTotalWorldTime());
            data.changed();
            ChantPowerVisuals.emitBlockEffect(world, "barricade", record.destination,
                    (int) Math.min(1200L, record.durationTicks), 3);
            mover.setDead();
            return;
        }
        if (!world.isBlockLoaded(record.source)) return;
        if (record.completeOperation) cancelOperation(world, data, record.operation);
        else restore(world, data, record);
        mover.setDead();
    }

    public static void tickWorld(World world) {
        if (world == null || world.isRemote) return;
        SavedData data = SavedData.get(world);
        List<Relocation> records = data.snapshot();
        int processedTransit = 0;
        for (Relocation record : records) {
            if (!record.active) {
                // Keep animated/transit recovery bounded, but don't spread expiry
                // restoration across several ticks. The full structure should disappear
                // together when its duration ends.
                if (processedTransit >= 32) continue;
                processedTransit++;
                if (record.cancelRequested) {
                    if (record.completeOperation) cancelOperation(world, data, record.operation);
                    else restore(world, data, record);
                    continue;
                }
                if (world.getTotalWorldTime() < record.startedAt + record.travelTicks + 4L) continue;
                Entity mover = record.mover == null ? null : findLoadedEntity(world, record.mover);
                if (mover instanceof EntityChantBlockMover) {
                    completeMover((EntityChantBlockMover) mover);
                } else if (world.isBlockLoaded(record.source) && world.isBlockLoaded(record.destination)) {
                    recoverTransit(world, data, record);
                }
            } else if (record.cancelRequested || world.getTotalWorldTime() >= record.expiresAt) {
                restore(world, data, record);
            }
        }
    }

    private static void recoverTransit(World world, SavedData data, Relocation record) {
        IBlockState sourceState = world.getBlockState(record.source);
        IBlockState destinationState = world.getBlockState(record.destination);
        if (sourceState.equals(record.state)) {
            if (destinationState.equals(record.state)) world.setBlockToAir(record.destination);
            data.remove(record); // The source is still the authoritative original.
            if (record.completeOperation) cancelOperation(world, data, record.operation);
        } else if (world.isAirBlock(record.source) && destinationState.equals(record.state)) {
            record.activate(world.getTotalWorldTime());
            data.changed();
        } else if (world.isAirBlock(record.source) && world.isAirBlock(record.destination)) {
            if (world.setBlockState(record.destination, record.state, 3)) {
                record.activate(world.getTotalWorldTime());
                data.changed();
            } else {
                if (record.completeOperation) cancelOperation(world, data, record.operation);
                else restore(world, data, record);
            }
        } else {
            if (record.completeOperation) cancelOperation(world, data, record.operation);
            else restore(world, data, record);
        }
    }

    private static void restore(World world, SavedData data, Relocation record) {
        Entity mover = record.mover == null ? null : findLoadedEntity(world, record.mover);
        if (mover instanceof EntityChantBlockMover) mover.setDead();
        if (!world.isBlockLoaded(record.source) || !world.isBlockLoaded(record.destination)) {
            record.cancelRequested = true;
            data.changed();
            return;
        }
        IBlockState sourceState = world.getBlockState(record.source);
        IBlockState destinationState = world.getBlockState(record.destination);
        if (sourceState.equals(record.state)) {
            if (destinationState.equals(record.state)) world.setBlockToAir(record.destination);
            data.remove(record);
            return;
        }
        if ((world.isAirBlock(record.source)
                || world.getBlockState(record.source).getBlock().isReplaceable(world, record.source))
                && !intersectsEntity(world, record.source)) {
            if (world.setBlockState(record.source, record.state, 3)) {
                if (destinationState.equals(record.state)) world.setBlockToAir(record.destination);
                data.remove(record);
                return;
            }
        }

        // The original location was occupied after the cast. Preserve the moved block
        // in a nearby empty location rather than overwriting a player change or losing it.
        BlockPos fallback = findRestorePosition(world, record);
        if (fallback != null && world.setBlockState(fallback, record.state, 3)) {
            if (destinationState.equals(record.state)) world.setBlockToAir(record.destination);
            data.remove(record);
            return;
        }
        record.cancelRequested = true;
        data.changed();
    }

    public static boolean isManagedPosition(World world, BlockPos pos) {
        if (world == null || world.isRemote || pos == null) return false;
        return SavedData.get(world).contains(pos);
    }

    private static BlockPos findRestorePosition(World world, Relocation record) {
        for (int radius = 1; radius <= 8; radius++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) != radius) continue;
                        BlockPos candidate = record.source.add(dx, dy, dz);
                        if (candidate.equals(record.destination) || !world.isBlockLoaded(candidate)
                                || !world.isAirBlock(candidate) || intersectsEntity(world, candidate)
                                || !hasStableSupport(world, candidate)) continue;
                        return candidate;
                    }
                }
            }
        }
        return null;
    }

    private static boolean hasStableSupport(World world, BlockPos pos) {
        for (EnumFacing direction : EnumFacing.values()) {
            BlockPos support = pos.offset(direction);
            if (!world.isBlockLoaded(support) || isManagedPosition(world, support)) continue;
            if (world.getBlockState(support).isSideSolid(world, support, direction.getOpposite())) return true;
        }
        return false;
    }

    private static Entity findLoadedEntity(World world, UUID id) {
        if (world == null || id == null) return null;
        for (Entity entity : world.loadedEntityList) {
            if (id.equals(entity.getUniqueID())) return entity;
        }
        return null;
    }

    private static boolean isReservedPosition(World world, BlockPos pos) {
        return isManagedPosition(world, pos);
    }

    public static boolean cancelAt(World world, BlockPos pos) {
        if (world == null || world.isRemote || pos == null) return false;
        SavedData data = SavedData.get(world);
        List<UUID> operations = new ArrayList<>();
        for (Relocation record : data.snapshot()) {
            if ((record.source.equals(pos) || record.destination.equals(pos)) && !operations.contains(record.operation)) {
                operations.add(record.operation);
            }
        }
        boolean changed = false;
        for (UUID operation : operations) changed |= cancelOperation(world, data, operation);
        return changed;
    }

    public static boolean cancelOwned(World world, UUID owner) {
        if (world == null || world.isRemote || owner == null) return false;
        SavedData data = SavedData.get(world);
        List<UUID> operations = new ArrayList<>();
        for (Relocation record : data.snapshot()) if (owner.equals(record.owner) && !operations.contains(record.operation)) {
            operations.add(record.operation);
        }
        boolean changed = false;
        for (UUID operation : operations) changed |= cancelOperation(world, data, operation);
        return changed;
    }

    private static boolean cancelOperation(World world, SavedData data, UUID operation) {
        boolean changed = false;
        for (Relocation record : data.snapshot()) {
            if (operation.equals(record.operation)) {
                restore(world, data, record);
                changed = true;
            }
        }
        return changed;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void protectBreak(BlockEvent.BreakEvent event) {
        if (event != null && event.getWorld() != null && !event.getWorld().isRemote
                && isManagedPosition(event.getWorld(), event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void protectMobBreak(LivingDestroyBlockEvent event) {
        if (event != null && event.getEntityLiving() != null
                && isManagedPosition(event.getEntityLiving().world, event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void protectExplosion(ExplosionEvent.Detonate event) {
        if (event == null || event.getWorld() == null || event.getWorld().isRemote) return;
        event.getAffectedBlocks().removeIf(pos -> isManagedPosition(event.getWorld(), pos));
    }

    private static boolean intersectsEntity(World world, BlockPos pos) {
        AxisAlignedBB box = new AxisAlignedBB(pos);
        return !world.getEntitiesWithinAABB(Entity.class, box, entity -> entity != null && !entity.isDead).isEmpty();
    }

    private static boolean intersectsAnyEntity(World world, List<BlockPos> positions) {
        for (BlockPos pos : positions) if (intersectsEntity(world, pos)) return true;
        return false;
    }

    /** A cage may replace plants and other non-solid replaceable blocks, like vanilla placement. */
    private static boolean isDestinationAvailable(World world, BlockPos pos, boolean completeOperation) {
        if (world.isAirBlock(pos)) return true;
        if (!completeOperation || world.getTileEntity(pos) != null) return false;
        IBlockState state = world.getBlockState(pos);
        Material material = state.getMaterial();
        return !material.isSolid() && !material.isLiquid() && state.getBlock().isReplaceable(world, pos);
    }

    private static boolean eligibleState(World world, BlockPos pos, IBlockState state,
                                         EntityLivingBase caster, int power, boolean relocation) {
        if (world == null || state == null || pos == null || world.getTileEntity(pos) != null
                || state.getBlock() instanceof BlockContainer || state.getBlock() instanceof BlockFalling
                || state.getMaterial().isLiquid()
                || !state.getMaterial().isSolid()) return false;
        float hardness = state.getBlock().getBlockHardness(state, world, pos);
        if (hardness < 0.0F || hardness > Math.max(2.5F, power * 2.5F)) return false;
        if (!(caster instanceof EntityPlayer)) return true;
        EntityPlayer player = (EntityPlayer) caster;
        return relocation ? ChantBlockPermissions.canRelocateBlock(player, world, pos)
                : ChantBlockPermissions.canTargetBlock(player, world, pos);
    }

    private static final class Plan {
        final World world;
        final List<BlockPos> destinations;
        final List<BlockPos> sources;
        final int power;
        final boolean completeOperation;
        Plan(World world, List<BlockPos> destinations, List<BlockPos> sources, int power,
             boolean completeOperation) {
            this.world = world;
            this.destinations = new ArrayList<>(destinations);
            this.sources = new ArrayList<>(sources);
            this.power = power;
            this.completeOperation = completeOperation;
        }
    }

    private static final class Move {
        final BlockPos source;
        final BlockPos destination;
        final IBlockState state;
        Move(BlockPos source, BlockPos destination, IBlockState state) {
            this.source = source;
            this.destination = destination;
            this.state = state;
        }
    }

    private static final class Relocation {
        final UUID operation;
        final UUID owner;
        final BlockPos source;
        final BlockPos destination;
        final IBlockState state;
        final long startedAt;
        final long durationTicks;
        final int travelTicks;
        final UUID mover;
        final boolean completeOperation;
        boolean active;
        boolean cancelRequested;
        long expiresAt;

        Relocation(UUID operation, UUID owner, BlockPos source, BlockPos destination, IBlockState state,
                   long startedAt, long durationTicks, int travelTicks, UUID mover, boolean completeOperation) {
            this.operation = operation; this.owner = owner; this.source = source; this.destination = destination;
            this.state = state; this.startedAt = startedAt; this.durationTicks = durationTicks;
            this.travelTicks = travelTicks; this.mover = mover; this.completeOperation = completeOperation;
        }

        void activate(long now) { active = true; expiresAt = now + durationTicks; }
    }

    public static final class SavedData extends WorldSavedData {
        private final List<Relocation> records = new ArrayList<>();
        SavedData() { super(DATA_NAME); }
        public SavedData(String name) { super(name); }
        static SavedData get(World world) {
            MapStorage storage = world.getPerWorldStorage();
            SavedData data = (SavedData) storage.getOrLoadData(SavedData.class, DATA_NAME);
            if (data == null) { data = new SavedData(); storage.setData(DATA_NAME, data); }
            return data;
        }
        int size() { return records.size(); }
        List<Relocation> snapshot() { return new ArrayList<>(records); }
        boolean contains(BlockPos pos) {
            for (Relocation record : records) if (record.source.equals(pos) || record.destination.equals(pos)) return true;
            return false;
        }
        boolean containsDestination(BlockPos pos) {
            for (Relocation record : records) if (record.destination.equals(pos)) return true;
            return false;
        }
        void add(Relocation record) { records.add(record); markDirty(); }
        void remove(Relocation record) { if (records.remove(record)) markDirty(); }
        void changed() { markDirty(); }
        Relocation find(UUID operation, UUID mover) {
            for (Relocation record : records) if (operation.equals(record.operation)
                    && mover.equals(record.mover)) return record;
            return null;
        }
        @Override public void readFromNBT(NBTTagCompound tag) {
            records.clear();
            NBTTagList list = tag.getTagList("Relocations", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound entry = list.getCompoundTagAt(i);
                if (!entry.hasUniqueId("Operation") || !entry.hasUniqueId("Owner")
                        || !entry.hasKey("State", Constants.NBT.TAG_COMPOUND)) continue;
                Relocation record = new Relocation(entry.getUniqueId("Operation"), entry.getUniqueId("Owner"),
                        BlockPos.fromLong(entry.getLong("Source")), BlockPos.fromLong(entry.getLong("Destination")),
                        net.minecraft.nbt.NBTUtil.readBlockState(entry.getCompoundTag("State")),
                        entry.getLong("Started"), Math.max(20L, entry.getLong("Duration")),
                        Math.max(0, Math.min(20, entry.getInteger("Travel"))),
                        entry.hasUniqueId("Mover") ? entry.getUniqueId("Mover") : null,
                        entry.getBoolean("CompleteOperation"));
                record.active = entry.getBoolean("Active");
                record.cancelRequested = entry.getBoolean("CancelRequested");
                record.expiresAt = entry.getLong("Expires");
                records.add(record);
                if (records.size() >= MAX_RECORDS) break;
            }
        }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
            NBTTagList list = new NBTTagList();
            for (Relocation record : records) {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setUniqueId("Operation", record.operation);
                entry.setUniqueId("Owner", record.owner);
                entry.setLong("Source", record.source.toLong());
                entry.setLong("Destination", record.destination.toLong());
                entry.setTag("State", net.minecraft.nbt.NBTUtil.writeBlockState(new NBTTagCompound(), record.state));
                entry.setLong("Started", record.startedAt);
                entry.setLong("Duration", record.durationTicks);
                entry.setInteger("Travel", record.travelTicks);
                entry.setBoolean("CompleteOperation", record.completeOperation);
                entry.setBoolean("Active", record.active);
                entry.setBoolean("CancelRequested", record.cancelRequested);
                entry.setLong("Expires", record.expiresAt);
                if (record.mover != null) entry.setUniqueId("Mover", record.mover);
                list.appendTag(entry);
            }
            tag.setTag("Relocations", list);
            return tag;
        }
    }
}
