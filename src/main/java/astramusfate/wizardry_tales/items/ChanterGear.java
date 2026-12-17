package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.registry.TalesItems;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Server-side set bonus shared by ChantWorker's mana-cost calculation. */
public final class ChanterGear {
    private ChanterGear() { }

    public static double manaCostMultiplier(EntityPlayer player) {
        if (player == null) return 1.0D;

        double reduction = 0.0D;
        reduction += worn(player, EntityEquipmentSlot.HEAD, TalesItems.chanter_helmet)
                ? Tales.chanting.chanterArmorManaCostReductionPerPiece : 0.0D;
        reduction += worn(player, EntityEquipmentSlot.CHEST, TalesItems.chanter_chestplate)
                ? Tales.chanting.chanterArmorManaCostReductionPerPiece : 0.0D;
        reduction += worn(player, EntityEquipmentSlot.LEGS, TalesItems.chanter_leggings)
                ? Tales.chanting.chanterArmorManaCostReductionPerPiece : 0.0D;
        reduction += worn(player, EntityEquipmentSlot.FEET, TalesItems.chanter_boots)
                ? Tales.chanting.chanterArmorManaCostReductionPerPiece : 0.0D;
        if (is(player.getHeldItemOffhand(), TalesItems.chanter_shield)) {
            reduction += Tales.chanting.chanterShieldManaCostReduction;
        }

        // Keep even heavily customized server values from making Chanting free.
        return 1.0D - Math.min(0.50D, Math.max(0.0D, reduction));
    }

    private static boolean worn(EntityPlayer player, EntityEquipmentSlot slot, Item expected) {
        return is(player.getItemStackFromSlot(slot), expected);
    }

    private static boolean is(ItemStack stack, Item expected) {
        return expected != null && !stack.isEmpty() && stack.getItem() == expected;
    }
}
