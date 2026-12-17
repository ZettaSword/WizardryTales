package astramusfate.wizardry_tales.gui;

import astramusfate.wizardry_tales.client.ChantClientColor;
import astramusfate.wizardry_tales.client.VoiceChantSettings;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.io.IOException;
import java.util.Locale;

/** Local HSV color picker for Chanting's default visual tint. */
public final class GuiChantColorPicker extends GuiScreen {
    private static final int DEFAULT_COLOR = 0xF1A400;
    private static final int BACKGROUND = 0xFF17191D;
    private static final int PANEL = 0xFF24272C;
    private static final int MUTED = 0xFF96999F;

    private final GuiScreen parent;
    private int panelX, panelY, panelWidth, panelHeight;
    private int previewX, svX, svY, svWidth, svHeight, hueY, hexY;
    private GuiTextField hexField;
    private DynamicTexture squareTexture;
    private ResourceLocation squareTextureLocation;
    private int color;
    private float hue, saturation, brightness;
    private boolean draggingSquare, draggingHue;

    public GuiChantColorPicker(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        super.initGui();
        deleteSquareTexture();
        VoiceChantSettings.load();
        color = ChantClientColor.getRgb();
        loadHsvFromColor();

        panelWidth = Math.max(210, Math.min(520, width - 16));
        panelHeight = Math.max(180, Math.min(330, height - 12));
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        previewX = panelX + 18;
        svX = panelX + 92;
        svY = panelY + 39;
        svWidth = Math.max(80, panelWidth - 112);
        svHeight = Math.max(64, Math.min(180, panelHeight - 144));
        hueY = svY + svHeight + 10;
        hexY = hueY + 23;
        createSquareTexture();

        hexField = new GuiTextField(0, fontRenderer, panelX + 16, hexY + 9,
                panelWidth - 32, 18);
        hexField.setMaxStringLength(7);
        hexField.setText(String.format(Locale.ROOT, "#%06X", color));
        hexField.setFocused(true);
        hexField.setTextColor(0xFFE5E7E9);
        hexField.setDisabledTextColour(0xFF96999F);

        buttonList.clear();
        int gap = 5;
        int buttonWidth = (panelWidth - 32 - gap * 2) / 3;
        int buttonY = panelY + panelHeight - 25;
        buttonList.add(new GuiButton(1, panelX + 12, buttonY, buttonWidth, 20, "Reset"));
        buttonList.add(new GuiButton(2, panelX + 16 + buttonWidth + gap, buttonY,
                buttonWidth, 20, "Cancel"));
        buttonList.add(new GuiButton(3, panelX + 20 + buttonWidth * 2 + gap * 2, buttonY,
                buttonWidth, 20, "Save"));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawRect(panelX, panelY, panelX + panelWidth, panelY + panelHeight, BACKGROUND);
        drawRect(panelX + 1, panelY + 1, panelX + panelWidth - 1, panelY + 3, 0xFFF1A400);
        drawString(fontRenderer, "CHANT COLOR", panelX + 14, panelY + 13, 0xFFF1A400);
        drawString(fontRenderer, "Default color for Chanting visuals", panelX + 14,
                panelY + 25, MUTED);

        drawRect(previewX - 2, svY - 2, previewX + 60, svY + svHeight + 2, 0xFF555960);
        drawRect(previewX, svY, previewX + 58, svY + svHeight, 0xFF000000 | color);
        drawCenteredString(fontRenderer, "PREVIEW", previewX + 29, svY + svHeight + 7, MUTED);

        drawSaturationBrightnessSquare();
        drawHueSlider();
        drawString(fontRenderer, "HEX", panelX + 16, hexY, 0xFFE5E7E9);
        drawRect(panelX + 15, hexY + 8, panelX + panelWidth - 15, hexY + 28, 0xFF41444A);
        hexField.drawTextBox();
        drawCenteredString(fontRenderer, String.format(Locale.ROOT, "#%06X", color),
                panelX + panelWidth / 2, hexY + 31, 0xFFE5E7E9);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawSaturationBrightnessSquare() {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture2D();
        mc.getTextureManager().bindTexture(squareTextureLocation);
        drawModalRectWithCustomSizedTexture(svX, svY, 0, 0, svWidth, svHeight, svWidth, svHeight);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        drawRect(svX - 1, svY - 1, svX + svWidth + 1, svY, 0xFF565A61);
        drawRect(svX - 1, svY + svHeight, svX + svWidth + 1, svY + svHeight + 1, 0xFF565A61);
        drawRect(svX - 1, svY, svX, svY + svHeight, 0xFF565A61);
        drawRect(svX + svWidth, svY, svX + svWidth + 1, svY + svHeight, 0xFF565A61);

        int markerX = svX + Math.round(saturation * svWidth);
        int markerY = svY + Math.round((1.0F - brightness) * svHeight);
        drawRect(markerX - 5, markerY - 5, markerX + 5, markerY + 5, 0xCC101114);
        drawRect(markerX - 3, markerY - 3, markerX + 3, markerY + 3, 0xFFFFFFFF);
        drawRect(markerX - 2, markerY - 2, markerX + 2, markerY + 2, 0xFF202329);
    }

    private void drawHueSlider() {
        int steps = Math.max(32, svWidth);
        GlStateManager.disableTexture2D();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i <= steps; i++) {
            float value = i / (float) steps;
            int rgb = Color.HSBtoRGB(value, 1.0F, 1.0F);
            float red = ((rgb >> 16) & 255) / 255.0F;
            float green = ((rgb >> 8) & 255) / 255.0F;
            float blue = (rgb & 255) / 255.0F;
            float x = svX + svWidth * value;
            buffer.pos(x, hueY, 0).color(red, green, blue, 1.0F).endVertex();
            buffer.pos(x, hueY + 7, 0).color(red, green, blue, 1.0F).endVertex();
        }
        Tessellator.getInstance().draw();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableTexture2D();
        drawRect(svX - 1, hueY - 1, svX + svWidth + 1, hueY, 0xFF565A61);
        drawRect(svX - 1, hueY + 7, svX + svWidth + 1, hueY + 8, 0xFF565A61);

        int markerX = svX + Math.round(hue * svWidth);
        drawRect(markerX - 3, hueY - 3, markerX + 4, hueY + 11, 0xFF111317);
        drawRect(markerX - 2, hueY - 2, markerX + 3, hueY + 10, 0xFFFFFFFF);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0 && inside(mouseX, mouseY, svX, svY, svWidth, svHeight)) {
            draggingSquare = true;
            updateSquare(mouseX, mouseY);
            return;
        }
        if (mouseButton == 0 && inside(mouseX, mouseY, svX, hueY - 3, svWidth, 14)) {
            draggingHue = true;
            updateHue(mouseX);
            return;
        }
        hexField.mouseClicked(mouseX, mouseY, mouseButton);
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (clickedMouseButton == 0 && draggingSquare) updateSquare(mouseX, mouseY);
        if (clickedMouseButton == 0 && draggingHue) updateHue(mouseX);
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        draggingSquare = false;
        draggingHue = false;
        super.mouseReleased(mouseX, mouseY, state);
    }

    private void updateSquare(int mouseX, int mouseY) {
        saturation = clamp((mouseX - svX) / (float) svWidth, 0.0F, 1.0F);
        brightness = 1.0F - clamp((mouseY - svY) / (float) svHeight, 0.0F, 1.0F);
        updateColorFromHsv();
    }

    private void updateHue(int mouseX) {
        hue = clamp((mouseX - svX) / (float) svWidth, 0.0F, 1.0F);
        refreshSquareTexture();
        updateColorFromHsv();
    }

    private void createSquareTexture() {
        squareTexture = new DynamicTexture(svWidth, svHeight);
        squareTextureLocation = mc.getTextureManager().getDynamicTextureLocation(
                "wizardry_tales_chant_color_sv", squareTexture);
        refreshSquareTexture();
    }

    private void refreshSquareTexture() {
        if (squareTexture == null) return;
        int[] pixels = squareTexture.getTextureData();
        for (int y = 0; y < svHeight; y++) {
            float value = 1.0F - y / (float) Math.max(1, svHeight - 1);
            for (int x = 0; x < svWidth; x++) {
                float sat = x / (float) Math.max(1, svWidth - 1);
                pixels[y * svWidth + x] = Color.HSBtoRGB(hue, sat, value);
            }
        }
        squareTexture.updateDynamicTexture();
    }

    private void deleteSquareTexture() {
        if (squareTextureLocation != null && mc != null) {
            mc.getTextureManager().deleteTexture(squareTextureLocation);
        }
        squareTexture = null;
        squareTextureLocation = null;
    }

    private void updateColorFromHsv() {
        color = Color.HSBtoRGB(hue, saturation, brightness) & 0xFFFFFF;
        hexField.setText(String.format(Locale.ROOT, "#%06X", color));
    }

    private void updateColorFromHex() {
        String text = hexField.getText().trim().replace("#", "");
        if (text.length() != 6) return;
        try {
            color = Integer.parseInt(text, 16) & 0xFFFFFF;
            loadHsvFromColor();
            refreshSquareTexture();
        } catch (NumberFormatException ignored) { }
    }

    private void loadHsvFromColor() {
        float[] hsv = Color.RGBtoHSB((color >> 16) & 255, (color >> 8) & 255, color & 255, null);
        hue = hsv[0];
        saturation = hsv[1];
        brightness = hsv[2];
    }

    private static boolean inside(int x, int y, int left, int top, int w, int h) {
        return x >= left && x <= left + w && y >= top && y <= top + h;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1) {
            mc.displayGuiScreen(parent);
            return;
        }
        if (keyCode == 28 || keyCode == 156) {
            saveColor();
            return;
        }
        if (hexField.textboxKeyTyped(typedChar, keyCode)) {
            updateColorFromHex();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 1) {
            color = DEFAULT_COLOR;
            loadHsvFromColor();
            refreshSquareTexture();
            if (hexField != null) hexField.setText(String.format(Locale.ROOT, "#%06X", color));
        } else if (button.id == 2) {
            mc.displayGuiScreen(parent);
        } else if (button.id == 3) {
            saveColor();
        }
    }

    private void saveColor() {
        VoiceChantSettings.setChantColor(color);
        VoiceChantSettings.save();
        mc.displayGuiScreen(parent);
    }

    @Override
    public void onGuiClosed() {
        deleteSquareTexture();
        super.onGuiClosed();
    }
}
