package astramusfate.wizardry_tales.spells;

import astramusfate.wizardry_tales.registry.TalesItems;
import electroblob.wizardry.item.ISpellCastingItem;
import electroblob.wizardry.item.ItemScroll;
import electroblob.wizardry.item.ItemSpellBook;
import net.minecraft.item.Item;

/**
 * Utility class to handle spell-item compatibility for Tales spells.
 * This fixes the issue where spells only work with books/scrolls and not wands.
 */
public class SpellItemCompatibility {

    /**
     * Check if an item can cast Tales spells. Tales spells use the Tales book and scroll;
     * other Wizardry casting items such as wands remain compatible.
     *
     * @param item The item to check
     * @return true if the item can cast spells
     */
    public static boolean isItemApplicable(Item item) {
        if (item == TalesItems.tales_book || item == TalesItems.tales_scroll) {
            return true;
        }

        // Keep spell books and scrolls exclusive to Tales so the same spell is not
        // offered twice with both Wizardry's item and the Tales item.
        if (item instanceof ItemSpellBook || item instanceof ItemScroll) {
            return false;
        }

        return item instanceof ISpellCastingItem;
    }
}
