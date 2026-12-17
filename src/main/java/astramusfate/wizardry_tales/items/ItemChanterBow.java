package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.registry.TalesTabs;
import net.minecraft.item.ItemBow;

/** Standard bow with a Golden Voice finish. */
public final class ItemChanterBow extends ItemBow {
    public ItemChanterBow() {
        setRegistryName(WizardryTales.MODID, "chanter_bow");
        setUnlocalizedName(WizardryTales.MODID + ":chanter_bow");
        setCreativeTab(TalesTabs.Items);
        setMaxDamage(768);
    }
}
