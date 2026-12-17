package astramusfate.wizardry_tales.gui;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.text.TextComponentTranslation;

public final class GuiStash extends GuiContainer {
    public GuiStash(InventoryPlayer inventory, StashInventory stash) {
        super(new ContainerStash(inventory, stash));
        xSize = 176;
        ySize = 334;
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString("Stash", 8, 5, 0x404040);
        fontRenderer.drawString(new TextComponentTranslation("container.inventory").getUnformattedText(), 8, 240, 0x404040);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        drawDefaultBackground();
        int left = (width - xSize) / 2;
        int top = (height - ySize) / 2;
        for (int row = 0; row < 12; row++) {
            for (int col = 0; col < 9; col++) drawSlot(left + 7 + col * 18, top + 18 + row * 18);
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) drawSlot(left + 7 + col * 18, top + 254 + row * 18);
        }
        for (int col = 0; col < 9; col++) drawSlot(left + 7 + col * 18, top + 312);
    }

    private void drawSlot(int x, int y) {
        drawRect(x, y, x + 18, y + 18, 0xFF373737);
        drawRect(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
        drawRect(x + 1, y + 1, x + 17, y + 2, 0xFFC6C6C6);
        drawRect(x + 1, y + 1, x + 2, y + 17, 0xFFC6C6C6);
        drawRect(x + 2, y + 16, x + 17, y + 17, 0xFF555555);
        drawRect(x + 16, y + 2, x + 17, y + 16, 0xFF555555);
    }
}
