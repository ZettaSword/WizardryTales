package astramusfate.wizardry_tales.gui;

import astramusfate.wizardry_tales.chanting.ChantKeyword;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketSetChantKeyword;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.text.TextComponentString;

import java.io.IOException;

/** Small editor opened from the Chanting Codex for the player's chant starter word. */
public final class GuiChantKeyword extends GuiScreen {
    private final GuiScreen parent;
    private GuiTextField keywordField;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    public GuiChantKeyword(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        panelWidth = Math.min(500, Math.max(280, width - 24));
        panelHeight = Math.min(180, Math.max(140, height - 16));
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        keywordField = new ChantingUiStyle.TextField(0, fontRenderer, width / 2 - 110,
                panelY + 55, 220, 22);
        keywordField.setMaxStringLength(32);
        keywordField.setText(ChantKeyword.getClient());
        keywordField.setFocused(true);
        buttonList.add(new ChantingUiStyle.Button(1, width / 2 - 105, panelY + 94, 100, 22, "Set word"));
        buttonList.add(new ChantingUiStyle.Button(2, width / 2 + 5, panelY + 94, 100, 22, "Cancel"));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        ChantingUiStyle.drawBackdrop(width, height);
        ChantingUiStyle.drawPanel(panelX, panelY, panelWidth, panelHeight, ChantingUiStyle.BACKGROUND);
        ChantingUiStyle.centered("CHANT STARTER WORD", width / 2, panelY + 9, ChantingUiStyle.GOLD);
        ChantingUiStyle.centered("Use one word (letters, numbers, or underscore).", width / 2,
                panelY + 28, ChantingUiStyle.MUTED);
        keywordField.drawTextBox();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 1) saveKeyword();
        else if (button.id == 2) mc.displayGuiScreen(parent);
    }

    private void saveKeyword() {
        String keyword = ChantKeyword.normalize(keywordField.getText());
        if (keyword == null) {
            mc.player.sendMessage(new TextComponentString("Use 1-32 letters, numbers, or underscores."));
            return;
        }
        ChantKeyword.setClient(keyword);
        if (mc.getConnection() != null) PacketMagic.net.sendToServer(new PacketSetChantKeyword(keyword));
        mc.displayGuiScreen(parent);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        keywordField.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1) {
            mc.displayGuiScreen(parent);
            return;
        }
        if (keyCode == 28 || keyCode == 156) {
            saveKeyword();
            return;
        }
        keywordField.textboxKeyTyped(typedChar, keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
