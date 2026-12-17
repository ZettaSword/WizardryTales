package astramusfate.wizardry_tales.gui;

import astramusfate.wizardry_tales.client.ChantWheelStorage;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Searchable picker for the item icon shown on a saved chant slot. */
public final class GuiChantIconPicker extends GuiScreen {
    private static final int COLUMNS = 12;
    private static final int CELL_SIZE = 28;
    private static final int GRID_MARGIN = 14;

    private final GuiChantWheel parent;
    private final int playlist;
    private final int slot;
    private final List<ItemChoice> allItems = new ArrayList<>();
    private final List<ItemChoice> visibleItems = new ArrayList<>();
    private GuiTextField searchField;
    private String previousSearch = "";
    private int firstVisibleRow;
    private int gridX;
    private int gridY;
    private int visibleRows;
    private ItemChoice hovered;

    public GuiChantIconPicker(GuiChantWheel parent, int playlist, int slot) {
        this.parent = parent;
        this.playlist = playlist;
        this.slot = slot;
        for (Item item : Item.REGISTRY) {
            if (item == Items.AIR) continue;
            ResourceLocation id = Item.REGISTRY.getNameForObject(item);
            if (id != null) allItems.add(new ItemChoice(new ItemStack(item), id.toString()));
        }
        Collections.sort(allItems, Comparator.comparing(choice -> choice.id));
        filterItems("");
    }

    @Override
    public void initGui() {
        super.initGui();
        int searchWidth = Math.max(120, width - 56);
        searchField = new GuiTextField(0, fontRenderer, (width - searchWidth) / 2, 42, searchWidth, 20);
        searchField.setMaxStringLength(80);
        searchField.setEnableBackgroundDrawing(true);
        searchField.setFocused(true);
        gridX = (width - COLUMNS * CELL_SIZE) / 2;
        visibleRows = Math.max(3, Math.min(6, (height - 150) / CELL_SIZE));
        gridY = height - visibleRows * CELL_SIZE - 12;
        previousSearch = "";
        filterItems(searchField.getText());
    }

    @Override
    public void updateScreen() {
        searchField.updateCursorCounter();
        String search = searchField.getText();
        if (!search.equals(previousSearch)) {
            previousSearch = search;
            firstVisibleRow = 0;
            filterItems(search);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawRect(0, 0, width, 72, 0xE911141B);
        drawCenteredString(fontRenderer, "SELECT AN ICON", width / 2, 13, 0xFFF1A400);
        searchField.drawTextBox();
        if (searchField.getText().isEmpty()) {
            fontRenderer.drawString("Search items...", searchField.x + 5, searchField.y + 6, 0xFF898F99);
        }
        drawCenteredString(fontRenderer, "Click an item to use it as this chant's icon", width / 2, 68, 0xFFB5BAC3);

        int start = firstVisibleRow * COLUMNS;
        int end = Math.min(visibleItems.size(), start + visibleRows * COLUMNS);
        hovered = null;
        for (int index = start; index < end; index++) {
            int local = index - start;
            int column = local % COLUMNS;
            int row = local / COLUMNS;
            int x = gridX + column * CELL_SIZE;
            int y = gridY + row * CELL_SIZE;
            ItemChoice choice = visibleItems.get(index);
            boolean isHovered = mouseX >= x && mouseX < x + CELL_SIZE
                    && mouseY >= y && mouseY < y + CELL_SIZE;
            if (isHovered) hovered = choice;
            if (isHovered) drawRect(x, y, x + CELL_SIZE - 1, y + CELL_SIZE - 1, 0xAAE7A11A);
            else drawRect(x, y, x + CELL_SIZE - 1, y + CELL_SIZE - 1, 0x55202630);
            itemRender.renderItemAndEffectIntoGUI(choice.stack, x + (CELL_SIZE - 16) / 2,
                    y + (CELL_SIZE - 16) / 2);
        }

        int footerY = height - 10;
        String matchCount = visibleItems.size() + " items";
        fontRenderer.drawString(matchCount, 12, footerY - 6, 0xFFB5BAC3);
        String page = (firstVisibleRow + 1) + " / " + Math.max(1,
                (visibleItems.size() + COLUMNS - 1) / COLUMNS);
        fontRenderer.drawString(page, width - 12 - fontRenderer.getStringWidth(page), footerY - 6, 0xFFB5BAC3);
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (hovered != null) renderToolTip(hovered.stack, mouseX, mouseY);
    }

    private void filterItems(String search) {
        visibleItems.clear();
        String normalized = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        for (ItemChoice choice : allItems) {
            if (normalized.isEmpty() || choice.id.toLowerCase(Locale.ROOT).contains(normalized)
                    || choice.stack.getDisplayName().toLowerCase(Locale.ROOT).contains(normalized)) {
                visibleItems.add(choice);
            }
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton != 0) return;
        if (searchField.mouseClicked(mouseX, mouseY, mouseButton)) return;
        int start = firstVisibleRow * COLUMNS;
        int end = Math.min(visibleItems.size(), start + visibleRows * COLUMNS);
        for (int index = start; index < end; index++) {
            int local = index - start;
            int x = gridX + (local % COLUMNS) * CELL_SIZE;
            int y = gridY + (local / COLUMNS) * CELL_SIZE;
            if (mouseX >= x && mouseX < x + CELL_SIZE && mouseY >= y && mouseY < y + CELL_SIZE) {
                ChantWheelStorage.setIcon(playlist, slot, visibleItems.get(index).id);
                mc.displayGuiScreen(parent);
                return;
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1) {
            mc.displayGuiScreen(parent);
            return;
        }
        searchField.textboxKeyTyped(typedChar, keyCode);
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        int rowCount = Math.max(1, (visibleItems.size() + COLUMNS - 1) / COLUMNS);
        firstVisibleRow = Math.max(0, Math.min(rowCount - visibleRows,
                firstVisibleRow + (wheel < 0 ? 1 : -1)));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static final class ItemChoice {
        private final ItemStack stack;
        private final String id;

        private ItemChoice(ItemStack stack, String id) {
            this.stack = stack;
            this.id = id;
        }
    }
}
