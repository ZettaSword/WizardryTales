package astramusfate.wizardry_tales.blocks;

import astramusfate.wizardry_tales.registry.TalesItems;
import astramusfate.wizardry_tales.registry.TalesTabs;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import java.util.Random;

/** Rare mineable source of Silentstone; independent of Chanting progression. */
public final class BlockSilentstoneOre extends Block {
    public BlockSilentstoneOre() {
        super(Material.ROCK);
        setHardness(3.0F);
        setResistance(5.0F);
        setSoundType(SoundType.STONE);
        setHarvestLevel("pickaxe", 2);
        setCreativeTab(TalesTabs.Items);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return TalesItems.raw_silentstone;
    }

    @Override
    public int quantityDropped(Random random) {
        return 1 + random.nextInt(2);
    }

    @Override
    public int quantityDroppedWithBonus(int fortune, Random random) {
        return Math.min(4, quantityDropped(random) + random.nextInt(Math.max(1, fortune + 1)));
    }
}
