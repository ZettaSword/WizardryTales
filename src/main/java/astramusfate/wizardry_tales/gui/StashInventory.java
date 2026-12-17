package astramusfate.wizardry_tales.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.NonNullList;

/** Player-bound 108-slot stash saved in the player's persistent Forge data. */
public final class StashInventory extends InventoryBasic {
    public static final String DATA_KEY = "wizardry_tales_open_stash";
    private final EntityPlayer player;
    private boolean loading;

    public StashInventory(EntityPlayer player) {
        super("Wizardry Tales Stash", false, 108);
        this.player = player;
        this.loading = true;
        NBTTagCompound persisted = getPersisted(player);
        if (persisted.hasKey(DATA_KEY, 10)) {
            NonNullList<ItemStack> loaded = NonNullList.withSize(getSizeInventory(), ItemStack.EMPTY);
            ItemStackHelper.loadAllItems(persisted.getCompoundTag(DATA_KEY), loaded);
            for (int i = 0; i < loaded.size(); i++) setInventorySlotContents(i, loaded.get(i));
        }
        this.loading = false;
    }

    private NonNullList<ItemStack> copyBackingList() {
        NonNullList<ItemStack> list = NonNullList.withSize(getSizeInventory(), ItemStack.EMPTY);
        for (int i = 0; i < getSizeInventory(); i++) list.set(i, getStackInSlot(i));
        return list;
    }

    @Override
    public void markDirty() {
        super.markDirty();
        if (loading || player.world.isRemote) return;
        getPersisted(player).setTag(DATA_KEY, ItemStackHelper.saveAllItems(new NBTTagCompound(), copyBackingList()));
    }

    private static NBTTagCompound getPersisted(EntityPlayer player) {
        NBTTagCompound root = player.getEntityData();
        if (!root.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)) {
            root.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        return root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }
}
