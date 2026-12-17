package astramusfate.wizardry_tales.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public final class ContainerStash extends Container {
    private final StashInventory stash;

    public ContainerStash(InventoryPlayer inventory, StashInventory stash) {
        this.stash = stash;
        for (int row = 0; row < 12; row++) {
            for (int col = 0; col < 9; col++) addSlotToContainer(new Slot(stash, col + row * 9, 7 + col * 18, 18 + row * 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlotToContainer(new Slot(inventory, col + row * 9 + 9, 7 + col * 18, 254 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlotToContainer(new Slot(inventory, col, 7 + col * 18, 312));
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return true;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack original = ItemStack.EMPTY;
        Slot slot = inventorySlots.get(index);
        if (slot != null && slot.getHasStack()) {
            ItemStack stack = slot.getStack();
            original = stack.copy();
            if (index < 108) {
                if (!mergeItemStack(stack, 108, inventorySlots.size(), true)) return ItemStack.EMPTY;
            } else if (!mergeItemStack(stack, 0, 108, false)) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
            else slot.onSlotChanged();
        }
        return original;
    }

    public StashInventory getStash() { return stash; }
}
