package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.registry.TalesTabs;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.init.SoundEvents;
import net.minecraftforge.common.util.EnumHelper;

/** Silentstone armor. Its anti-magic behavior is handled server-side by AntiMagicProtection. */
public final class ItemSilentstoneArmor extends ItemArmor {
    public static final ArmorMaterial MATERIAL = EnumHelper.addArmorMaterial("SILENTSTONE",
            WizardryTales.MODID + ":silentstone", 28, new int[]{3, 8, 6, 3}, 12,
            SoundEvents.ITEM_ARMOR_EQUIP_IRON, 1.0F);

    public ItemSilentstoneArmor(String name, EntityEquipmentSlot slot) {
        super(MATERIAL, 0, slot);
        setRegistryName(WizardryTales.MODID, name);
        setUnlocalizedName(WizardryTales.MODID + ":" + name);
        setCreativeTab(TalesTabs.Items);
    }
}
