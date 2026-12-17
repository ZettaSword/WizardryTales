package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.registry.TalesTabs;
import net.minecraft.item.ItemPickaxe;

/** Golden Voice pickaxe. */
public final class ItemChanterPickaxe extends ItemPickaxe {
    public ItemChanterPickaxe() {
        super(ItemChanterToolMaterial.MATERIAL);
        setCreativeTab(TalesTabs.Items);
    }
}
