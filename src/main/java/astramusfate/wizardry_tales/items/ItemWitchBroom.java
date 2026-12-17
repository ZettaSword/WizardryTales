package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.entity.mount.EntityWitchBroom;
import astramusfate.wizardry_tales.entity.mount.EntityWitchBroom.BroomTier;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Base item class for Witch's Broom mounts
 */
public class ItemWitchBroom extends Item {

    private final BroomTier tier;

    public ItemWitchBroom(String name, BroomTier tier) {
        this.tier = tier;
        this.setRegistryName(WizardryTales.MODID, name);
        this.setUnlocalizedName(WizardryTales.MODID + ":" + name);
        this.setCreativeTab(CreativeTabs.TRANSPORTATION);
        this.maxStackSize = 1;

        if (tier == BroomTier.DIAMOND) {
            this.setMaxDamage(1500);
        }
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World worldIn, EntityPlayer playerIn, EnumHand handIn) {
        ItemStack itemstack = playerIn.getHeldItem(handIn);
        if (playerIn.isRiding()) return new ActionResult<>(EnumActionResult.PASS, itemstack);
        if (!worldIn.isRemote) {
            EntityWitchBroom broom = new EntityWitchBroom(worldIn,
                    playerIn.posX, playerIn.posY - 0.15D, playerIn.posZ, tier);
            broom.rotationYaw = playerIn.rotationYaw;

            if (tier == BroomTier.DIAMOND && itemstack.hasTagCompound()) {
                NBTTagCompound nbt = itemstack.getTagCompound();
                if (nbt.hasKey("BroomDurability")) {
                    broom.setDurability(nbt.getInteger("BroomDurability"),
                            nbt.getInteger("BroomMaxDurability"));
                }
            }

            if (worldIn.spawnEntity(broom) && playerIn.startRiding(broom, true)
                    && !playerIn.capabilities.isCreativeMode) {
                itemstack.shrink(1);
            }
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, itemstack);
    }

    @Override
    public void addInformation(ItemStack stack, @Nullable World worldIn, List<String> tooltip, net.minecraft.client.util.ITooltipFlag flagIn) {
        super.addInformation(stack, worldIn, tooltip, flagIn);

        switch (tier) {
            case WOODEN:
                tooltip.add(TextFormatting.GRAY + "A basic witch's broom");
                tooltip.add(TextFormatting.GRAY + "Speed: " + TextFormatting.WHITE + "Slow");
                break;
            case GOLDEN:
                tooltip.add(TextFormatting.GOLD + "An enchanted golden broom");
                tooltip.add(TextFormatting.GRAY + "Speed: " + TextFormatting.YELLOW + "Moderate");
                tooltip.add(TextFormatting.GRAY + "Special: " + TextFormatting.YELLOW + "Lucky particles");
                break;
            case IRON:
                tooltip.add(TextFormatting.DARK_GRAY + "A sturdy iron broom");
                tooltip.add(TextFormatting.GRAY + "Speed: " + TextFormatting.WHITE + "Fast");
                tooltip.add(TextFormatting.GRAY + "Special: " + TextFormatting.RED + "Redstone particles");
                break;
            case DIAMOND:
                tooltip.add(TextFormatting.AQUA + "A powerful diamond broom");
                tooltip.add(TextFormatting.GRAY + "Speed: " + TextFormatting.AQUA + "Very Fast");
                tooltip.add(TextFormatting.GRAY + "Special: " + TextFormatting.AQUA + "Instant particles");

                if (stack.hasTagCompound() && stack.getTagCompound().hasKey("BroomDurability")) {
                    int durability = stack.getTagCompound().getInteger("BroomDurability");
                    int maxDurability = stack.getTagCompound().getInteger("BroomMaxDurability");
                    tooltip.add(TextFormatting.GRAY + "Durability: " + TextFormatting.WHITE +
                            durability + "/" + maxDurability);
                } else {
                    tooltip.add(TextFormatting.RED + "Has limited durability!");
                }
                break;
        }

    }

    @Override
    public boolean isDamageable() {
        return tier == BroomTier.DIAMOND;
    }

    @Override
    public int getDamage(ItemStack stack) {
        if (tier == BroomTier.DIAMOND && stack.hasTagCompound()) {
            NBTTagCompound nbt = stack.getTagCompound();
            if (nbt.hasKey("BroomDurability")) {
                int durability = nbt.getInteger("BroomDurability");
                int maxDurability = nbt.getInteger("BroomMaxDurability");
                return maxDurability - durability;
            }
        }
        return 0;
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return tier == BroomTier.DIAMOND && stack.hasTagCompound() &&
                stack.getTagCompound().hasKey("BroomDurability");
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        if (tier == BroomTier.DIAMOND && stack.hasTagCompound()) {
            NBTTagCompound nbt = stack.getTagCompound();
            if (nbt.hasKey("BroomDurability")) {
                int durability = nbt.getInteger("BroomDurability");
                int maxDurability = nbt.getInteger("BroomMaxDurability");
                return 1.0D - ((double) durability / (double) maxDurability);
            }
        }
        return 0.0D;
    }
}
