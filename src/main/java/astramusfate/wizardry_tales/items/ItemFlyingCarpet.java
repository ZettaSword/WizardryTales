package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.entity.mount.EntityFlyingCarpet;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;


/**
 * Item that spawns a Flying Carpet mount when used
 */
public class ItemFlyingCarpet extends Item {

    public ItemFlyingCarpet() {
        this.setMaxStackSize(1);
        this.setCreativeTab(CreativeTabs.TRANSPORTATION);
        this.setUnlocalizedName(WizardryTales.MODID + ":flying_carpet");
        this.setRegistryName(WizardryTales.MODID, "flying_carpet");
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World worldIn, EntityPlayer playerIn, EnumHand handIn) {
        ItemStack itemstack = playerIn.getHeldItem(handIn);
        if (playerIn.isRiding()) return new ActionResult<>(EnumActionResult.PASS, itemstack);
        if (!worldIn.isRemote) {
            EntityFlyingCarpet carpet = new EntityFlyingCarpet(worldIn);
            carpet.setPosition(playerIn.posX, playerIn.posY - 0.15D, playerIn.posZ);
            carpet.rotationYaw = playerIn.rotationYaw;
            if (worldIn.spawnEntity(carpet) && playerIn.startRiding(carpet, true)
                    && !playerIn.capabilities.isCreativeMode) {
                itemstack.shrink(1);
            }
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, itemstack);
    }
}
