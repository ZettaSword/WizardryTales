package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.registry.TalesTabs;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemShield;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

/** Vanilla shield with the Golden Voice crest and added enchantability. */
public final class ItemChanterShield extends ItemShield {
    public ItemChanterShield() {
        setRegistryName(WizardryTales.MODID, "chanter_shield");
        setUnlocalizedName(WizardryTales.MODID + ":chanter_shield");
        setCreativeTab(TalesTabs.Items);
        setMaxDamage(560);
    }

    @Override
    public int getItemEnchantability() {
        return 16;
    }

    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               net.minecraft.client.util.ITooltipFlag flag) {
        int percent = (int) Math.round(Tales.chanting.chanterShieldManaCostReduction * 100.0D);
        tooltip.add(TextFormatting.GOLD + I18n.format("item.wizardry_tales:chanter_shield_bonus", percent));
    }
}
