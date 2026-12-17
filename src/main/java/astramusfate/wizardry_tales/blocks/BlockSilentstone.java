package astramusfate.wizardry_tales.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;

/** Refined Silentstone building block. */
public final class BlockSilentstone extends Block {
    public BlockSilentstone() {
        super(Material.ROCK);
        setHardness(5.0F);
        setResistance(8.0F);
        setSoundType(SoundType.STONE);
    }
}
