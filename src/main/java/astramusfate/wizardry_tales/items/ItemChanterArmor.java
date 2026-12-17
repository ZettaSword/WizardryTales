package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.registry.TalesTabs;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** Black-and-gold armor worn by dedicated Chanters. */
public final class ItemChanterArmor extends ItemArmor {
    public static final ArmorMaterial MATERIAL = EnumHelper.addArmorMaterial("CHANTER",
            WizardryTales.MODID + ":chanter", 33, new int[]{3, 6, 8, 3}, 24,
            SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, 2.0F);

    public ItemChanterArmor(String name, EntityEquipmentSlot slot) {
        super(MATERIAL, 0, slot);
        setRegistryName(WizardryTales.MODID, name);
        setUnlocalizedName(WizardryTales.MODID + ":" + name);
        setCreativeTab(TalesTabs.Items);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               net.minecraft.client.util.ITooltipFlag flag) {
        int percent = (int) Math.round(Tales.chanting.chanterArmorManaCostReductionPerPiece * 100.0D);
        tooltip.add(TextFormatting.GOLD + I18n.format("item.wizardry_tales:chanter_set_bonus", percent));
    }
}
