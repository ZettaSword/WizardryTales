package astramusfate.wizardry_tales.events;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Spreads area Break casts across world ticks to avoid a single large block-removal spike. */
public final class ChantBlockBreakManager {
    private static final int BLOCKS_PER_WORLD_TICK = 4;
    private static final Map<World, Deque<PendingBlock>> PENDING = new WeakHashMap<>();

    private ChantBlockBreakManager() { }

    public static List<PendingBlock> collect(World world, List<BlockPos> positions, float power) {
        List<PendingBlock> targets = new ArrayList<>();
        if (world == null || world.isRemote || positions == null) return targets;
        Set<BlockPos> seen = new HashSet<>();
        for (BlockPos candidate : positions) {
            if (candidate == null) continue;
            BlockPos pos = candidate.toImmutable();
            if (!seen.add(pos) || !canBreak(world, pos, power)) continue;
            targets.add(new PendingBlock(pos, world.getBlockState(pos), power));
        }
        return targets;
    }

    public static void enqueue(World world, List<PendingBlock> targets) {
        if (world == null || world.isRemote || targets == null || targets.isEmpty()) return;
        Deque<PendingBlock> queue = PENDING.get(world);
        if (queue == null) {
            queue = new ArrayDeque<>();
            PENDING.put(world, queue);
        }
        queue.addAll(targets);
    }

    public static void tickWorld(World world) {
        if (world == null || world.isRemote) return;
        Deque<PendingBlock> queue = PENDING.get(world);
        if (queue == null) return;
        for (int i = 0; i < BLOCKS_PER_WORLD_TICK && !queue.isEmpty(); i++) {
            PendingBlock target = queue.removeFirst();
            if (!world.isBlockLoaded(target.pos)) continue;
            IBlockState current = world.getBlockState(target.pos);
            if (!target.state.equals(current) || !canBreak(world, target.pos, target.power)) continue;
            world.destroyBlock(target.pos, true);
        }
        if (queue.isEmpty()) PENDING.remove(world);
    }

    private static boolean canBreak(World world, BlockPos pos, float power) {
        if (!world.isBlockLoaded(pos) || world.isAirBlock(pos)) return false;
        Block block = world.getBlockState(pos).getBlock();
        if (block == Blocks.BEDROCK || block == Blocks.COMMAND_BLOCK
                || block == Blocks.REPEATING_COMMAND_BLOCK || block == Blocks.CHAIN_COMMAND_BLOCK) return false;
        return block != Blocks.OBSIDIAN || power >= 3.0F;
    }

    public static final class PendingBlock {
        private final BlockPos pos;
        private final IBlockState state;
        private final float power;

        private PendingBlock(BlockPos pos, IBlockState state, float power) {
            this.pos = pos;
            this.state = state;
            this.power = power;
        }
    }
}
