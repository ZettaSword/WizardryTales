package astramusfate.wizardry_tales.gui;

import astramusfate.wizardry_tales.chanting.ChantSkillTree;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.packets.PacketSkillTreeAction;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Separate specialization screen. Purchases are requests; the server validates every rank. */
public final class GuiChantSkillTree extends GuiScreen {
    private static final int AMBER = ChantingUiStyle.GOLD;
    private static final int BACKGROUND = ChantingUiStyle.BACKGROUND;
    private static final int PANEL = ChantingUiStyle.PANEL;
    private static final int ROW = ChantingUiStyle.ROW;
    private static final int MUTED = ChantingUiStyle.MUTED;

    private ChantSkillTree.Branch branch = ChantSkillTree.Branch.CHANTING;
    private final GuiScreen parent;
    private final String highlightNode;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int rowX;
    private int rowY;
    private int rowWidth;
    private int rowHeight = 44;
    private int rowScroll;
    private int tabsY;

    public GuiChantSkillTree(GuiScreen parent) {
        this(parent, ChantSkillTree.Branch.CHANTING, null);
    }

    public GuiChantSkillTree(GuiScreen parent, ChantSkillTree.Branch initialBranch, String highlightNode) {
        this.parent = parent;
        this.branch = initialBranch == null ? ChantSkillTree.Branch.CHANTING : initialBranch;
        this.highlightNode = highlightNode;
    }

    @Override
    public void initGui() {
        panelWidth = Math.min(690, Math.max(420, width - 24));
        panelHeight = Math.min(430, Math.max(300, height - 24));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        tabsY = top + 62;
        rowX = left + 14;
        rowY = top + 99;
        rowWidth = panelWidth - 28;
        if (highlightNode != null) {
            List<ChantSkillTree.Node> nodes = ChantSkillTree.getNodes(branch);
            for (int i = 0; i < nodes.size(); i++) {
                if (highlightNode.equals(nodes.get(i).id)) {
                    int viewportRows = Math.max(1, (top + panelHeight - 45 - rowY) / rowHeight);
                    rowScroll = Math.max(0, Math.min(i, nodes.size() - viewportRows));
                    break;
                }
            }
        }
        buttonList.clear();
        int buttonY = top + panelHeight - 32;
        GuiButton reset = new ChantingUiStyle.Button(1, left + 14, buttonY, 175, 22, "Reset build");
        reset.enabled = ChantSkillTree.isClientTreeEnabled() && ChantSkillTree.isClientResetEnabled();
        buttonList.add(reset);
        buttonList.add(new ChantingUiStyle.Button(2, left + panelWidth - 104, buttonY, 90, 22, "Close"));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        ChantingUiStyle.drawBackdrop(width, height);
        ChantingUiStyle.drawPanel(left, top, panelWidth, panelHeight, BACKGROUND);
        SmoothCodexFont.drawStringWithShadow("MAGICAL SPECIALIZATION", left + 20, top + 10, AMBER);

        int available = Math.max(0, ChantSkillTree.getClientEarned() - ChantSkillTree.getClientSpent());
        String points = "Available " + available + "   |   Spent " + ChantSkillTree.getClientSpent()
                + "   |   Earned " + ChantSkillTree.getClientEarned() + "/" + ChantSkillTree.getClientPointPool();
        SmoothCodexFont.drawString(points, left + 20, top + 29, ChantingUiStyle.TEXT);
        long xp = ChantSkillTree.getClientMagicalExperience();
        long xpProgress = ChantSkillTree.getClientMagicalExperienceProgress();
        long xpRequired = ChantSkillTree.getClientMagicalExperienceRequired();
        String xpText = xpRequired > 0
                ? "Magical Experience " + xp + "  |  " + xpProgress + " / " + xpRequired + " toward next Skill Point"
                : "Magical Experience " + xp + "  |  Maximum progression reached";
        SmoothCodexFont.drawString(xpText, left + 20, top + 45, MUTED);
        int barX = left + 20;
        int barY = top + 58;
        int barWidth = panelWidth - 40;
        drawRect(barX, barY, barX + barWidth, barY + 3, 0xFF100B15);
        if (xpRequired > 0) {
            int fill = (int) Math.min(barWidth,
                    Math.floor(barWidth * (xpProgress / (double) xpRequired)));
            if (fill > 0) drawRect(barX, barY, barX + fill, barY + 3, AMBER);
        }

        int tabWidth = (panelWidth - 36) / 2;
        drawTab(left + 12, tabsY, tabWidth, "WAND CASTING", branch == ChantSkillTree.Branch.WAND, mouseX, mouseY);
        drawTab(left + 24 + tabWidth, tabsY, tabWidth, "CHANTING", branch == ChantSkillTree.Branch.CHANTING, mouseX, mouseY);

        ChantingUiStyle.drawPanel(left + 12, top + 92, panelWidth - 24, panelHeight - 132, PANEL);
        List<ChantSkillTree.Node> nodes = ChantSkillTree.getNodes(branch);
        int viewportTop = rowY;
        int viewportBottom = top + panelHeight - 45;
        int viewportHeight = Math.max(1, viewportBottom - viewportTop);
        int visibleRows = Math.max(1, viewportHeight / rowHeight);
        rowScroll = Math.max(0, Math.min(Math.max(0, nodes.size() - visibleRows), rowScroll));
        enableScissor(rowX + 4, viewportTop, rowWidth - 8, viewportHeight);
        drawConnections(nodes, rowScroll);
        ChantSkillTree.Node hoveredNode = null;
        int y = rowY - rowScroll * rowHeight;
        for (int index = 0; index < nodes.size(); index++) {
            ChantSkillTree.Node node = nodes.get(index);
            int rank = ChantSkillTree.getClientRank(node.id);
            boolean canBuy = ChantSkillTree.canClientPurchase(node);
            boolean highlighted = node.id.equalsIgnoreCase(highlightNode == null ? "" : highlightNode);
            boolean hovered = mouseY >= viewportTop && mouseY < viewportBottom
                    && mouseX >= rowX + 8 && mouseX <= rowX + rowWidth - 8
                    && mouseY >= y && mouseY <= y + rowHeight - 3;
            if (hovered) hoveredNode = node;
            int statusColor = rank >= node.maxRanks ? AMBER : canBuy ? 0xFF9BE07B : 0xFF93899D;
            drawRect(rowX + 8, y, rowX + rowWidth - 8, y + rowHeight - 3,
                    highlighted ? 0xFF3B281F : hovered ? 0xFF34213F : ROW);
            if (hovered || canBuy || highlighted) drawRect(rowX + 8, y, rowX + 10, y + rowHeight - 3,
                    hovered || highlighted ? AMBER : 0xFF8E7131);
            if (highlighted) drawRect(rowX + 10, y, rowX + rowWidth - 8, y + 1, AMBER);

            String name = node.name + "  " + rank + "/" + node.maxRanks;
            SmoothCodexFont.drawStringWithShadow(name, rowX + 17, y + 2, rank > 0 ? AMBER : 0xFFE1C47A);
            String state = rank >= node.maxRanks ? "MAX" : canBuy
                    ? "BUY " + ChantSkillTree.getClientCostPerRank(node) : "LOCKED";
            int stateWidth = SmoothCodexFont.getStringWidth(state) + 10;
            drawStatusPill(rowX + rowWidth - 18 - stateWidth, y + 2, stateWidth, 17, state, statusColor);
            SmoothCodexFont.drawString(node.description, rowX + 17, y + 15, 0xFFE9E1EE);
            String benefit = benefit(node, rank);
            SmoothCodexFont.drawString(benefit, rowX + 17, y + 28, MUTED);
            y += rowHeight;
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        if (!ChantSkillTree.isClientTreeEnabled()) {
            String note = "Skill specialization is disabled by the server.";
            SmoothCodexFont.drawStringWithShadow(note, left + (panelWidth - SmoothCodexFont.getStringWidth(note)) / 2,
                    top + panelHeight / 2, AMBER);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (hoveredNode != null) drawNodeTooltip(getNodeTooltip(hoveredNode), mouseX, mouseY);
    }

    private void drawStatusPill(int x, int y, int pillWidth, int pillHeight, String label, int tint) {
        drawRect(x, y, x + pillWidth, y + pillHeight, 0xFF1E1826);
        drawRect(x, y, x + pillWidth, y + 1, tint);
        drawRect(x, y + pillHeight - 1, x + pillWidth, y + pillHeight, tint);
        drawRect(x, y, x + 1, y + pillHeight, tint);
        drawRect(x + pillWidth - 1, y, x + pillWidth, y + pillHeight, tint);
        SmoothCodexFont.drawString(label, x + 5, y + 2, tint);
    }

    private void drawNodeTooltip(List<String> content, int mouseX, int mouseY) {
        List<String> lines = new ArrayList<>();
        int contentWidth = 0;
        for (String line : content) {
            List<String> wrapped = SmoothCodexFont.listFormattedStringToWidth(line, 260);
            lines.addAll(wrapped);
            for (String part : wrapped) contentWidth = Math.max(contentWidth, SmoothCodexFont.getStringWidth(part));
        }
        int tooltipWidth = Math.min(290, contentWidth + 18);
        int tooltipHeight = lines.size() * SmoothCodexFont.FONT_HEIGHT + 14;
        int x = Math.max(4, Math.min(width - tooltipWidth - 4, mouseX + 12));
        int y = Math.max(4, Math.min(height - tooltipHeight - 4, mouseY + 12));
        ChantingUiStyle.drawPanel(x, y, tooltipWidth, tooltipHeight, 0xFF160E1D);
        int textY = y + 7;
        for (int i = 0; i < lines.size(); i++) {
            SmoothCodexFont.drawString(lines.get(i), x + 9, textY,
                    i == 0 ? AMBER : ChantingUiStyle.TEXT);
            textY += SmoothCodexFont.FONT_HEIGHT;
        }
    }

    private List<String> getNodeTooltip(ChantSkillTree.Node node) {
        List<String> lines = new ArrayList<>();
        int rank = ChantSkillTree.getClientRank(node.id);
        lines.add(node.name);
        lines.add(node.description);
        lines.add("Rank " + rank + "/" + node.maxRanks + " | Cost "
                + ChantSkillTree.getClientCostPerRank(node) + " skill point(s) per rank");
        for (String prerequisite : ChantSkillTree.getClientPrerequisites(node)) {
            String[] parts = prerequisite.split(":", 2);
            ChantSkillTree.Node required = ChantSkillTree.getNode(parts[0]);
            int requiredRank = parts.length == 2 ? Integer.parseInt(parts[1]) : 1;
            lines.add("Requires " + (required == null ? parts[0] : required.name) + " rank " + requiredRank);
        }
        if (node.id.startsWith("wand_efficiency") || node.id.startsWith("wand_speed")
                || node.id.startsWith("wand_potency") || node.id.startsWith("wand_cooldown")
                || node.id.startsWith("wand_focus") || node.id.startsWith("wand_resilience")
                || node.id.startsWith("chanting_efficiency") || node.id.startsWith("chanting_potency")
                || node.id.startsWith("chanting_focus") || node.id.startsWith("chanting_resilience")) {
            lines.add(benefit(node, rank));
        }
        return lines;
    }

    private void drawConnections(List<ChantSkillTree.Node> nodes, int scrollRows) {
        int baseY = rowY - scrollRows * rowHeight;
        for (int childIndex = 0; childIndex < nodes.size(); childIndex++) {
            ChantSkillTree.Node child = nodes.get(childIndex);
            for (String prerequisite : ChantSkillTree.getClientPrerequisites(child)) {
                String[] parts = prerequisite.split(":", 2);
                for (int parentIndex = 0; parentIndex < childIndex; parentIndex++) {
                    if (!nodes.get(parentIndex).id.equalsIgnoreCase(parts[0])) continue;
                    int y1 = baseY + (parentIndex + 1) * rowHeight - 3;
                    int y2 = baseY + childIndex * rowHeight;
                    int requiredRank = parts.length == 2 ? Integer.parseInt(parts[1]) : 1;
                    int color = ChantSkillTree.getClientRank(parts[0]) >= requiredRank ? AMBER : 0xFF4B4E54;
                    drawRect(rowX + 3, y1, rowX + 5, y2, color);
                    break;
                }
            }
        }
    }

    private void enableScissor(int x, int y, int w, int h) {
        ScaledResolution resolution = new ScaledResolution(mc);
        int scale = resolution.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * scale, (height - y - h) * scale, Math.max(1, w * scale), Math.max(1, h * scale));
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int delta = Mouse.getEventDWheel();
        if (delta == 0) return;
        int mouseX = Mouse.getEventX() * width / mc.displayWidth;
        int mouseY = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        int viewportTop = rowY;
        int viewportBottom = top + panelHeight - 45;
        if (mouseX < rowX || mouseX > rowX + rowWidth || mouseY < viewportTop || mouseY >= viewportBottom) return;
        int visibleRows = Math.max(1, (viewportBottom - viewportTop) / rowHeight);
        int count = ChantSkillTree.getNodes(branch).size();
        int maximum = Math.max(0, count - visibleRows);
        rowScroll = Math.max(0, Math.min(maximum, rowScroll + (delta > 0 ? -1 : 1)));
    }

    private String benefit(ChantSkillTree.Node node, int rank) {
        if (node.id.startsWith("wand_efficiency")) {
            double rate = ChantSkillTree.getClientWandManaReductionPerRank();
            return reductionLine(rank, node.maxRanks, reducedPercent(rank, rate), nextReducedPercent(rank, rate), "wand mana");
        }
        if (node.id.startsWith("wand_speed")) {
            double rate = ChantSkillTree.getClientWandCastSpeedPerRank();
            return reductionLine(rank, node.maxRanks, reducedPercent(rank, rate), nextReducedPercent(rank, rate), "charge-up time");
        }
        if (node.id.startsWith("wand_potency")) {
            double rate = ChantSkillTree.getClientWandPotencyPerRank() * 100.0D;
            return potencyLine(rank, node.maxRanks, rank * rate, rate, "wand potency");
        }
        if (node.id.startsWith("wand_cooldown")) {
            double rate = ChantSkillTree.getClientWandCooldownReductionPerRank();
            return reductionLine(rank, node.maxRanks, reducedPercent(rank, rate), nextReducedPercent(rank, rate), "cooldown");
        }
        if (node.id.startsWith("wand_resilience") || node.id.startsWith("wand_focus")) {
            double rate = ChantSkillTree.getClientWandMasteryPotencyPerRank() * 100.0D;
            return potencyLine(rank, node.maxRanks, rank * rate, rate, "wand potency");
        }
        if (node.id.startsWith("chanting_efficiency")) {
            double rate = ChantSkillTree.getClientChantManaReductionPerRank();
            return reductionLine(rank, node.maxRanks, reducedPercent(rank, rate), nextReducedPercent(rank, rate), "chant mana");
        }
        if (node.id.startsWith("chanting_potency") || node.id.startsWith("chanting_focus")) {
            double rate = ChantSkillTree.getClientChantPotencyPerRank() * 100.0D;
            return potencyLine(rank, node.maxRanks, rank * rate, rate, "chant potency");
        }
        if (node.id.startsWith("chanting_resilience")) {
            double rate = ChantSkillTree.getClientStrainReductionPerSkillRank();
            double current = Math.min(0.8D, rank * rate) * 100.0D;
            double next = Math.max(0.0D, Math.min(0.8D, (rank + 1) * rate) - Math.min(0.8D, rank * rate)) * 100.0D;
            if (rank >= node.maxRanks) return String.format(java.util.Locale.ROOT,
                    "Current: %.0f%% less magical strain (max)", current);
            return String.format(java.util.Locale.ROOT,
                    "Current: %.0f%% less magical strain | Next rank: %.0f%% less", current, next);
        }
        String[] prerequisites = ChantSkillTree.getClientPrerequisites(node);
        String prerequisite = prerequisites.length == 0 ? "No prerequisite"
                : "Requires " + prerequisites[0].replace('_', ' ').replace(':', ' ');
        return prerequisite + " | Cost: " + ChantSkillTree.getClientCostPerRank(node) + " point(s)";
    }

    private double reducedPercent(int rank, double perRank) {
        return Math.min(0.75D, Math.max(0, rank) * perRank) * 100.0D;
    }

    private double nextReducedPercent(int rank, double perRank) {
        return Math.max(0.0D, Math.min(0.75D, (rank + 1) * perRank)
                - Math.min(0.75D, rank * perRank)) * 100.0D;
    }

    private String reductionLine(int rank, int max, double current, double next, String label) {
        if (rank >= max) return String.format(java.util.Locale.ROOT, "Current: %.0f%% less %s (max)", current, label);
        return String.format(java.util.Locale.ROOT, "Current: %.0f%% less %s | Next rank: %.0f%% less",
                current, label, next);
    }

    private String potencyLine(int rank, int max, double current, double next, String label) {
        if (rank >= max) return String.format(java.util.Locale.ROOT, "Current: +%.0f%% %s (max)", current, label);
        return String.format(java.util.Locale.ROOT, "Current: +%.0f%% %s | Next rank: +%.0f%%",
                current, label, next);
    }

    private void drawTab(int x, int y, int w, String text, boolean selected, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + 26;
        drawRect(x, y, x + w, y + 26, selected ? 0xFF3A2B1D : hover ? 0xFF34213F : PANEL);
        drawRect(x, y, x + w, y + 1, selected ? AMBER : ChantingUiStyle.PANEL_EDGE);
        drawRect(x, y + 25, x + w, y + 26, selected ? AMBER : ChantingUiStyle.PANEL_EDGE);
        SmoothCodexFont.drawString(text,
                x + (w - SmoothCodexFont.getStringWidth(text)) / 2,
                y + (26 - SmoothCodexFont.FONT_HEIGHT) / 2,
                selected ? 0xFFFFE6B7 : MUTED);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) return;
        int tabWidth = (panelWidth - 36) / 2;
        if (mouseY >= tabsY && mouseY <= tabsY + 26) {
            if (mouseX >= left + 12 && mouseX <= left + 12 + tabWidth) {
                branch = ChantSkillTree.Branch.WAND;
                rowScroll = 0;
            } else if (mouseX >= left + 24 + tabWidth && mouseX <= left + panelWidth - 12) {
                branch = ChantSkillTree.Branch.CHANTING;
                rowScroll = 0;
            }
            return;
        }
        int viewportBottom = top + panelHeight - 45;
        if (mouseY < rowY || mouseY >= viewportBottom) return;
        int y = rowY - rowScroll * rowHeight;
        for (ChantSkillTree.Node node : ChantSkillTree.getNodes(branch)) {
            if (mouseX >= rowX + 8 && mouseX <= rowX + rowWidth - 8
                    && mouseY >= y && mouseY <= y + rowHeight - 3) {
                if (ChantSkillTree.canClientPurchase(node)) {
                    PacketMagic.net.sendToServer(new PacketSkillTreeAction(node.id));
                }
                return;
            }
            y += rowHeight;
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 1) PacketMagic.net.sendToServer(PacketSkillTreeAction.reset());
        if (button.id == 2) mc.displayGuiScreen(parent);
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
