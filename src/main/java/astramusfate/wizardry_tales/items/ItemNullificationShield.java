package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.registry.TalesTabs;
import net.minecraft.item.ItemShield;

/** Vanilla blocking shield with finite durability against magical attacks. */
public final class ItemNullificationShield extends ItemShield {
    public ItemNullificationShield() {
        setRegistryName(WizardryTales.MODID, "nullification_shield");
        setUnlocalizedName(WizardryTales.MODID + ":nullification_shield");
        setCreativeTab(TalesTabs.Items);
        setMaxDamage(420);
    }
}
