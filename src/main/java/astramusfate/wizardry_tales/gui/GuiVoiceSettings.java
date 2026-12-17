package astramusfate.wizardry_tales.gui;

import astramusfate.wizardry_tales.client.VoiceChantClient;
import astramusfate.wizardry_tales.client.VoiceChantSettings;
import astramusfate.wizardry_tales.client.VoiceRuntimeBootstrap;
import astramusfate.wizardry_tales.proxy.ClientProxy;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.List;

/** Preferences for the optional, fully local microphone feature. */
public final class GuiVoiceSettings extends GuiScreen {
    private static final int AMBER = 0xFFF1A400;
    private final GuiScreen parent;
    private GuiTextField modelPath;
    private GuiTextField confidence;
    private GuiTextField beamCancelPhrase;
    private int deviceCount;
    private int modelY;

    public GuiVoiceSettings(GuiScreen parent) { this.parent = parent; }

    @Override
    public void initGui() {
        VoiceChantSettings.load();
        Keyboard.enableRepeatEvents(true);
        buttonList.clear();
        int center = width / 2;
        int y = 38;
        buttonList.add(new GuiButton(1, center - 110, y, 220, 20, enabledLabel()));
        buttonList.add(new GuiButton(2, center - 110, y += 25, 220, 20, confirmationLabel()));
        buttonList.add(new GuiButton(3, center - 110, y += 25, 220, 20, shortcutsLabel()));
        buttonList.add(new GuiButton(4, center - 110, y += 25, 220, 20, hudLabel()));
        boolean runtimeAvailable = VoiceRuntimeBootstrap.isRuntimeAvailable();
        deviceCount = VoiceChantClient.getInputDeviceNames().size();
        buttonList.add(new GuiButton(5, center - 110, y += 25, 220, 20, deviceLabel()));
        buttonList.add(new GuiButton(6, center - 110, y += 25, 105, 20, "Test Microphone"));
        buttonList.add(new GuiButton(7, center + 5, y, 105, 20, "Save"));
        buttonList.add(new GuiButton(8, center - 110, y += 25, 220, 20, "Back to Codex"));
        buttonList.add(new GuiButton(9, center - 110, y += 25, 220, 20, triggerOnlyLabel()));
        buttonList.add(new GuiButton(10, center - 110, y += 25, 220, 20, "Manage Spoken Incantations"));
        buttonList.add(new GuiButton(11, center - 110, y += 25, 105, 20, handAnimationLabel()));
        buttonList.add(new GuiButton(12, center + 5, y, 105, 20, thirdPersonLabel()));
        buttonList.add(new GuiButton(13, center - 110, y += 25, 105, 20, circleLabel()));
        buttonList.add(new GuiButton(14, center + 5, y, 105, 20, reducedFlashingLabel()));

        modelY = y += 31;
        modelPath = new GuiTextField(0, fontRenderer, center - 150, modelY, 300, 18);
        modelPath.setMaxStringLength(240);
        modelPath.setText(VoiceChantSettings.modelPath);
        modelPath.setCanLoseFocus(true);
        confidence = new GuiTextField(1, fontRenderer, center - 40, modelY + 23, 60, 18);
        confidence.setMaxStringLength(5);
        confidence.setText(String.format(java.util.Locale.ROOT, "%.2f", VoiceChantSettings.confidence));
        confidence.setCanLoseFocus(true);
        beamCancelPhrase = new GuiTextField(2, fontRenderer, center - 150, modelY + 105, 300, 18);
        beamCancelPhrase.setMaxStringLength(64);
        beamCancelPhrase.setText(VoiceChantSettings.beamCancelPhrase);
        beamCancelPhrase.setCanLoseFocus(true);
    }

    private String enabledLabel() { return "Voice casting: " + (VoiceChantSettings.enabled ? "ON" : "OFF"); }
    private String confirmationLabel() { return "Confirm before casting: " + (VoiceChantSettings.confirmation ? "ON" : "OFF"); }
    private String shortcutsLabel() { return "Saved chant shortcuts: " + (VoiceChantSettings.shortcuts ? "ON" : "OFF"); }
    private String hudLabel() { return "Voice HUD: " + (VoiceChantSettings.hud ? "ON" : "OFF"); }
    private String triggerOnlyLabel() { return "Trigger-only casting: " + (VoiceChantSettings.triggerOnly ? "ON" : "OFF"); }
    private String handAnimationLabel() { return "Hand: " + (VoiceChantSettings.handAnimation ? "ON" : "OFF"); }
    private String thirdPersonLabel() { return "3rd-person: " + (VoiceChantSettings.thirdPersonAnimation ? "ON" : "OFF"); }
    private String circleLabel() { return "Circle: " + (VoiceChantSettings.magicCircle ? "ON" : "OFF"); }
    private String reducedFlashingLabel() { return "Reduced flash: " + (VoiceChantSettings.reducedFlashing ? "ON" : "OFF"); }
    private String deviceLabel() {
        List<String> devices = VoiceChantClient.getInputDeviceNames();
        if (devices.isEmpty()) return "Microphone: system default (none listed)";
        int selected = Math.min(VoiceChantSettings.inputDevice, devices.size() - 1);
        String name = devices.get(selected);
        if (name.length() > 28) name = name.substring(0, 25) + "...";
        return "Microphone: " + name;
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 1) VoiceChantSettings.enabled = !VoiceChantSettings.enabled;
        else if (button.id == 2) VoiceChantSettings.confirmation = !VoiceChantSettings.confirmation;
        else if (button.id == 3) VoiceChantSettings.shortcuts = !VoiceChantSettings.shortcuts;
        else if (button.id == 4) VoiceChantSettings.hud = !VoiceChantSettings.hud;
        else if (button.id == 5 && deviceCount > 0) VoiceChantSettings.inputDevice = (VoiceChantSettings.inputDevice + 1) % deviceCount;
        else if (button.id == 6) VoiceChantClient.testMicrophone();
        else if (button.id == 7) saveFields();
        else if (button.id == 11) VoiceChantSettings.handAnimation = !VoiceChantSettings.handAnimation;
        else if (button.id == 12) VoiceChantSettings.thirdPersonAnimation = !VoiceChantSettings.thirdPersonAnimation;
        else if (button.id == 13) VoiceChantSettings.magicCircle = !VoiceChantSettings.magicCircle;
        else if (button.id == 14) VoiceChantSettings.reducedFlashing = !VoiceChantSettings.reducedFlashing;
        else if (button.id == 10) {
            saveFields();
            mc.displayGuiScreen(new GuiVoiceTriggers(this));
            return;
        }
        else if (button.id == 8) {
            saveFields();
            mc.displayGuiScreen(parent);
            return;
        } else if (button.id == 9) VoiceChantSettings.triggerOnly = !VoiceChantSettings.triggerOnly;
        VoiceChantSettings.save();
        buttonList.get(0).displayString = enabledLabel();
        buttonList.get(1).displayString = confirmationLabel();
        buttonList.get(2).displayString = shortcutsLabel();
        buttonList.get(3).displayString = hudLabel();
        buttonList.get(4).displayString = deviceLabel();
        buttonList.get(8).displayString = triggerOnlyLabel();
        buttonList.get(10).displayString = handAnimationLabel();
        buttonList.get(11).displayString = thirdPersonLabel();
        buttonList.get(12).displayString = circleLabel();
        buttonList.get(13).displayString = reducedFlashingLabel();
    }

    private void saveFields() {
        if (modelPath != null) {
            String savedPath = modelPath.getText().trim();
            VoiceChantSettings.modelPath = savedPath.isEmpty()
                    ? VoiceChantSettings.DEFAULT_MODEL_PATH : savedPath;
        }
        if (confidence != null) {
            try {
                float value = Float.parseFloat(confidence.getText().trim());
                if (!Float.isNaN(value) && !Float.isInfinite(value)) {
                    VoiceChantSettings.confidence = Math.max(0.0F, Math.min(1.0F, value));
                }
            } catch (NumberFormatException ignored) { }
        }
        if (beamCancelPhrase != null) {
            String phrase = beamCancelPhrase.getText().trim();
            VoiceChantSettings.beamCancelPhrase = phrase.isEmpty() ? "End the beam" : phrase;
        }
        VoiceChantSettings.save();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, "VOICE CHANTING", width / 2, 15, AMBER);
        drawCenteredString(fontRenderer, "English-only offline speech recognition.",
                width / 2, 27, 0xFFB8BCC4);
        super.drawScreen(mouseX, mouseY, partialTicks);
        drawString(fontRenderer, "Vosk model directory (English recognition):", width / 2 - 150, modelY - 12, 0xFFE5E7EA);
        modelPath.drawTextBox();
        drawString(fontRenderer, "Confidence (0-1):", width / 2 - 150, modelY + 28, 0xFFE5E7EA);
        confidence.drawTextBox();
        drawString(fontRenderer, "Voice cancellation phrase:", width / 2 - 150, modelY + 91, 0xFFE5E7EA);
        beamCancelPhrase.drawTextBox();
        String packStatus = VoiceRuntimeBootstrap.isRuntimeAvailable()
                ? "Voice libraries are included; English model installs locally (~40 MB)."
                : "Voice libraries are missing; reinstall Wizardry Tales.";
        drawString(fontRenderer, packStatus, width / 2 - 150, modelY + 47, 0xFFB8BCC4);
        drawString(fontRenderer, "Phrase file: config/wizardry_tales_voice_triggers.txt (English triggers)", width / 2 - 150,
                modelY + 59, 0xFFB8BCC4);
        drawString(fontRenderer, "Visual settings are also available in config/wizardry_tales_voice.properties.",
                width / 2 - 150, modelY + 71, 0xFFB8BCC4);
        String micStatus = VoiceChantClient.getMicrophoneTest();
        if (micStatus == null || micStatus.isEmpty()) {
            micStatus = VoiceRuntimeBootstrap.getVoiceSetupStatus();
        }
        if (micStatus != null && !micStatus.isEmpty()) drawCenteredString(fontRenderer, micStatus, width / 2, height - 47, 0xFFB8BCC4);
        drawCenteredString(fontRenderer, "Hold " + ClientProxy.VOICE_CHANT.getDisplayName()
                + " and speak a chant; 'Mana' is optional; release to send", width / 2, height - 31, 0xFFB8BCC4);
        drawCenteredString(fontRenderer, "Confirm: " + ClientProxy.VOICE_CONFIRM.getDisplayName()
                + "  cancel: " + ClientProxy.VOICE_CANCEL.getDisplayName(), width / 2, height - 19, 0xFFB8BCC4);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        modelPath.mouseClicked(mouseX, mouseY, mouseButton);
        confidence.mouseClicked(mouseX, mouseY, mouseButton);
        beamCancelPhrase.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            saveFields();
            mc.displayGuiScreen(parent);
            return;
        }
        if (modelPath.textboxKeyTyped(typedChar, keyCode)) {
            saveFields();
            return;
        }
        if (confidence.textboxKeyTyped(typedChar, keyCode)) {
            saveFields();
            return;
        }
        if (beamCancelPhrase.textboxKeyTyped(typedChar, keyCode)) {
            saveFields();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void onGuiClosed() { Keyboard.enableRepeatEvents(false); }

    @Override
    public boolean doesGuiPauseGame() { return true; }
}
