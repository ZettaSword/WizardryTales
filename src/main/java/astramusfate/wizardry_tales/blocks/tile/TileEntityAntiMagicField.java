package astramusfate.wizardry_tales.blocks.tile;

import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.registry.TalesBlocks;
import astramusfate.wizardry_tales.suppression.AntiMagicFieldRegistry;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nonnull;
import java.util.Random;

/** Loaded-chunk index entry for a Silence Obelisk or Spatial Anchor. */
public final class TileEntityAntiMagicField extends TileEntity implements ITickable {
    private static final Random PARTICLES = new Random();

    @Override
    public void onLoad() {
        super.onLoad();
        if (world != null && !world.isRemote) AntiMagicFieldRegistry.register(world, pos);
    }

    @Override
    public void onChunkUnload() {
        if (world != null && !world.isRemote) AntiMagicFieldRegistry.unregister(world, pos);
        super.onChunkUnload();
    }

    @Override
    public void invalidate() {
        if (world != null && !world.isRemote) AntiMagicFieldRegistry.unregister(world, pos);
        super.invalidate();
    }

    @Override
    public void update() {
        if (world == null || !world.isRemote || world.getTotalWorldTime() % 8L != 0L) return;
        boolean obelisk = world.getBlockState(pos).getBlock() == TalesBlocks.silence_obelisk;
        if (obelisk ? !Tales.chanting.silenceObeliskEnabled : !Tales.chanting.spatialAnchorEnabled) return;
        if (obelisk && Tales.chanting.silenceObeliskRequiresRedstone && !world.isBlockPowered(pos)) return;
        if (!obelisk && Tales.chanting.spatialAnchorRequiresRedstone && !world.isBlockPowered(pos)) return;
        int configuredRadius = obelisk ? Tales.chanting.silenceObeliskRadius : Tales.chanting.spatialAnchorRadius;
        if (configuredRadius <= 0) return;
        int radius = Math.max(4, Math.min(64, configuredRadius));
        double angle = world.getTotalWorldTime() * 0.08D + pos.getX() * 2.1D + pos.getZ();
        double x = pos.getX() + 0.5D + Math.cos(angle) * radius;
        double z = pos.getZ() + 0.5D + Math.sin(angle) * radius;
        double y = pos.getY() + 0.4D + PARTICLES.nextDouble() * 1.8D;
        world.spawnParticle(obelisk ? EnumParticleTypes.SPELL_WITCH : EnumParticleTypes.PORTAL,
                x, y, z, 0.0D, 0.015D, 0.0D);
    }
}
