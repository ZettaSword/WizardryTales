package astramusfate.wizardry_tales.gui;

import astramusfate.wizardry_tales.client.ChantWheelStorage;
import astramusfate.wizardry_tales.proxy.ClientProxy;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;

/** Non-pausing saved-chant radial menu. Releasing the wheel key over a slot sends it. */
public final class GuiChantWheel extends GuiScreen {
    private static final int AMBER = 0xFFF1A400;
    private static final int PANEL = 0xF021242B;
    private static final int ROW = 0xFF292D35;
    private static final int MUTED = 0xFFADB2BC;
    private static final int BUTTON_SIZE = 24;
    private static final int ROW_HEIGHT = 16;

    private int playlist;
    private int selectedSlot;
    private int hoveredSlot = -1;
    private int centerX;
    private int centerY;
    private int listX;
    private int listY;
    private int listWidth;
    private int actionY;
    private int wheelRadius;
    private int previousMouseX;
    private int previousMouseY;
    private boolean mouseMoved;
    private boolean heldKeyObserved;
    private boolean manageMode;
    private boolean editing;
    private GuiTextField chantField;

    @Override
    public void initGui() {
        super.initGui();
        playlist = ChantWheelStorage.getSelectedPlaylist();
        updateLayout();
        previousMouseX = mouseX();
        previousMouseY = mouseY();
        heldKeyObserved = true;

        chantField = new GuiTextField(0, fontRenderer, listX + 58, listY, listWidth - 65, ROW_HEIGHT);
        chantField.setMaxStringLength(ChantWheelStorage.MAX_EDIT_LENGTH);
        chantField.setEnableBackgroundDrawing(false);
        chantField.setTextColor(0xFFFFFFFF);
        chantField.setCanLoseFocus(false);
        chantField.setFocused(false);
    }

    @Override
    public void updateScreen() {
        if (chantField != null) chantField.updateCursorCounter();
        boolean keyDown = Keyboard.isKeyDown(ClientProxy.CHANT_WHEEL.getKeyCode());
        if (manageMode || editing) {
            if (!keyDown) heldKeyObserved = false;
            return;
        }
        if (keyDown) {
            heldKeyObserved = true;
            return;
        }
        if (heldKeyObserved) {
            int slot = mouseMoved ? hoveredSlot : -1;
            if (slot >= 0) sendSlot(slot);
            else mc.displayGuiScreen(null);
            heldKeyObserved = false;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        updateLayout();

        if (Math.abs(mouseX - previousMouseX) + Math.abs(mouseY - previousMouseY) > 2) mouseMoved = true;
        previousMouseX = mouseX;
        previousMouseY = mouseY;
        hoveredSlot = manageMode ? findHoveredSlot(mouseX, mouseY) : findHoveredRadialSlot(mouseX, mouseY);
        if (!manageMode && hoveredSlot >= 0) selectedSlot = hoveredSlot;
        if (manageMode) drawManager(mouseX, mouseY);
        else drawRadialMenu(mouseX, mouseY);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void updateLayout() {
        centerX = width / 2;
        centerY = height / 2 - 8;
        wheelRadius = Math.max(58, Math.min(Math.round(Math.min(width, height) * 0.34F),
                Math.min(width / 2 - BUTTON_SIZE, height / 2 - BUTTON_SIZE)));
        int availableBetweenRadialSlots = wheelRadius * 2 - BUTTON_SIZE - 20;
        listWidth = Math.min(390, Math.min(Math.max(170, width - 150),
                Math.max(170, availableBetweenRadialSlots)));
        listX = centerX - listWidth / 2;
        listY = centerY - ROW_HEIGHT * ChantWheelStorage.SLOTS_PER_PLAYLIST / 2;
        actionY = listY + ROW_HEIGHT * ChantWheelStorage.SLOTS_PER_PLAYLIST + 9;
    }

    private void drawRadialMenu(int mouseX, int mouseY) {
        drawWheelSlots(mouseX, mouseY);
        int cardWidth = Math.min(220, Math.max(170, width - 32));
        int cardHeight = 64;
        int left = centerX - cardWidth / 2;
        int top = centerY - cardHeight / 2;
        drawRect(left, top, left + cardWidth, top + cardHeight, 0x7010131A);
        drawRect(left, top, left + cardWidth, top + 1, AMBER);

        int buttonY = top + 5;
        drawControl(centerX - cardWidth / 2 + 5, buttonY, 20, 16, "<", mouseX, mouseY, false);
        drawControl(centerX + cardWidth / 2 - 25, buttonY, 20, 16, ">", mouseX, mouseY, false);
        drawCenteredString(fontRenderer, "Playlist " + (playlist + 1) + " / " + ChantWheelStorage.PLAYLIST_COUNT,
                centerX, buttonY + 4, 0xFFFFFFFF);

        String chant = ChantWheelStorage.get(playlist, selectedSlot);
        String selectedText = chant.isEmpty() ? "Empty slot " + (selectedSlot + 1)
                : fontRenderer.trimStringToWidth(chant, cardWidth - 18);
        drawCenteredString(fontRenderer, selectedText, centerX, top + 26,
                chant.isEmpty() ? MUTED : AMBER);
        drawCenteredString(fontRenderer, "E: Edit   |   Left/Right: Playlist", centerX, top + 39, MUTED);
        String instructions = "Hold " + ClientProxy.CHANT_WHEEL.getDisplayName() + ", release on a slot to send";
        drawCenteredString(fontRenderer, fontRenderer.trimStringToWidth(instructions, cardWidth - 10),
                centerX, top + 51, MUTED);
    }

    private void drawManager(int mouseX, int mouseY) {
        drawRect(listX - 10, listY - 50, listX + listWidth + 10, actionY + 49, PANEL);
        drawSavedChants(mouseX, mouseY);
        drawCenteredString(fontRenderer, "CHANT PLAYLIST " + (playlist + 1), centerX, listY - 43, AMBER);
        drawPlaylistControls(mouseX, mouseY);
        drawActionButtons(mouseX, mouseY);
        String hint = editing ? "Changes save automatically; click an icon to change it"
                : "Click a slot to edit it, or click its icon to set an item image";
        drawCenteredString(fontRenderer, hint, centerX, Math.min(height - 14, actionY + 29), MUTED);
    }

    private void drawPlaylistControls(int mouseX, int mouseY) {
        int y = listY - 22;
        drawControl(centerX - 89, y, 25, 19, "<", mouseX, mouseY, false);
        drawControl(centerX + 64, y, 25, 19, ">", mouseX, mouseY, false);
        drawCenteredString(fontRenderer, "Playlist " + (playlist + 1) + " / " + ChantWheelStorage.PLAYLIST_COUNT,
                centerX, y + 5, 0xFFFFFFFF);
    }

    private void drawWheelSlots(int mouseX, int mouseY) {
        for (int slot = 0; slot < ChantWheelStorage.SLOTS_PER_PLAYLIST; slot++) {
            int[] point = wheelPoint(slot);
            boolean active = slot == selectedSlot || slot == hoveredSlot;
            boolean hasChant = !ChantWheelStorage.get(playlist, slot).isEmpty();
            drawRect(point[0] - 3, point[1] - 3, point[0] + BUTTON_SIZE + 3,
                    point[1] + BUTTON_SIZE + 3, 0xFF080A0F);
            drawRect(point[0], point[1], point[0] + BUTTON_SIZE, point[1] + BUTTON_SIZE,
                      active ? 0xFF66502B : 0xFF474C55);
            drawRect(point[0], point[1], point[0] + BUTTON_SIZE, point[1] + 2, active ? AMBER : 0xFF737985);
            drawRect(point[0], point[1] + BUTTON_SIZE - 2, point[0] + BUTTON_SIZE,
                    point[1] + BUTTON_SIZE, active ? AMBER : 0xFF737985);
            ItemStack icon = ChantWheelStorage.getIconStack(playlist, slot);
            if (!icon.isEmpty()) {
                net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
                net.minecraft.client.renderer.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                mc.getRenderItem().renderItemAndEffectIntoGUI(icon, point[0] + 4, point[1] + 4);
                net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
            }
            else drawCenteredString(fontRenderer, Integer.toString(slot + 1),
                    point[0] + BUTTON_SIZE / 2, point[1] + 7, active ? AMBER : 0xFFE7E9EC);
            if (hasChant) drawRect(point[0] + BUTTON_SIZE - 5, point[1] + BUTTON_SIZE - 5,
                    point[0] + BUTTON_SIZE - 2, point[1] + BUTTON_SIZE - 2, active ? 0xFFFFFFFF : AMBER);
        }
    }

    private void drawSavedChants(int mouseX, int mouseY) {
        drawRect(listX - 6, listY - 8, listX + listWidth + 6,
                listY + ROW_HEIGHT * ChantWheelStorage.SLOTS_PER_PLAYLIST + 7, PANEL);
        for (int slot = 0; slot < ChantWheelStorage.SLOTS_PER_PLAYLIST; slot++) {
            int y = listY + slot * ROW_HEIGHT;
            boolean active = slot == selectedSlot || slot == hoveredSlot;
            drawRect(listX, y, listX + listWidth, y + ROW_HEIGHT - 1,
                    active ? 0xFF40331F : ROW);
            if (slot == selectedSlot) drawRect(listX, y, listX + 2, y + ROW_HEIGHT - 1, AMBER);
            fontRenderer.drawString(String.format("%2d.", slot + 1), listX + 7, y + 5, active ? AMBER : MUTED);

            int iconX = listX + 33;
            drawRect(iconX - 1, y, iconX + 17, y + ROW_HEIGHT - 1,
                      active ? 0xFF70592E : 0xFF424750);
            ItemStack icon = ChantWheelStorage.getIconStack(playlist, slot);
            if (!icon.isEmpty()) {
                net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
                net.minecraft.client.renderer.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                mc.getRenderItem().renderItemAndEffectIntoGUI(icon, iconX, y);
                net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
            }
            else drawCenteredString(fontRenderer, "+", iconX + 8, y + 4, AMBER);

            if (editing && slot == selectedSlot) {
                chantField.x = listX + 58;
                chantField.y = y + 1;
                chantField.width = listWidth - 65;
                chantField.drawTextBox();
            } else {
                String chant = ChantWheelStorage.get(playlist, slot);
                String name = ChantWheelStorage.getName(playlist, slot);
                String display = (name.isEmpty() ? "<Name>" : name) + "   |   "
                        + (chant.isEmpty() ? "- Empty -" : chant);
                fontRenderer.drawString(fontRenderer.trimStringToWidth(display, listWidth - 65),
                        listX + 58, y + 5, chant.isEmpty() ? MUTED : 0xFFE6E8EB);
            }
        }
    }

    private void drawActionButtons(int mouseX, int mouseY) {
        drawControl(centerX - 42, actionY, 84, 22, "Clear Slot", mouseX, mouseY, false);
    }

    private void drawControl(int x, int y, int w, int h, String label,
                             int mouseX, int mouseY, boolean active) {
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        int fill = active ? 0xFF48351A : hover ? 0xFF353A44 : 0xFF282C34;
        drawRect(x, y, x + w, y + h, fill);
        drawRect(x, y, x + w, y + 1, hover || active ? AMBER : 0xFF606671);
        drawCenteredString(fontRenderer, label, x + w / 2, y + (h - 8) / 2,
                hover || active ? AMBER : 0xFFE3E5E8);
    }

    private int findHoveredSlot(int mouseX, int mouseY) {
        for (int slot = 0; slot < ChantWheelStorage.SLOTS_PER_PLAYLIST; slot++) {
            int y = listY + slot * ROW_HEIGHT;
            if (inside(mouseX, mouseY, listX, y, listWidth, ROW_HEIGHT - 1)) return slot;
        }
        return -1;
    }

    private int findHoveredRadialSlot(int mouseX, int mouseY) {
        for (int slot = 0; slot < ChantWheelStorage.SLOTS_PER_PLAYLIST; slot++) {
            int[] point = wheelPoint(slot);
            if (inside(mouseX, mouseY, point[0] - 3, point[1] - 3,
                    BUTTON_SIZE + 6, BUTTON_SIZE + 6)) return slot;
        }
        return -1;
    }

    private int[] wheelPoint(int slot) {
        double angle = -Math.PI / 2.0 + slot * Math.PI * 2.0 / ChantWheelStorage.SLOTS_PER_PLAYLIST;
        int x = centerX + (int) Math.round(Math.cos(angle) * wheelRadius) - BUTTON_SIZE / 2;
        int y = centerY + (int) Math.round(Math.sin(angle) * wheelRadius) - BUTTON_SIZE / 2;
        return new int[]{x, y};
    }

    private boolean inside(int mouseX, int mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton != 0) return;
        if (!manageMode) {
            int cardWidth = Math.min(220, Math.max(170, width - 32));
            int cardTop = centerY - 32;
            if (inside(mouseX, mouseY, centerX - cardWidth / 2 + 5, cardTop + 5, 20, 16)) {
                switchPlaylist(-1);
                return;
            }
            if (inside(mouseX, mouseY, centerX + cardWidth / 2 - 25, cardTop + 5, 20, 16)) {
                switchPlaylist(1);
                return;
            }
            int slot = findHoveredRadialSlot(mouseX, mouseY);
            if (slot >= 0) {
                selectedSlot = slot;
                sendSlot(slot);
            } else if (inside(mouseX, mouseY, centerX - cardWidth / 2, cardTop,
                    cardWidth, 64)) {
                manageMode = true;
            }
            return;
        }

        int leftX = centerX - 89;
        int navY = listY - 22;
        if (inside(mouseX, mouseY, leftX, navY, 25, 19)) {
            switchPlaylist(-1);
            return;
        }
        if (inside(mouseX, mouseY, centerX + 64, navY, 25, 19)) {
            switchPlaylist(1);
            return;
        }

        int slot = findHoveredSlot(mouseX, mouseY);
        if (slot >= 0) {
            int rowY = listY + slot * ROW_HEIGHT;
            boolean iconClicked = inside(mouseX, mouseY, listX + 32, rowY, 20, ROW_HEIGHT - 1);
            if (editing && slot == selectedSlot && !iconClicked) {
                chantField.mouseClicked(mouseX, mouseY, mouseButton);
                return;
            }
            if (editing) saveEdit();
            selectedSlot = slot;
            if (iconClicked) {
                mc.displayGuiScreen(new GuiChantIconPicker(this, playlist, slot));
            } else {
                beginEdit(slot);
            }
            return;
        }

        if (inside(mouseX, mouseY, centerX - 42, actionY, 84, 22)) {
            editing = false;
            chantField.setFocused(false);
            ChantWheelStorage.set(playlist, selectedSlot, "");
            ChantWheelStorage.setIcon(playlist, selectedSlot, "");
        }
    }

    private void beginEdit(int slot) {
        selectedSlot = slot;
        editing = true;
        String name = ChantWheelStorage.getName(playlist, selectedSlot);
        String chant = ChantWheelStorage.get(playlist, selectedSlot);
        chantField.setText(name.isEmpty() ? chant : name + " | " + chant);
        chantField.setFocused(true);
        chantField.setCursorPositionEnd();
    }

    private void saveEdit() {
        if (!editing) return;
        ChantWheelStorage.set(playlist, selectedSlot, chantField.getText());
        editing = false;
        chantField.setFocused(false);
    }

    private void switchPlaylist(int offset) {
        if (editing) saveEdit();
        playlist = (playlist + offset + ChantWheelStorage.PLAYLIST_COUNT) % ChantWheelStorage.PLAYLIST_COUNT;
        ChantWheelStorage.setSelectedPlaylist(playlist);
        selectedSlot = 0;
        hoveredSlot = -1;
        mouseMoved = false;
    }

    private void sendSlot(int slot) {
        String chant = ChantWheelStorage.get(playlist, slot).trim();
        if (!chant.isEmpty() && mc.player != null) mc.player.sendChatMessage(chant);
        mc.displayGuiScreen(null);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (editing) {
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                saveEdit();
                return;
            }
            if (keyCode == Keyboard.KEY_ESCAPE) {
                saveEdit();
                return;
            }
            if (chantField.textboxKeyTyped(typedChar, keyCode)) {
                ChantWheelStorage.set(playlist, selectedSlot, chantField.getText());
                return;
            }
        } else {
            if (keyCode == Keyboard.KEY_E) {
                manageMode = !manageMode;
                return;
            }
            if (keyCode == Keyboard.KEY_LEFT) {
                switchPlaylist(-1);
                return;
            }
            if (keyCode == Keyboard.KEY_RIGHT) {
                switchPlaylist(1);
                return;
            }
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    private int mouseX() {
        return org.lwjgl.input.Mouse.getX() * width / mc.displayWidth;
    }

    private int mouseY() {
        return height - org.lwjgl.input.Mouse.getY() * height / mc.displayHeight - 1;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
