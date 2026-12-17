package astramusfate.wizardry_tales.items;

import net.minecraft.item.Item;
import net.minecraftforge.common.util.EnumHelper;

/** Shared tool stats and muted violet inventory tint for Silentstone equipment. */
public final class ItemSilentstoneToolMaterial {
    public static final Item.ToolMaterial MATERIAL = EnumHelper.addToolMaterial(
            "SILENTSTONE", 3, 1680, 8.0F, 3.0F, 12);
    public static final int COLOR = 0x9684A5;

    private ItemSilentstoneToolMaterial() { }
}
