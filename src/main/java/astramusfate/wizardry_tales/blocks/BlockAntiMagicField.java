package astramusfate.wizardry_tales.blocks;

import astramusfate.wizardry_tales.blocks.tile.TileEntityAntiMagicField;
import astramusfate.wizardry_tales.registry.TalesTabs;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/** Shared solid block implementation for Silentstone field structures. */
public final class BlockAntiMagicField extends BlockContainer {
    public BlockAntiMagicField(float hardness, float resistance) {
        super(Material.ROCK);
        setHardness(hardness);
        setResistance(resistance);
        setSoundType(SoundType.STONE);
        setCreativeTab(TalesTabs.Items);
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return true;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityAntiMagicField();
    }
}
