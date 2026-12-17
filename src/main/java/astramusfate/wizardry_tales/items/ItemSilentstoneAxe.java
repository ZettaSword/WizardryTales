package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.registry.TalesTabs;
import net.minecraft.item.ItemAxe;

/** Silentstone axe with the shared Silentstone tool material. */
public final class ItemSilentstoneAxe extends ItemAxe {
    public ItemSilentstoneAxe() {
        super(ItemSilentstoneToolMaterial.MATERIAL, 6.5F, -3.0F);
        setCreativeTab(TalesTabs.Items);
    }
}
