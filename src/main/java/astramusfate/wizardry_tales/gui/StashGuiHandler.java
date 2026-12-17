package astramusfate.wizardry_tales.gui;

import astramusfate.wizardry_tales.WizardryTales;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import electroblob.wizardry.tileentity.TileEntityArcaneWorkbench;
import net.minecraftforge.fml.common.network.IGuiHandler;

public final class StashGuiHandler implements IGuiHandler {
    public static final int GUI_ID = 104;
    public static final int PORTABLE_ARCANE_ID = 105;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == GUI_ID) return new ContainerStash(player.inventory, new StashInventory(player));
        if (id == PORTABLE_ARCANE_ID) {
            TileEntityArcaneWorkbench workbench = PortableArcaneContainer.createWorkbench(world, new BlockPos(x, y, z));
            return new PortableArcaneContainer(player.inventory, workbench, player);
        }
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == GUI_ID) {
            ContainerStash container = new ContainerStash(player.inventory, new StashInventory(player));
            return WizardryTales.proxy.createStashGui(player, container);
        }
        if (id == PORTABLE_ARCANE_ID) {
            TileEntityArcaneWorkbench workbench = PortableArcaneContainer.createWorkbench(world, new BlockPos(x, y, z));
            return WizardryTales.proxy.createPortableArcaneGui(player, workbench);
        }
        return null;
    }
}
