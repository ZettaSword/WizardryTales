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

    public GuiChantKeyword(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        keywordField = new GuiTextField(0, fontRenderer, width / 2 - 100, height / 2 - 28, 200, 20);
        keywordField.setMaxStringLength(32);
        keywordField.setText(ChantKeyword.getClient());
        keywordField.setFocused(true);
        buttonList.add(new GuiButton(1, width / 2 - 100, height / 2 + 8, 98, 20, "Set word"));
        buttonList.add(new GuiButton(2, width / 2 + 2, height / 2 + 8, 98, 20, "Cancel"));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, "CHANT STARTER WORD", width / 2, height / 2 - 64, 0xFFF1A400);
        drawCenteredString(fontRenderer, "Use one word (letters, numbers, or underscore).", width / 2,
                height / 2 - 46, 0xFFCCCCCC);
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
