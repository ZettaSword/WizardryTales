package astramusfate.wizardry_tales.items;

import net.minecraft.item.Item;
import net.minecraftforge.common.util.EnumHelper;

/** Shared durability, harvest level, and Golden Voice tint for Chanter tools. */
public final class ItemChanterToolMaterial {
    public static final Item.ToolMaterial MATERIAL = EnumHelper.addToolMaterial(
            "CHANTER", 3, 1600, 8.0F, 3.0F, 24);
    public static final int COLOR = 0xF1A400;

    private ItemChanterToolMaterial() { }
}
