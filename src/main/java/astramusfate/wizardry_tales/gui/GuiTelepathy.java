package astramusfate.wizardry_tales.gui;

import astramusfate.wizardry_tales.data.packets.PacketOpenTelepathy;
import astramusfate.wizardry_tales.chanting.telepathy.TelepathySnapshot;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Searchable and scrollable snapshot viewer for Telepathy. */
public final class GuiTelepathy extends GuiScreen {
    private static final int AMBER = 0xFFF1A400;
    private static final int PANEL = 0xFF202328;
    private static final int ROW = 0xFF292D33;
    private final String title;
    private final String registryId;
    private final Map<String, List<String>> sections;
    private final Map<String, List<TelepathySnapshot.InventorySlot>> inventories;
    private final List<String> names;
    private GuiTextField search;
    private int selected;
    private int scroll;
    private int categoryScroll;
    private int panelX, panelY, panelW, panelH, listX, listY, listW, listH, contentX, contentY, contentW, contentH;
    private int contentHeight;

    public GuiTelepathy(PacketOpenTelepathy data) {
        title = data.getTitle();
        registryId = data.getRegistryId();
        sections = data.getSections();
        inventories = data.getInventories();
        names = new ArrayList<>(sections.keySet());
        for (String inventory : inventories.keySet()) if (!names.contains(inventory)) names.add(inventory);
    }

    @Override public void initGui() {
        panelW = Math.max(300, Math.min(900, width - 18));
        panelH = Math.max(200, Math.min(700, height - 18));
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
        int sideW = Math.max(88, Math.min(175, panelW / 4));
        listX = panelX + 12;
        listY = panelY + 68;
        listW = sideW;
        listH = panelH - 98;
        contentX = listX + listW + 12;
        contentY = listY;
        contentW = panelX + panelW - 14 - contentX;
        contentH = listH;
        search = new GuiTextField(0, fontRenderer, contentX, panelY + 34, contentW, 20);
        search.setMaxStringLength(80);
        buttonList.clear();
        buttonList.add(new GuiButton(1, panelX + panelW - 70, panelY + panelH - 26, 60, 20, "Done"));
        buildCategoryButtons();
        refreshHeight();
    }

    private int visibleCategoryCount() { return Math.max(1, (listH - 2) / 22); }

    private void buildCategoryButtons() {
        int maxScroll = Math.max(0, names.size() - visibleCategoryCount());
        categoryScroll = Math.max(0, Math.min(maxScroll, categoryScroll));
        for (int i = 0; i < names.size(); i++) {
            int y = listY + (i - categoryScroll) * 22;
            if (y < listY || y + 20 > listY + listH) continue;
            buttonList.add(new GuiButton(100 + i, listX, y, listW, 20, names.get(i)));
        }
    }

    private List<String> filtered() {
        List<String> result = new ArrayList<>();
        if (names.isEmpty() || selected >= names.size()) return result;
        String query = search == null ? "" : search.getText().trim().toLowerCase(java.util.Locale.ROOT);
        List<String> source = sections.get(names.get(selected));
        if (source == null) return result;
        for (String line : source) if (query.isEmpty() || line.toLowerCase(java.util.Locale.ROOT).contains(query)) result.add(line);
        return result;
    }

    private void refreshHeight() {
        contentHeight = 8;
        if (isInventorySelected()) {
            contentHeight = 150;
            scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - contentH + 10)));
            return;
        }
        for (String line : filtered()) contentHeight += Math.max(1, fontRenderer.listFormattedStringToWidth(line, contentW - 16).size()) * 10 + 7;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - contentH + 10)));
    }

    private boolean isInventorySelected() {
        return !names.isEmpty() && selected >= 0 && selected < names.size()
                && inventories.containsKey(names.get(selected));
    }

    @Override protected void actionPerformed(GuiButton button) {
        if (button.id == 1) { mc.displayGuiScreen(null); return; }
        int index = button.id - 100;
        if (index >= 0 && index < names.size()) { selected = index; scroll = 0; refreshHeight(); }
    }

    @Override protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (search.textboxKeyTyped(typedChar, keyCode)) { refreshHeight(); return; }
        super.keyTyped(typedChar, keyCode);
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (search != null) search.mouseClicked(mouseX, mouseY, mouseButton);
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        int x = Mouse.getEventX() * width / mc.displayWidth;
        int y = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        if (wheel != 0 && x >= listX && x <= listX + listW && y >= listY && y <= listY + listH) {
            categoryScroll = Math.max(0, Math.min(Math.max(0, names.size() - visibleCategoryCount()),
                    categoryScroll - Integer.signum(wheel)));
            buttonList.removeIf(button -> button.id >= 100 && button.id < 100 + names.size());
            buildCategoryButtons();
        } else if (wheel != 0 && x >= contentX && x <= contentX + contentW && y >= contentY && y <= contentY + contentH) {
            scroll = Math.max(0, Math.min(Math.max(0, contentHeight - contentH + 10), scroll - Integer.signum(wheel) * 24));
        }
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        GlStateManager.disableLighting();
        drawRect(panelX, panelY, panelX + panelW, panelY + panelH, 0xEE17191D);
        drawRect(panelX, panelY, panelX + panelW, panelY + 3, AMBER);
        drawString(fontRenderer, "TELEPATHY · " + title, panelX + 14, panelY + 12, AMBER);
        drawString(fontRenderer, "Type: " + TelepathySnapshot.readableIdentifier(registryId), contentX, panelY + 17, 0xFFB4B8C0);
        drawRect(panelX + panelW - 40, panelY + 9, panelX + panelW - 16, panelY + 33, AMBER);
        drawRect(panelX + panelW - 39, panelY + 10, panelX + panelW - 17, panelY + 32, PANEL);
        drawCenteredString(fontRenderer, sections.containsKey("State") ? "B" : "E",
                panelX + panelW - 28, panelY + 16, AMBER);
        search.drawTextBox();
        drawRect(listX - 2, listY - 2, listX + listW + 2, listY + listH + 2, PANEL);
        drawRect(contentX - 2, contentY - 2, contentX + contentW + 2, contentY + contentH + 2, PANEL);
        drawRect(contentX - 1, contentY - 1, contentX + contentW + 1, contentY + contentH + 1, ROW);
        drawString(fontRenderer, names.isEmpty() ? "No details available" : names.get(selected), contentX + 8, contentY + 7, AMBER);
        if (isInventorySelected()) {
            drawInventory(mouseX, mouseY);
        } else {
            int y = contentY + 22 - scroll;
            for (String line : filtered()) {
                List<String> wrapped = fontRenderer.listFormattedStringToWidth(line, contentW - 18);
                for (String row : wrapped) {
                    if (y >= contentY + 20 && y < contentY + contentH - 4) drawString(fontRenderer, row, contentX + 9, y, 0xFFE0E2E5);
                    y += 10;
                }
                y += 7;
            }
        }
        drawRect(contentX + contentW - 4, contentY, contentX + contentW, contentY + contentH, 0xFF121416);
        if (contentHeight > contentH) {
            int thumbH = Math.max(18, contentH * contentH / contentHeight);
            int travel = contentH - thumbH;
            int thumbY = contentY + (int) (travel * (scroll / (double) Math.max(1, contentHeight - contentH)));
            drawRect(contentX + contentW - 4, thumbY, contentX + contentW, thumbY + thumbH, AMBER);
        }
        if (names.size() > visibleCategoryCount()) {
            int thumbH = Math.max(18, listH * visibleCategoryCount() / names.size());
            int travel = listH - thumbH;
            int thumbY = listY + (int) (travel * (categoryScroll / (double) Math.max(1, names.size() - visibleCategoryCount())));
            drawRect(listX + listW - 3, listY, listX + listW, listY + listH, 0xFF121416);
            drawRect(listX + listW - 3, thumbY, listX + listW, thumbY + thumbH, AMBER);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    /** Draws the bounded inventory snapshot as Minecraft-style slots and item icons. */
    private void drawInventory(int mouseX, int mouseY) {
        List<TelepathySnapshot.InventorySlot> slots = inventories.get(names.get(selected));
        if (slots == null || slots.isEmpty()) return;
        String query = search == null ? "" : search.getText().trim().toLowerCase(java.util.Locale.ROOT);
        boolean playerInventory = "Inventory".equalsIgnoreCase(names.get(selected));
        int slotSize = Math.min(18, Math.max(16, contentW / 9));
        int gridWidth = slotSize * 9;
        boolean compact = contentW < 220;
        int gridX = contentX + Math.max(0, (contentW - gridWidth) / 2);
        int gridY = contentY + 28 - scroll;
        String hoveredName = null;
        int hoveredCount = 0;
        int hoveredDamage = 0;
        int hoveredMaxDamage = 0;
        TelepathySnapshot.InventorySlot hoveredSlot = null;

        for (TelepathySnapshot.InventorySlot slot : slots) {
                int col;
                int row;
                if (playerInventory && slot.index >= 36) {
                    if (compact) {
                        // Keep every slot visible at small GUI scales by moving
                        // armor and offhand into a compact row below the grid.
                        col = slot.index == 40 ? 4 : slot.index - 36;
                        row = 4;
                    } else {
                        // Armor (36-39) is shown vertically at the left, offhand at the right.
                        col = slot.index == 40 ? 10 : -2;
                        row = slot.index == 40 ? 3 : 39 - slot.index;
                    }
                } else if (playerInventory && slot.index < 9) {
                    col = slot.index;
                    row = 3;
                } else {
                    col = slot.index % 9;
                    row = playerInventory ? (slot.index - 9) / 9 : slot.index / 9;
                }
                int x = gridX + col * slotSize;
                int y = gridY + row * slotSize;
                if (x < contentX || x + slotSize > contentX + contentW
                        || y < contentY + 20 || y + slotSize > contentY + contentH) continue;
                drawSlot(x, y, slotSize);
                boolean matches = query.isEmpty() || slot.displayName.toLowerCase(java.util.Locale.ROOT).contains(query)
                        || slot.itemId.toLowerCase(java.util.Locale.ROOT).contains(query);
                if (!slot.itemId.isEmpty() && slot.count > 0 && matches) {
                    Item item = Item.getByNameOrId(slot.itemId);
                    if (item != null) {
                        ItemStack stack = new ItemStack(item, Math.min(64, slot.count), slot.metadata);
                        if (stack.isItemStackDamageable()) stack.setItemDamage(Math.min(slot.damage, stack.getMaxDamage()));
                        Map<Enchantment, Integer> enchantments = new HashMap<>();
                        for (TelepathySnapshot.EnchantmentInfo info : slot.enchantments) {
                            Enchantment enchantment = Enchantment.REGISTRY.getObject(new ResourceLocation(info.id));
                            if (enchantment != null) enchantments.put(enchantment, info.level);
                        }
                        if (!enchantments.isEmpty()) EnchantmentHelper.setEnchantments(enchantments, stack);
                        if (slot.displayName != null && !slot.displayName.isEmpty()) {
                            stack.setStackDisplayName(slot.displayName);
                        }
                        int iconOffset = Math.max(0, (slotSize - 16) / 2);
                        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, x + iconOffset, y + iconOffset);
                        mc.getRenderItem().renderItemOverlayIntoGUI(fontRenderer, stack, x + iconOffset, y + iconOffset, null);
                        if (mouseX >= x && mouseX < x + slotSize && mouseY >= y && mouseY < y + slotSize) {
                            hoveredSlot = slot;
                            hoveredName = slot.displayName;
                            hoveredCount = slot.count;
                            hoveredDamage = slot.damage;
                            hoveredMaxDamage = stack.isItemStackDamageable() ? stack.getMaxDamage() : 0;
                        }
                    }
                }
        }
        if (hoveredSlot != null) {
            Item item = Item.getByNameOrId(hoveredSlot.itemId);
            ItemStack stack = item == null ? ItemStack.EMPTY
                    : new ItemStack(item, Math.max(1, Math.min(64, hoveredCount)), hoveredSlot.metadata);
            if (!stack.isEmpty()) {
                if (stack.isItemStackDamageable()) stack.setItemDamage(Math.min(hoveredDamage, stack.getMaxDamage()));
                Map<Enchantment, Integer> enchantments = new HashMap<>();
                for (TelepathySnapshot.EnchantmentInfo info : hoveredSlot.enchantments) {
                    Enchantment enchantment = Enchantment.REGISTRY.getObject(new ResourceLocation(info.id));
                    if (enchantment != null) enchantments.put(enchantment, info.level);
                }
                if (!enchantments.isEmpty()) EnchantmentHelper.setEnchantments(enchantments, stack);
                if (hoveredName != null && !hoveredName.isEmpty()) stack.setStackDisplayName(hoveredName);
            }
            List<String> tooltip = stack.isEmpty()
                    ? new ArrayList<String>()
                    : new ArrayList<>(stack.getTooltip(mc.player, mc.gameSettings.advancedItemTooltips
                    ? ITooltipFlag.TooltipFlags.ADVANCED : ITooltipFlag.TooltipFlags.NORMAL));
            if (tooltip.isEmpty()) tooltip.add(hoveredName == null || hoveredName.isEmpty()
                    ? TelepathySnapshot.readableIdentifier(hoveredSlot.itemId) : hoveredName);
            tooltip.add("Count: " + hoveredCount);
            if (hoveredMaxDamage > 0) tooltip.add("Durability: "
                    + Math.max(0, hoveredMaxDamage - hoveredDamage) + "/" + hoveredMaxDamage);
            drawHoveringText(tooltip, mouseX, mouseY);
        }
        int inventoryRows = playerInventory ? (compact ? 5 : 4) : 3;
        drawString(fontRenderer, "Search filters visible items", contentX + 8,
                Math.min(contentY + contentH - 12, gridY + slotSize * inventoryRows + 8), 0xFFB4B8C0);
    }

    private void drawSlot(int x, int y, int size) {
        drawRect(x, y, x + size, y + size, 0xFF111214);
        drawRect(x + 1, y + 1, x + size - 1, y + size - 1, 0xFF8B8B8B);
        drawRect(x + 2, y + 2, x + size - 2, y + size - 2, 0xFF3A3A3A);
    }

    @Override public boolean doesGuiPauseGame() { return false; }
}
