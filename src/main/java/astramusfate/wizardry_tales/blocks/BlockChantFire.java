package astramusfate.wizardry_tales.blocks;

import astramusfate.wizardry_tales.events.IgniteVisualManager;
import net.minecraft.block.BlockFire;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/** Fire gameplay for Chanting Ignite with the ordinary fire model suppressed. */
public class BlockChantFire extends BlockFire {
    private static final SoundType EXTINGUISH_SOUND = new SoundType(0.7F, 1.0F,
            SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundEvents.BLOCK_FIRE_EXTINGUISH,
            SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundEvents.BLOCK_FIRE_EXTINGUISH,
            SoundEvents.BLOCK_FIRE_EXTINGUISH);
    // Keep the selectable volume inside its own cell. A taller hidden box
    // intercepted crosshair rays and made unrelated Chanting powers appear
    // to target the wrong block above or behind the flame.
    private static final AxisAlignedBB HITBOX = new AxisAlignedBB(0.10D, 0.0D, 0.10D,
            0.90D, 0.90D, 0.90D);

    public static boolean isChantFire(IBlockState state) {
        return state != null && state.getBlock() instanceof BlockChantFire;
    }

    public BlockChantFire() {
        setHardness(0.0F);
        setResistance(0.0F);
        setLightLevel(1.0F);
    }

    @Override
    public SoundType getSoundType() {
        return EXTINGUISH_SOUND;
    }

    @Override
    public SoundType getSoundType(IBlockState state, World world, BlockPos pos, net.minecraft.entity.Entity entity) {
        return EXTINGUISH_SOUND;
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.INVISIBLE;
    }

    /** A selectable shape for punching, while retaining fire's no-collision behavior. */
    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return HITBOX;
    }

    @Override
    public boolean isCollidable() {
        return true;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return Block.NULL_AABB;
    }

    /** World.isFlammableWithin uses this hook to make nearby entities catch fire. */
    @Override
    public boolean isBurning(IBlockAccess world, BlockPos pos) {
        return true;
    }

    /** A left click extinguishes the magical flame without drops or block collision. */
    @Override
    public void onBlockClicked(World world, BlockPos pos, EntityPlayer player) {
        if (!world.isRemote && world.getBlockState(pos).getBlock() == this) {
            world.setBlockToAir(pos);
        }
    }

    /**
     * Fire blocks emit block light while present. Queue a relight after this
     * block has been replaced so stale light is cleared even when the initial
     * vanilla light check could not run because neighboring chunks were not
     * loaded yet. Also release any persistent-fire record so it cannot put
     * this source back after removal.
     */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        super.breakBlock(world, pos, state);
        if (world != null && !world.isRemote) {
            astramusfate.wizardry_tales.chanting.SecondVoiceWorldRules.releasePersistentFire(world, pos);
            IgniteVisualManager.requestBlockLightRefresh(world, pos);
        }
    }

    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        // The animated Chanting flame renderer owns the appearance at this position.
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        super.updateTick(world, pos, state, random);
        if (world.isRemote || !world.isBlockLoaded(pos)) return;
        // Vanilla fire spread uses this.getDefaultState(), so newly spread
        // magical flames also need their client-side animated overlay.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos nearby = pos.add(dx, dy, dz);
                    if (world.isBlockLoaded(nearby) && isChantFire(world.getBlockState(nearby))) {
                        IgniteVisualManager.ensureBlockVisual(world, nearby, 1);
                    }
                }
            }
        }
    }
}
