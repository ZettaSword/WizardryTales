package astramusfate.wizardry_tales.worldgen;

import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.registry.TalesBlocks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.Random;

/** Rare Overworld ore, available through normal mining rather than Chanting. */
public final class WorldGenSilentstone implements IWorldGenerator {
    private final WorldGenMinable vein = new WorldGenMinable(TalesBlocks.silentstone_ore.getDefaultState(), 3,
            state -> state.getBlock() == Blocks.STONE);

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world,
                         IChunkGenerator chunkGenerator, IChunkProvider chunkProvider) {
        if (!Tales.chanting.antiChantingEnabled || world.provider.getDimension() != 0) return;
        int veins = Math.max(0, Math.min(8, Tales.chanting.silentstoneVeinsPerChunk));
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        for (int i = 0; i < veins; i++) {
            int x = baseX + random.nextInt(16);
            int y = 8 + random.nextInt(40);
            int z = baseZ + random.nextInt(16);
            vein.generate(world, random, new BlockPos(x, y, z));
        }
    }
}
