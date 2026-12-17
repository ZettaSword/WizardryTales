package astramusfate.wizardry_tales.blocks;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.registry.TalesItems;
import astramusfate.wizardry_tales.registry.TalesTabs;
import astramusfate.wizardry_tales.blocks.tile.TileEntityCandle;
import astramusfate.wizardry_tales.data.cap.Soul;
import astramusfate.wizardry_tales.api.Solver;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemPotion;
import net.minecraft.init.Items;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/**
 * Single yellow candle block that decreases mana cost in area
 * Creates light and particle effects
 * Only supports single candles - no stacking
 * Limited to maximum of 10 effective candles per area (client requirement)
 */
public class BlockCandle extends Block {
    protected static final AxisAlignedBB CANDLE_AABB = new AxisAlignedBB(0.375D, 0.0D, 0.375D, 0.625D, 0.4375D, 0.625D);

    private static final int EFFECT_RANGE = 8;
    private static final int MAX_EFFECTIVE_CANDLES = 10;
    private static final float BASE_REDUCTION = 0.03f;

    public BlockCandle() {
        super(Material.CIRCUITS);
        this.setHardness(0.2F);
        this.setResistance(0.5F);
        this.setSoundType(SoundType.WOOD);
        this.setLightLevel(0.9375F);
        this.setCreativeTab(TalesTabs.Items);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return CANDLE_AABB;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }


    /**
     * Get the mana cost reduction for a single candle
     *
     * @return Mana cost reduction percentage
     */
    public float getManaCostReduction() {
        return BASE_REDUCTION;
    }

    /**
     * Apply mana cost reduction to players in range
     * Called from the EventsHandler class
     * Enforces the 10-candle maximum limit
     *
     * @param world    The world
     * @param pos      Player position
     * @param player   Player to apply effect to
     * @param manaCost Original mana cost
     * @return Reduced mana cost
     */
    public static float applyManaCostReduction(World world, BlockPos pos, EntityPlayer player, float manaCost) {
        float totalReduction = 0.0f;
        int candlesFound = 0;

        for (BlockPos checkPos : BlockPos.getAllInBox(
                pos.add(-EFFECT_RANGE, -EFFECT_RANGE, -EFFECT_RANGE),
                pos.add(EFFECT_RANGE, EFFECT_RANGE, EFFECT_RANGE))) {

            if (pos.distanceSq(checkPos) <= EFFECT_RANGE * EFFECT_RANGE) {
                IBlockState state = world.getBlockState(checkPos);
                if (state.getBlock() instanceof BlockCandle) {
                    candlesFound++;

                    if (candlesFound <= MAX_EFFECTIVE_CANDLES) {
                        BlockCandle candle = (BlockCandle) state.getBlock();
                        totalReduction += candle.getManaCostReduction();
                    }
                }
            }
        }

        totalReduction = Math.min(totalReduction, 0.5f);
        return Math.max(manaCost * 0.1f, manaCost * (1.0f - totalReduction));
    }

    @Override
    public boolean onBlockActivated(World worldIn, BlockPos pos, IBlockState state, EntityPlayer playerIn,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack held = playerIn.getHeldItem(hand);
        if (held.isEmpty() || !(held.getItem() instanceof ItemPotion)) return false;

        List<PotionEffect> effects = PotionUtils.getEffectsFromStack(held);
        if (effects.isEmpty()) return false;
        if (worldIn.isRemote) return true;

        TileEntity tile = worldIn.getTileEntity(pos);
        if (!(tile instanceof TileEntityCandle)) return false;
        ((TileEntityCandle) tile).setEffects(effects);

        if (!playerIn.capabilities.isCreativeMode) {
            held.shrink(1);
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (held.isEmpty()) playerIn.setHeldItem(hand, bottle);
            else if (!playerIn.inventory.addItemStackToInventory(bottle)) playerIn.dropItem(bottle, false);
        }
        return true;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileEntityCandle();
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos) {
        return worldIn.getBlockState(pos.down()).isSideSolid(worldIn, pos.down(), EnumFacing.UP);
    }

    @Override
    public void neighborChanged(IBlockState state, World worldIn, BlockPos pos, Block blockIn, BlockPos fromPos) {
        if (!this.canPlaceBlockAt(worldIn, pos)) {
            this.dropBlockAsItem(worldIn, pos, state, 0);
            worldIn.setBlockToAir(pos);
        }
    }

    @Override
    public ItemStack getItem(World worldIn, BlockPos pos, IBlockState state) {
        return new ItemStack(this, 1, 0);
    }

    @Override
    public void getDrops(net.minecraft.util.NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        drops.add(new ItemStack(this, 1, 0));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World worldIn, BlockPos pos, Random rand) {
        double xOffset = 0.5 + (rand.nextDouble() - 0.5) * 0.1;
        double zOffset = 0.5 + (rand.nextDouble() - 0.5) * 0.1;
        // The crossed sprite fills most of the block height, even though the
        // collision box is short. Keep the flame above the wick at its tip.
        double yOffset = 0.94 + (rand.nextDouble() - 0.5) * 0.02;

        worldIn.spawnParticle(EnumParticleTypes.FLAME,
                pos.getX() + xOffset,
                pos.getY() + yOffset,
                pos.getZ() + zOffset,
                0.0D, 0.0D, 0.0D);
    }

    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getBlockLayer() {
        return BlockRenderLayer.CUTOUT;
    }
}
