package astramusfate.wizardry_tales.gui;

import astramusfate.wizardry_tales.client.VoiceChantClient;
import astramusfate.wizardry_tales.client.VoiceChantTriggers;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** In-game editor for local spoken phrase to chant bindings. */
public final class GuiVoiceTriggers extends GuiScreen {
    private static final int AMBER = 0xFFF1A400;
    private static final int PANEL = 0xFF202328;
    private static final int ROW = 0xFF292D33;
    private final GuiScreen parent;
    private final List<VoiceChantTriggers.Binding> bindings = new ArrayList<>();
    private GuiTextField phraseField;
    private GuiTextField chantField;
    private int selected = -1;
    private int scroll;
    private int listX, listY, listW, listH, rightX, rightW, footerY;
    private String message = "Select a phrase, or choose New to add one.";

    public GuiVoiceTriggers(GuiScreen parent) { this.parent = parent; }

    @Override public void initGui() {
        Keyboard.enableRepeatEvents(true);
        int margin = Math.max(12, width / 48);
        listX = margin;
        listY = 48;
        listW = Math.max(150, width * 43 / 100);
        rightX = listX + listW + margin;
        rightW = Math.max(120, width - rightX - margin);
        footerY = height - 29;
        listH = Math.max(90, footerY - listY - 12);
        int fieldHeight = 20;
        phraseField = new GuiTextField(0, fontRenderer, rightX, 76, rightW, fieldHeight);
        phraseField.setMaxStringLength(80);
        phraseField.setTextColor(0xFFE7E9ED);
        chantField = new GuiTextField(1, fontRenderer, rightX, 128, rightW, fieldHeight);
        chantField.setMaxStringLength(256);
        chantField.setTextColor(0xFFE7E9ED);

        buttonList.clear();
        int gap = 4;
        int buttonW = (width - margin * 2 - gap * 4) / 5;
        buttonList.add(new GuiButton(1, margin, footerY, buttonW, 20, "New"));
        buttonList.add(new GuiButton(2, margin + buttonW + gap, footerY, buttonW, 20, "Save"));
        buttonList.add(new GuiButton(3, margin + (buttonW + gap) * 2, footerY, buttonW, 20, "Delete"));
        buttonList.add(new GuiButton(4, margin + (buttonW + gap) * 3, footerY, buttonW, 20, "Test"));
        buttonList.add(new GuiButton(5, margin + (buttonW + gap) * 4, footerY, buttonW, 20, "Back"));
        reloadBindings();
        updateButtons();
    }

    private void reloadBindings() {
        bindings.clear();
        bindings.addAll(VoiceChantTriggers.bindings());
        if (selected >= bindings.size()) selected = bindings.size() - 1;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, bindings.size() - visibleRows())));
    }

    private int visibleRows() { return Math.max(1, (listH - 26) / 35); }

    private void updateButtons() {
        if (buttonList.size() < 5) return;
        buttonList.get(2).enabled = selected >= 0 && selected < bindings.size();
        String saved = null;
        if (phraseField != null) {
            String phrase = VoiceChantTriggers.normalizeForLookup(phraseField.getText());
            for (VoiceChantTriggers.Binding binding : bindings) {
                if (binding.phrase.equals(phrase)) { saved = binding.chant; break; }
            }
        }
        buttonList.get(3).enabled = saved != null && chantField != null && saved.equals(chantField.getText().trim())
                && !VoiceChantClient.isIncantationTestRunning();
    }

    private void select(int index) {
        selected = index;
        if (index >= 0 && index < bindings.size()) {
            VoiceChantTriggers.Binding binding = bindings.get(index);
            phraseField.setText(binding.phrase);
            chantField.setText(binding.chant);
            message = "Edit the phrase or chant, then press Save.";
        } else {
            phraseField.setText("");
            chantField.setText("");
            message = "Enter a spoken English phrase and its exact chant text.";
        }
        updateButtons();
    }

    @Override protected void actionPerformed(GuiButton button) {
        if (button.id == 1) {
            select(-1);
            phraseField.setFocused(true);
        } else if (button.id == 2) {
            saveBinding();
        } else if (button.id == 3) {
            deleteBinding();
        } else if (button.id == 4) {
            VoiceChantClient.testIncantation(phraseField.getText());
            message = "Speak the selected phrase. This check never casts the chant.";
            updateButtons();
        } else if (button.id == 5) {
            VoiceChantClient.cancelIncantationTest();
            mc.displayGuiScreen(parent);
        }
    }

    private void saveBinding() {
        String oldPhrase = selected >= 0 && selected < bindings.size() ? bindings.get(selected).phrase : null;
        try {
            VoiceChantTriggers.updateBinding(oldPhrase, phraseField.getText(), chantField.getText());
            String savedPhrase = VoiceChantTriggers.normalizeForLookup(phraseField.getText());
            reloadBindings();
            selected = -1;
            for (int i = 0; i < bindings.size(); i++) {
                if (bindings.get(i).phrase.equals(savedPhrase)) { selected = i; break; }
            }
            if (selected >= 0) {
                phraseField.setText(bindings.get(selected).phrase);
                chantField.setText(bindings.get(selected).chant);
            }
            message = "Saved to config/wizardry_tales_voice_triggers.txt. Changes apply to the next voice capture.";
        } catch (IllegalArgumentException error) {
            message = error.getMessage();
        } catch (IOException error) {
            message = "Could not save the trigger file: " + error.getMessage();
        }
        updateButtons();
    }

    private void deleteBinding() {
        if (selected < 0 || selected >= bindings.size()) return;
        String removed = bindings.get(selected).phrase;
        try {
            VoiceChantTriggers.removeBinding(removed);
            selected = -1;
            reloadBindings();
            phraseField.setText("");
            chantField.setText("");
            message = "Deleted '" + removed + "' and updated the trigger TXT file.";
        } catch (IOException error) {
            message = "Could not save the trigger file: " + error.getMessage();
        }
        updateButtons();
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        phraseField.mouseClicked(mouseX, mouseY, mouseButton);
        chantField.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton == 0 && mouseX >= listX && mouseX < listX + listW
                && mouseY >= listY && mouseY < listY + listH) {
            int row = (mouseY - listY) / 35 + scroll;
            if (row >= 0 && row < bindings.size()) select(row);
        }
        updateButtons();
    }

    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        int mouseX = Mouse.getEventX() * width / mc.displayWidth;
        int mouseY = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        if (wheel != 0 && mouseX >= listX && mouseX < listX + listW && mouseY >= listY && mouseY < listY + listH) {
            scroll = Math.max(0, Math.min(Math.max(0, bindings.size() - visibleRows()), scroll - Integer.signum(wheel)));
        }
    }

    @Override protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            VoiceChantClient.cancelIncantationTest();
            mc.displayGuiScreen(parent);
            return;
        }
        if (phraseField.textboxKeyTyped(typedChar, keyCode) || chantField.textboxKeyTyped(typedChar, keyCode)) {
            updateButtons();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        GlStateManager.disableLighting();
        drawRect(8, 8, width - 8, height - 8, 0xEE17191D);
        drawRect(8, 8, width - 8, 11, AMBER);
        drawCenteredString(fontRenderer, "VOICE INCANTATIONS", width / 2, 18, AMBER);

        drawRect(listX - 2, listY - 2, listX + listW + 2, listY + listH + 2, PANEL);
        drawString(fontRenderer, "SAVED PHRASES", listX + 5, listY + 5, AMBER);
        int rowY = listY + 24;
        int first = scroll;
        int last = Math.min(bindings.size(), first + Math.max(1, (listH - 26) / 35));
        for (int i = first; i < last; i++) {
            VoiceChantTriggers.Binding binding = bindings.get(i);
            int y = rowY + (i - first) * 35;
            drawRect(listX + 4, y, listX + listW - 4, y + 32, i == selected ? 0xFF473717 : ROW);
            drawString(fontRenderer, fontRenderer.trimStringToWidth(binding.phrase, listW - 16), listX + 9, y + 3,
                    i == selected ? AMBER : 0xFFE2E4E8);
            drawString(fontRenderer, fontRenderer.trimStringToWidth(binding.chant, listW - 16), listX + 9, y + 17, 0xFFB8BCC4);
        }
        if (bindings.isEmpty()) drawString(fontRenderer, "No phrases yet. Select New below.", listX + 8, listY + 35, 0xFFB8BCC4);

        drawString(fontRenderer, "Spoken English phrase", rightX, 54, AMBER);
        phraseField.drawTextBox();
        drawString(fontRenderer, "Exact chant to send", rightX, 106, AMBER);
        chantField.drawTextBox();
        int textY = 158;
        drawString(fontRenderer, "Example: bike", rightX, textY, 0xFFB8BCC4);
        drawString(fontRenderer, "mana, shape me, apply speed", rightX, textY + 13, 0xFFF1A400);
        drawString(fontRenderer, "One phrase per entry. Use English letters, numbers, and spaces.", rightX, textY + 34, 0xFFB8BCC4);
        drawString(fontRenderer, "Saved entries update config/wizardry_tales_voice_triggers.txt.", rightX, textY + 47, 0xFFB8BCC4);
        drawString(fontRenderer, "Test listens locally for 4 seconds and never casts.", rightX, textY + 60, 0xFFB8BCC4);

        int statusY = Math.min(height - 75, textY + 87);
        List<String> statusLines = fontRenderer.listFormattedStringToWidth(message, rightW);
        for (String line : statusLines) {
            drawString(fontRenderer, line, rightX, statusY, 0xFFE5E7EA);
            statusY += 10;
        }
        String testStatus = VoiceChantClient.getMicrophoneTest();
        if (testStatus != null && !testStatus.isEmpty()) {
            for (String line : fontRenderer.listFormattedStringToWidth(testStatus, rightW)) {
                if (statusY >= footerY - 17) break;
                drawString(fontRenderer, line, rightX, statusY, VoiceChantClient.isIncantationTestRunning() ? AMBER : 0xFFB8BCC4);
                statusY += 10;
            }
        }
        drawRect(8, height - 34, width - 8, height - 8, PANEL);
        updateButtons();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        VoiceChantClient.cancelIncantationTest();
    }

    @Override public boolean doesGuiPauseGame() { return false; }
}
