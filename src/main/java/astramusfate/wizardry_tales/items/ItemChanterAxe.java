package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.registry.TalesTabs;
import net.minecraft.item.ItemAxe;

/** Golden Voice axe. */
public final class ItemChanterAxe extends ItemAxe {
    public ItemChanterAxe() {
        super(ItemChanterToolMaterial.MATERIAL, 6.0F, -3.1F);
        setCreativeTab(TalesTabs.Items);
    }
}
