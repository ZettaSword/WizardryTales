package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** Supplies per-position ice-like friction without changing a block's global properties. */
public final class FrostCoatingSlipperiness {
    private FrostCoatingSlipperiness() { }

    public static float getSlipperiness(Block block, IBlockState state, IBlockAccess access,
                                        BlockPos pos, Entity entity) {
        float original = block.getSlipperiness(state, access, pos, entity);
        if (!(access instanceof World) || !WizardryTales.proxy.isFrostCoated((World) access, pos)) return original;
        double configured = Tales.chanting.frostSlipperiness;
        if (Double.isNaN(configured) || Double.isInfinite(configured)) configured = 0.98D;
        float frosted = (float) Math.max(0.6D, Math.min(0.999D, configured));
        return Math.max(original, frosted);
    }
}
