package astramusfate.wizardry_tales.suppression;

import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.registry.TalesBlocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Efficient index of anti-magic fields in currently loaded chunks. */
public final class AntiMagicFieldRegistry {
    private static final Map<World, Map<Long, Set<BlockPos>>> FIELDS = new WeakHashMap<>();

    private AntiMagicFieldRegistry() { }

    public static void register(World world, BlockPos pos) {
        if (world == null || world.isRemote || pos == null) return;
        Map<Long, Set<BlockPos>> chunks = FIELDS.get(world);
        if (chunks == null) {
            chunks = new HashMap<>();
            FIELDS.put(world, chunks);
        }
        long key = ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
        Set<BlockPos> positions = chunks.get(key);
        if (positions == null) {
            positions = new HashSet<>();
            chunks.put(key, positions);
        }
        positions.add(pos.toImmutable());
    }

    public static void unregister(World world, BlockPos pos) {
        if (world == null || pos == null) return;
        Map<Long, Set<BlockPos>> chunks = FIELDS.get(world);
        if (chunks == null) return;
        long key = ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
        Set<BlockPos> positions = chunks.get(key);
        if (positions != null) {
            positions.remove(pos);
            if (positions.isEmpty()) chunks.remove(key);
        }
        if (chunks.isEmpty()) FIELDS.remove(world);
    }

    public static boolean blocksChanting(World world, BlockPos target) {
        return isInsideField(world, target, false);
    }

    public static boolean blocksTransportation(World world, BlockPos target) {
        return isInsideField(world, target, true);
    }

    /**
     * @param includeSpatialAnchors when true, both block types stop transport;
     *                               when false, only Silence Obelisks suppress Chanting.
     */
    private static boolean isInsideField(World world, BlockPos target, boolean includeSpatialAnchors) {
        if (world == null || world.isRemote || target == null || !Tales.chanting.antiChantingEnabled) return false;
        Map<Long, Set<BlockPos>> chunks = FIELDS.get(world);
        if (chunks == null || chunks.isEmpty()) return false;

        int maximumRadius = Tales.chanting.silenceObeliskEnabled
                ? Math.max(0, Tales.chanting.silenceObeliskRadius) : 0;
        if (includeSpatialAnchors && Tales.chanting.spatialAnchorEnabled) maximumRadius = Math.max(maximumRadius,
                Math.max(0, Tales.chanting.spatialAnchorRadius));
        int chunkRange = maximumRadius / 16 + 1;
        int targetChunkX = target.getX() >> 4;
        int targetChunkZ = target.getZ() >> 4;
        double tx = target.getX() + 0.5D;
        double ty = target.getY() + 0.5D;
        double tz = target.getZ() + 0.5D;

        for (int cx = targetChunkX - chunkRange; cx <= targetChunkX + chunkRange; cx++) {
            for (int cz = targetChunkZ - chunkRange; cz <= targetChunkZ + chunkRange; cz++) {
                Set<BlockPos> positions = chunks.get(ChunkPos.asLong(cx, cz));
                if (positions == null) continue;
                for (BlockPos fieldPos : positions) {
                    if (!world.isBlockLoaded(fieldPos)) continue;
                    net.minecraft.block.Block block = world.getBlockState(fieldPos).getBlock();
                    boolean obelisk = block == TalesBlocks.silence_obelisk;
                    if (obelisk && !Tales.chanting.silenceObeliskEnabled) continue;
                    if (obelisk && Tales.chanting.silenceObeliskRequiresRedstone
                            && !world.isBlockPowered(fieldPos)) continue;
                    boolean anchor = block == TalesBlocks.spatial_anchor;
                    if (!obelisk && (!includeSpatialAnchors || !anchor || !Tales.chanting.spatialAnchorEnabled)) continue;
                    if (anchor && Tales.chanting.spatialAnchorRequiresRedstone && !world.isBlockPowered(fieldPos)) continue;
                    int radius = obelisk ? Tales.chanting.silenceObeliskRadius : Tales.chanting.spatialAnchorRadius;
                    radius = Math.max(0, Math.min(64, radius));
                    // A zero radius disables the field; it should not block the
                    // single block position at its centre by accident.
                    if (radius == 0) continue;
                    double dx = tx - fieldPos.getX() - 0.5D;
                    double dy = ty - fieldPos.getY() - 0.5D;
                    double dz = tz - fieldPos.getZ() - 0.5D;
                    if (dx * dx + dy * dy + dz * dz <= (double) radius * radius) return true;
                }
            }
        }
        return false;
    }
}
