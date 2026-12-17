package astramusfate.wizardry_tales.chanting;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;

/** Applies position-specific frost resistance after the block's normal Forge resistance hook. */
public final class FrostBlastResistance {
    private FrostBlastResistance() { }

    public static float entityResistance(Object receiver, Object explosion, Object world,
                                         Object pos, Object state) {
        if (!(receiver instanceof Entity) || !(explosion instanceof Explosion)
                || !(world instanceof World) || !(pos instanceof BlockPos)
                || !(state instanceof IBlockState)) return 0.0F;
        float base = ((Entity) receiver).getExplosionResistance((Explosion) explosion,
                (World) world, (BlockPos) pos, (IBlockState) state);
        return apply((World) world, (BlockPos) pos, base);
    }

    public static float blockResistance(Object receiver, Object world, Object pos,
                                        Object exploder, Object explosion) {
        if (!(receiver instanceof Block) || !(world instanceof World) || !(pos instanceof BlockPos)
                || !(explosion instanceof Explosion)) return 0.0F;
        float base = ((Block) receiver).getExplosionResistance((World) world, (BlockPos) pos,
                exploder instanceof Entity ? (Entity) exploder : null, (Explosion) explosion);
        return apply((World) world, (BlockPos) pos, base);
    }

    private static float apply(World world, BlockPos pos, float base) {
        if (world == null || pos == null || world.isRemote || !(base > 0.0F)
                || Float.isInfinite(base) || Float.isNaN(base)) return base;
        double reduction = FrostCoatingManager.blastResistanceReduction(world, pos);
        if (reduction <= 0.0D) return base;
        return (float) (base * Math.max(0.10D, 1.0D - reduction));
    }
}
