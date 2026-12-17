package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.registry.TalesTabs;
import net.minecraft.item.ItemPickaxe;

/** Silentstone pickaxe with the shared Silentstone tool material. */
public final class ItemSilentstonePickaxe extends ItemPickaxe {
    public ItemSilentstonePickaxe() {
        super(ItemSilentstoneToolMaterial.MATERIAL);
        setCreativeTab(TalesTabs.Items);
    }
}
