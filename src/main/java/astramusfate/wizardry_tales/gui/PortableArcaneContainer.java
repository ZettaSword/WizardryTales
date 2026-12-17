package astramusfate.wizardry_tales.gui;

import electroblob.wizardry.inventory.ContainerArcaneWorkbench;
import electroblob.wizardry.tileentity.TileEntityArcaneWorkbench;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.UUID;

/** Arcane Workbench container backed by a temporary, non-world tile entity. */
public final class PortableArcaneContainer extends ContainerArcaneWorkbench {
    private final UUID owner;
    private boolean returnedItems;

    public PortableArcaneContainer(InventoryPlayer inventory, TileEntityArcaneWorkbench workbench,
                                   EntityPlayer owner) {
        super(inventory, workbench);
        this.owner = owner.getUniqueID();
    }

    public static TileEntityArcaneWorkbench createWorkbench(World world, BlockPos pos) {
        TileEntityArcaneWorkbench workbench = new TileEntityArcaneWorkbench();
        workbench.setWorld(world);
        workbench.setPos(pos);
        return workbench;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return player != null && owner.equals(player.getUniqueID()) && player.isEntityAlive();
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        if (returnedItems || player.world.isRemote || !owner.equals(player.getUniqueID())) return;
        returnedItems = true;

        IInventory workbenchInventory = (IInventory) tileentity;
        for (int slot = 0; slot < workbenchInventory.getSizeInventory(); slot++) {
            ItemStack stack = workbenchInventory.removeStackFromSlot(slot);
            if (!stack.isEmpty() && !player.inventory.addItemStackToInventory(stack)) {
                player.dropItem(stack, false);
            }
        }
    }
}
