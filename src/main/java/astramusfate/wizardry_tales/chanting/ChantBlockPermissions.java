package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.ExplosionRepairData;
import electroblob.wizardry.util.EntityUtils;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;

/** Read-only block permission checks for magical effects that do not actually break blocks. */
public final class ChantBlockPermissions {

    private ChantBlockPermissions() { }

    /**
     * Checks the non-destructive portions of Wizardry's break permission test without calling
     * BlockUtils.canBreakBlock. That method invokes ForgeHooks.onBlockBreakEvent, which sends an
     * AIR block update before posting BreakEvent; that update is only safe when a real break follows.
     */
    public static boolean canTargetBlock(EntityPlayer player, World world, BlockPos pos) {
        if (player == null || world == null || world.isRemote || pos == null
                || !world.isBlockLoaded(pos) || world.isOutsideBuildHeight(pos)
                || !EntityUtils.canDamageBlocks(player, world)
                || !world.isBlockModifiable(player, pos)) return false;

        IBlockState state = world.getBlockState(pos);
        if (!state.getBlock().canEntityDestroy(state, world, pos, player)) return false;

        // Some protection mods use BreakSpeed instead of BreakEvent to deny block interaction.
        if (ForgeEventFactory.getBreakSpeed(player, state, 1.0F, pos) < 0.0F) return false;

        // Fortify cancels BreakEvent to protect the block. Preserve that rule without posting a
        // synthetic BreakEvent, which would also record a fake mining action in other listeners.
        return !ExplosionRepairData.get(world).isFortified(pos, world.getTotalWorldTime());
    }
}
