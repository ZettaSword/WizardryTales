package astramusfate.wizardry_tales.gui;

import astramusfate.wizardry_tales.chanting.ChantingCodex;
import astramusfate.wizardry_tales.chanting.ChantSkillTree;
import astramusfate.wizardry_tales.chanting.ChantKeyword;
import astramusfate.wizardry_tales.chanting.ChantTheme;
import astramusfate.wizardry_tales.chanting.MagicalLoad;
import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.List;

/** Scrollable Chanting encyclopedia and specialization guide. */
public final class GuiChantingCodex extends GuiScreen {
    private static final int AMBER = 0xFFFFC45B;
    private static final int BACKGROUND = 0xFF160E1D;
    private static final int PANEL = 0xFF1E1428;
    private static final int PANEL_EDGE = 0xFF49305C;
    private static final int ROW = 0xFF281B35;
    private static final int ROW_HOVER = 0xFF34223F;
    private static final int ROW_ACTIVE = 0xFF3B281F;
    private static final int FIELD = 0xFF170F20;
    private static final int DIVIDER = 0xFF49334B;
    private static final int MUTED = 0xFFB4AABD;
    private static final int ROW_HEIGHT = 29;
    private static final int ROW_STEP = 35;
    private static final int ICON_PALETTE = 0;
    private static final int ICON_SKILL_TREE = 1;
    private static final int ICON_STAR = 2;
    private static final int ICON_MICROPHONE = 3;
    private static final int ICON_LIST = 4;
    private static final int ICON_POWER = 5;
    private static final int ICON_CUBE = 6;
    private static final int ICON_SLIDERS = 7;
    private static final int ICON_LINKS = 8;
    private static final int ICON_FILTER = 9;

    private final EntityPlayer player;
    private ChantingCodex.Category category = ChantingCodex.Category.POWERS;
    private ChantingCodex.Feature selected;
    private int scroll;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int listX;
    private int listY;
    private int listWidth;
    private int listHeight;
    private int scrollbarX;
    private int scrollbarY;
    private int scrollbarHeight;
    private int scrollbarThumbHeight;
    private int scrollbarThumbY;
    private boolean draggingScrollbar;
    private int scrollbarDragOffset;
    private int detailPanelX;
    private int detailPanelY;
    private int detailPanelWidth;
    private int detailPanelBottom;
    private int detailScroll;
    private int detailMaxScroll;
    private int detailScrollbarX;
    private int detailScrollbarY;
    private int detailScrollbarHeight;
    private int detailScrollbarThumbHeight;
    private int detailScrollbarThumbY;
    private boolean draggingDetailScrollbar;
    private int detailScrollbarDragOffset;

    public GuiChantingCodex(EntityPlayer player) {
        this.player = player;
    }

    @Override
    public void initGui() {
        super.initGui();
        panelWidth = Math.max(220, Math.min(770, width - 12));
        panelHeight = Math.max(190, Math.min(690, height - 12));
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        listX = panelX + 14;
        boolean compactTabs = panelWidth < 580;
        int tabRows = compactTabs ? 2 : 1;
        int tabHeight = compactTabs ? 22 : 28;
        int tabGapY = compactTabs ? 3 : 0;
        detailPanelY = panelY + (compactTabs ? 72 : 80) + tabRows * tabHeight + tabGapY + 10;
        listY = detailPanelY + 36;
        listWidth = (panelWidth - 42) / 2;
        listHeight = panelY + panelHeight - 14 - listY;
        detailPanelX = listX + listWidth + 16;
        detailPanelWidth = panelX + panelWidth - 14 - detailPanelX;
        detailPanelBottom = panelY + panelHeight - 14;
        buttonList.clear();
        // The color picker occupies the previously empty first slot. Let all
        // four controls use the full row so their labels remain readable.
        int controlsWidth = panelWidth - 28;
        int controlGap = controlsWidth < 300 ? 3 : 5;
        int controlButtonWidth = (controlsWidth - controlGap * 3) / 4;
        int settingsX = panelX + 14;
        int controlsY = panelY + 47;
        boolean compactControls = controlsWidth < 340;
        buttonList.add(new CodexButton(505, settingsX,
                controlsY, controlButtonWidth, 22, compactControls ? "Color" : "Color picker"));
        buttonList.add(new CodexButton(503, settingsX + controlButtonWidth + controlGap,
                controlsY, controlButtonWidth, 22, compactControls ? "Skills" : "Skill tree"));
        buttonList.add(new CodexButton(501, settingsX + (controlButtonWidth + controlGap) * 2,
                controlsY, controlButtonWidth, 22, compactControls ? "Word" : "Word: mana"));
        buttonList.add(new CodexButton(502,
                settingsX + (controlButtonWidth + controlGap) * 3,
                controlsY, controlButtonWidth, 22, compactControls ? "Voice" : "Voice settings"));
        buttonList.add(new CodexButton(504, detailPanelX + 12,
                panelY + panelHeight - 42, detailPanelWidth - 24, 24,
                panelWidth < 520 ? "Skill requirements" : "View specialization requirements"));
        selectFirstFeature();
    }

    private void selectFirstFeature() {
        List<ChantingCodex.Feature> features = ChantingCodex.getFeatures(category);
        selected = features.isEmpty() ? null : features.get(0);
    }

    private int getTabsY() {
        return panelY + (panelWidth < 580 ? 72 : 80);
    }

    private void updateScrollbar(int itemCount, int visibleRows) {
        scrollbarX = listX + listWidth - 6;
        scrollbarY = listY;
        scrollbarHeight = Math.max(24, Math.min(listHeight - 18, visibleRows * ROW_STEP - 5));
        int maximum = Math.max(0, itemCount - visibleRows);
        scrollbarThumbHeight = itemCount <= 0 ? scrollbarHeight
                : Math.max(16, scrollbarHeight * visibleRows / itemCount);
        scrollbarThumbHeight = Math.min(scrollbarHeight, scrollbarThumbHeight);
        int travel = scrollbarHeight - scrollbarThumbHeight;
        scrollbarThumbY = scrollbarY + (maximum == 0 ? 0 : travel * scroll / maximum);
    }

    private void setScrollFromMouse(int mouseY) {
        int visibleRows = Math.max(1, (listHeight - 17) / ROW_STEP);
        int count = ChantingCodex.getFeatures(category).size();
        int maximum = Math.max(0, count - visibleRows);
        int travel = Math.max(1, scrollbarHeight - scrollbarThumbHeight);
        int thumbTop = Math.max(scrollbarY, Math.min(scrollbarY + travel,
                mouseY - scrollbarDragOffset));
        scroll = Math.max(0, Math.min(maximum, (thumbTop - scrollbarY) * maximum / travel));
        scrollbarThumbY = thumbTop;
    }

    private void drawFramedPanel(int x, int y, int panelW, int panelH, int fill, int edge) {
        if (panelW < 2 || panelH < 2) return;
        drawRect(x, y, x + panelW, y + panelH, fill);
        drawRect(x, y, x + panelW, y + 1, edge);
        drawRect(x, y + panelH - 1, x + panelW, y + panelH, edge);
        drawRect(x, y, x + 1, y + panelH, edge);
        drawRect(x + panelW - 1, y, x + panelW, y + panelH, edge);
        int corner = Math.min(7, Math.min(panelW / 3, panelH / 3));
        int gold = 0xFF79542F;
        drawRect(x + 1, y + 1, x + corner, y + 2, gold);
        drawRect(x + 1, y + 1, x + 2, y + corner, gold);
        drawRect(x + panelW - corner, y + 1, x + panelW - 1, y + 2, gold);
        drawRect(x + panelW - 2, y + 1, x + panelW - 1, y + corner, gold);
        drawRect(x + 1, y + panelH - 2, x + corner, y + panelH - 1, gold);
        drawRect(x + 1, y + panelH - corner, x + 2, y + panelH - 1, gold);
        drawRect(x + panelW - corner, y + panelH - 2, x + panelW - 1, y + panelH - 1, gold);
        drawRect(x + panelW - 2, y + panelH - corner, x + panelW - 1, y + panelH - 1, gold);
    }

    private void drawSectionDivider(int x, int y, int dividerWidth) {
        if (dividerWidth < 8) return;
        int center = x + dividerWidth / 2;
        drawRect(x, y, center - 5, y + 1, DIVIDER);
        drawRect(center + 5, y, x + dividerWidth, y + 1, DIVIDER);
        drawRect(center - 2, y - 2, center + 2, y + 2, AMBER);
        drawRect(center - 4, y - 1, center + 4, y + 1, 0xFF8A633C);
    }

    private void drawFeatureBadge(int x, int y, int badgeW, int badgeH) {
        drawRect(x, y, x + badgeW, y + badgeH, FIELD);
        drawRect(x + 4, y, x + badgeW - 4, y + 1, AMBER);
        drawRect(x + 4, y + badgeH - 1, x + badgeW - 4, y + badgeH, AMBER);
        drawRect(x, y + 4, x + 1, y + badgeH - 4, AMBER);
        drawRect(x + badgeW - 1, y + 4, x + badgeW, y + badgeH - 4, AMBER);
        drawRect(x + 1, y + 2, x + 4, y + 5, AMBER);
        drawRect(x + badgeW - 4, y + 2, x + badgeW - 1, y + 5, AMBER);
        drawRect(x + 1, y + badgeH - 5, x + 4, y + badgeH - 2, AMBER);
        drawRect(x + badgeW - 4, y + badgeH - 5, x + badgeW - 1, y + badgeH - 2, AMBER);
    }

    private void drawCodexStar(int centerX, int centerY, int color) {
        drawCodexIcon(ICON_STAR, centerX, centerY, 25.0F, color);
    }

    private void drawStatusPill(int x, int y, int pillW, int pillH, String label, int tint) {
        int fill = tint == 0xFF6CBF86 ? 0xFF1C2A24 : tint == 0xFF8F8BC5 ? 0xFF252235 : 0xFF28232D;
        drawRect(x, y, x + pillW, y + pillH, fill);
        drawRect(x, y, x + pillW, y + 1, tint);
        drawRect(x, y + pillH - 1, x + pillW, y + pillH, tint);
        drawRect(x, y, x + 1, y + pillH, tint);
        drawRect(x + pillW - 1, y, x + pillW, y + pillH, tint);
        SmoothCodexFont.drawString(label, x + 5, y + Math.max(0, (pillH - SmoothCodexFont.FONT_HEIGHT) / 2), tint == 0xFF6CBF86 ? 0xFF9BE3AB : tint);
    }

    private void drawCategoryGlyph(int categoryIndex, int centerX, int centerY, int color) {
        int icon;
        switch (categoryIndex) {
            case 0: icon = ICON_STAR; break;
            case 1: icon = ICON_POWER; break;
            case 2: icon = ICON_CUBE; break;
            case 3: icon = ICON_SLIDERS; break;
            case 4: icon = ICON_LINKS; break;
            case 5: icon = ICON_PALETTE; break;
            default: icon = ICON_FILTER; break;
        }
        drawCodexIcon(icon, centerX, centerY, 16.0F, color);
    }

    private static void drawCodexIcon(int icon, int centerX, int centerY, float size, int color) {
        float scale = size / 16.0F;
        GlStateManager.pushMatrix();
        GlStateManager.translate(centerX, centerY, 0.0F);
        GlStateManager.scale(scale, scale, 1.0F);
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
        GL11.glLineWidth(1.25F);
        GlStateManager.color(((color >> 16) & 255) / 255.0F,
                ((color >> 8) & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);

        switch (icon) {
            case ICON_PALETTE:
                codexEllipse(0.0F, 0.0F, 6.0F, 5.5F);
                codexCircle(-2.2F, -1.6F, 1.0F);
                codexCircle(1.2F, -2.0F, 0.8F);
                codexCircle(3.0F, 0.5F, 0.7F);
                break;
            case ICON_SKILL_TREE:
                codexLine(0.0F, 5.0F, 0.0F, 0.0F);
                codexLine(0.0F, 0.0F, -4.5F, -4.0F);
                codexLine(0.0F, 0.0F, 4.5F, -4.0F);
                codexCircle(0.0F, 5.0F, 1.4F);
                codexCircle(0.0F, 0.0F, 1.4F);
                codexCircle(-4.5F, -4.0F, 1.4F);
                codexCircle(4.5F, -4.0F, 1.4F);
                break;
            case ICON_STAR:
                codexPolyline(new float[]{0, -7, 1.7F, -1.7F, 7, 0, 1.7F, 1.7F,
                        0, 7, -1.7F, 1.7F, -7, 0, -1.7F, -1.7F}, true);
                break;
            case ICON_MICROPHONE:
                codexEllipse(0.0F, -1.7F, 2.4F, 4.2F);
                codexLine(-4.0F, -1.0F, -4.0F, 0.0F);
                codexLine(-4.0F, 0.0F, -2.8F, 2.6F);
                codexLine(-2.8F, 2.6F, 0.0F, 3.8F);
                codexLine(0.0F, 3.8F, 2.8F, 2.6F);
                codexLine(2.8F, 2.6F, 4.0F, 0.0F);
                codexLine(4.0F, 0.0F, 4.0F, -1.0F);
                codexLine(0.0F, 3.8F, 0.0F, 6.0F);
                codexLine(-2.5F, 6.0F, 2.5F, 6.0F);
                break;
            case ICON_LIST:
                for (int line = -4; line <= 4; line += 4) {
                    codexCircle(-4.2F, line, 0.7F);
                    codexLine(-1.5F, line, 5.0F, line);
                }
                break;
            case ICON_POWER:
                codexPolyline(new float[]{0, -7, -1.2F, -3.2F, -4.0F, -0.5F,
                        -4.5F, 2.5F, -2.3F, 5.5F, 0.8F, 6.2F, 4.0F, 3.2F,
                        4.2F, 0.5F, 2.2F, -2.2F, 1.0F, -4.2F}, true);
                codexPolyline(new float[]{0.2F, 4.0F, -0.8F, 1.5F, 1.0F, -1.0F,
                        2.0F, 1.4F, 0.2F, 4.0F}, false);
                break;
            case ICON_CUBE:
                codexPolyline(new float[]{0, -6, 5, -3, 5, 3, 0, 6,
                        -5, 3, -5, -3, 0, -6}, false);
                codexLine(0.0F, -6.0F, 0.0F, 0.0F);
                codexLine(-5.0F, -3.0F, 0.0F, 0.0F);
                codexLine(5.0F, -3.0F, 0.0F, 0.0F);
                codexLine(0.0F, 0.0F, 0.0F, 6.0F);
                break;
            case ICON_SLIDERS:
                codexLine(-6.0F, -4.0F, 6.0F, -4.0F);
                codexLine(-6.0F, 0.0F, 6.0F, 0.0F);
                codexLine(-6.0F, 4.0F, 6.0F, 4.0F);
                codexCircle(-2.5F, -4.0F, 1.5F);
                codexCircle(2.0F, 0.0F, 1.5F);
                codexCircle(-1.0F, 4.0F, 1.5F);
                break;
            case ICON_LINKS:
                codexEllipse(-2.5F, 0.0F, 3.7F, 2.4F);
                codexEllipse(2.5F, 0.0F, 3.7F, 2.4F);
                break;
            case ICON_FILTER:
                codexPolyline(new float[]{-6, -5, 6, -5, 2.0F, -0.5F,
                        2.0F, 1.5F, 1.0F, 2.5F, 1.0F, 6.0F,
                        -1.0F, 6.0F, -1.0F, 2.5F, -2.0F, 1.5F,
                        -2.0F, -0.5F, -6, -5}, false);
                break;
            default:
                break;
        }

        GL11.glLineWidth(1.0F);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private static void codexLine(float x1, float y1, float x2, float y2) {
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2f(x1, y1);
        GL11.glVertex2f(x2, y2);
        GL11.glEnd();
    }

    private static void codexCircle(float centerX, float centerY, float radius) {
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI * 2.0D / 16.0D;
            GL11.glVertex2d(centerX + Math.cos(angle) * radius,
                    centerY + Math.sin(angle) * radius);
        }
        GL11.glEnd();
    }

    private static void codexEllipse(float centerX, float centerY, float radiusX, float radiusY) {
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 20; i++) {
            double angle = i * Math.PI * 2.0D / 20.0D;
            GL11.glVertex2d(centerX + Math.cos(angle) * radiusX,
                    centerY + Math.sin(angle) * radiusY);
        }
        GL11.glEnd();
    }

    private static void codexPolyline(float[] points, boolean closed) {
        GL11.glBegin(closed ? GL11.GL_LINE_LOOP : GL11.GL_LINE_STRIP);
        for (int i = 0; i + 1 < points.length; i += 2) {
            GL11.glVertex2f(points[i], points[i + 1]);
        }
        GL11.glEnd();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawGradientRect(0, 0, width, height, 0xFF0B0711, 0xFF1B1025);
        drawFramedPanel(panelX, panelY, panelWidth, panelHeight, BACKGROUND, PANEL_EDGE);

        String heading = "CHANTING CODEX";
        int headerX = panelWidth < 520 ? panelX + 12 : panelX + 48;
        drawCodexStar(headerX - 25, panelY + 19, AMBER);
        SmoothCodexFont.drawStringWithShadow(heading, headerX, panelY + 7, AMBER);
        if (panelWidth >= 450) {
            SmoothCodexFont.drawString(panelWidth < 700 ? "Encyclopedia / specialization"
                    : "All entries are documented; specialization controls casting access.", headerX, panelY + 25, MUTED);
        }
        String progress = ChantingCodex.featureCount() + " FEATURES";
        int badgeWidth = SmoothCodexFont.getStringWidth(progress) + 22;
        int badgeX = panelX + panelWidth - badgeWidth - 12;
        drawFeatureBadge(badgeX, panelY + 5, badgeWidth, 17);
        SmoothCodexFont.drawString(progress, badgeX + (badgeWidth - SmoothCodexFont.getStringWidth(progress)) / 2,
                panelY + 9, AMBER);
        boolean compactHeader = panelWidth < 450;
        String skills = compactHeader
                ? "Pts " + ChantSkillTree.getClientEarned() + "/" + ChantSkillTree.getClientPointPool()
                    + "  |  C " + ChantSkillTree.getClientBranchSpent(ChantSkillTree.Branch.CHANTING)
                    + "  |  W " + ChantSkillTree.getClientBranchSpent(ChantSkillTree.Branch.WAND)
                : "Skill points " + ChantSkillTree.getClientEarned() + "/" + ChantSkillTree.getClientPointPool()
                    + "  |  Chanting " + ChantSkillTree.getClientBranchSpent(ChantSkillTree.Branch.CHANTING)
                    + "  |  Wand " + ChantSkillTree.getClientBranchSpent(ChantSkillTree.Branch.WAND);
        int skillsX = compactHeader ? panelX + 12 : Math.max(panelX + 12,
                panelX + panelWidth - SmoothCodexFont.getStringWidth(skills) - 22);
        SmoothCodexFont.drawString(skills, skillsX, panelY + 25, MUTED);
        for (net.minecraft.client.gui.GuiButton button : buttonList) {
            if (button.id == 501) {
                button.displayString = panelWidth < 368 ? "Word" : "Word: " + shortKeyword(ChantKeyword.getClient());
                break;
            }
        }
        int tabGap = 4;
        boolean compactTabs = panelWidth < 580;
        int columns = compactTabs ? 4 : ChantingCodex.Category.values().length;
        int tabRows = compactTabs ? 2 : 1;
        int tabHeight = compactTabs ? 22 : 28;
        int tabGapY = compactTabs ? 3 : 0;
        int tabWidth = (panelWidth - 28 - tabGap * (columns - 1)) / columns;
        int index = 0;
        for (ChantingCodex.Category tab : ChantingCodex.Category.values()) {
            int column = index % columns;
            int row = index / columns;
            int tabX = panelX + 14 + column * (tabWidth + tabGap);
            int tabY = getTabsY() + row * (tabHeight + tabGapY);
            boolean active = tab == category;
            boolean hover = mouseX >= tabX && mouseX <= tabX + tabWidth && mouseY >= tabY && mouseY <= tabY + tabHeight;
            drawRect(tabX, tabY, tabX + tabWidth, tabY + tabHeight,
                    active ? 0xFF3A2B1D : (hover ? ROW_HOVER : PANEL));
            drawRect(tabX, tabY, tabX + tabWidth, tabY + 1, active ? AMBER : PANEL_EDGE);
            drawRect(tabX, tabY + tabHeight - 1, tabX + tabWidth, tabY + tabHeight,
                    active ? AMBER : 0xFF30213B);
            int glyphX = tabX + Math.max(8, tabWidth / 2 - (SmoothCodexFont.getStringWidth(tab.title) + 9) / 2);
            if (tabWidth >= 82) drawCategoryGlyph(index, glyphX + 3, tabY + tabHeight / 2,
                    active ? AMBER : MUTED);
            String label = tab.title;
            if (tabWidth < SmoothCodexFont.getStringWidth(label) + 6) label = compactTabLabel(tab);
            int textX = tabWidth >= 82 ? glyphX + 10 : tabX + (tabWidth - SmoothCodexFont.getStringWidth(label)) / 2;
            if (textX + SmoothCodexFont.getStringWidth(label) > tabX + tabWidth - 5) {
                textX = tabX + (tabWidth - SmoothCodexFont.getStringWidth(label)) / 2;
            }
            SmoothCodexFont.drawString(label, textX, tabY + (tabHeight - SmoothCodexFont.FONT_HEIGHT) / 2, active ? 0xFFFFE6B7 : 0xFFD4C8DC);
            index++;
        }

        drawFramedPanel(listX, detailPanelY, listWidth, panelY + panelHeight - 14 - detailPanelY,
                PANEL, PANEL_EDGE);
        drawFramedPanel(detailPanelX, detailPanelY, detailPanelWidth, detailPanelBottom - detailPanelY,
                PANEL, PANEL_EDGE);
        SmoothCodexFont.drawString(category == ChantingCodex.Category.OVERVIEW
                ? "INTRODUCTION" : category.title.toUpperCase() + "  -  ENTRIES", listX + 14, detailPanelY + 9, 0xFFE7D6EE);
        drawSectionDivider(listX + 14, detailPanelY + 25, listWidth - 28);
        drawSectionDivider(detailPanelX + 14, detailPanelY + 25, detailPanelWidth - 28);

        List<ChantingCodex.Feature> features = ChantingCodex.getFeatures(category);
        int rowY = listY;
        int rowH = ROW_HEIGHT;
        int visibleRows = Math.max(1, (listHeight - 8) / ROW_STEP);
        scroll = Math.min(scroll, Math.max(0, features.size() - visibleRows));
        updateScrollbar(features.size(), visibleRows);
        if (category == ChantingCodex.Category.OVERVIEW) {
            String intro = "Skill tree and Magical Strain";
            drawRect(listX + 8, rowY, listX + listWidth - 8, rowY + rowH, ROW_ACTIVE);
            drawRect(listX + 8, rowY, listX + 10, rowY + rowH, AMBER);
            SmoothCodexFont.drawSplitString(intro, listX + 17, rowY + 7, listWidth - 34, 0xFFFFD993);
            drawOverview(detailPanelX, detailPanelY + 8, detailPanelWidth, detailPanelBottom);
        }
        for (int i = scroll; i < features.size() && i < scroll + visibleRows; i++) {
            ChantingCodex.Feature feature = features.get(i);
            boolean hover = mouseX >= listX + 8 && mouseX <= listX + listWidth - 8
                    && mouseY >= rowY && mouseY <= rowY + rowH;
            if (hover && selected != feature) {
                selected = feature;
                detailScroll = 0;
            }
            boolean active = selected == feature;
            boolean available = ChantingCodex.canClientUseFeature(feature);
            boolean disabled = ChantingCodex.isClientFeatureDisabled(feature);
            drawRect(listX + 8, rowY, listX + listWidth - 8, rowY + rowH,
                    active ? ROW_ACTIVE : (hover ? ROW_HOVER : ROW));
            if (active) {
                drawRect(listX + 8, rowY, listX + 10, rowY + rowH, AMBER);
                drawRect(listX + 10, rowY, listX + listWidth - 8, rowY + 1, 0xFFE9A949);
            }
            int color = disabled ? MUTED : available ? (active ? 0xFFFFD477 : 0xFFE6C47E) : 0xFFC1B6C7;
            SmoothCodexFont.drawStringWithShadow((disabled ? "x  " : available ? "+  " : "-  ") + feature.name,
                    listX + 16, rowY + (rowH - SmoothCodexFont.FONT_HEIGHT) / 2, color);
            String status = disabled ? "OFF" : available ? "READY" : "SKILL";
            int statusWidth = SmoothCodexFont.getStringWidth(status) + 10;
            int statusX = listX + listWidth - 17 - statusWidth;
            drawStatusPill(statusX, rowY + 6, statusWidth, 16, status,
                    disabled ? 0xFF6D6574 : available ? 0xFF6CBF86 : 0xFF8F8BC5);
            rowY += ROW_STEP;
        }
        if (category != ChantingCodex.Category.OVERVIEW && features.size() > visibleRows) {
            drawRect(scrollbarX, scrollbarY, scrollbarX + 3,
                    scrollbarY + scrollbarHeight, FIELD);
            drawRect(scrollbarX, scrollbarThumbY, scrollbarX + 3,
                    scrollbarThumbY + scrollbarThumbHeight, draggingScrollbar ? AMBER : 0xFF967BAA);
            SmoothCodexFont.drawString("Mouse wheel or drag the bar", listX + 14, panelY + panelHeight - 28, MUTED);
        }

        net.minecraft.client.gui.GuiButton requirementsButton = null;
        for (net.minecraft.client.gui.GuiButton button : buttonList) {
            if (button.id == 504) {
                requirementsButton = button;
                break;
            }
        }
        boolean selectedDisabled = selected == null || ChantingCodex.isClientFeatureDisabled(selected);
        if (requirementsButton != null) {
            requirementsButton.enabled = !selectedDisabled;
            if (selectedDisabled) requirementsButton.displayString = "Disabled by server";
            else requirementsButton.displayString = panelWidth < 520 ? "Skill requirements"
                    : "View specialization requirements";
        }

        if (selected != null) drawDetails(detailPanelX, detailPanelY + 8,
                detailPanelWidth, detailPanelBottom, selected);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private String shortKeyword(String keyword) {
        return keyword.length() <= 8 ? keyword : keyword.substring(0, 8) + "…";
    }

    @Override
    protected void actionPerformed(net.minecraft.client.gui.GuiButton button) {
        if (button.id == 505) mc.displayGuiScreen(new GuiChantColorPicker(this));
        if (button.id == 501) mc.displayGuiScreen(new GuiChantKeyword(this));
        if (button.id == 502) mc.displayGuiScreen(new GuiVoiceSettings(this));
        if (button.id == 503) mc.displayGuiScreen(new GuiChantSkillTree(this));
        if (button.id == 504) {
            String node = selected == null ? null : ChantSkillTree.getClientFeatureNodeRequirement(selected);
            mc.displayGuiScreen(new GuiChantSkillTree(this, ChantSkillTree.Branch.CHANTING, node));
        }
    }

    private void drawDetails(int x, int y, int w, int bottom, ChantingCodex.Feature feature) {
        boolean available = ChantingCodex.canClientUseFeature(feature);
        boolean disabled = ChantingCodex.isClientFeatureDisabled(feature);
        int viewportTop = y + 2;
        int viewportBottom = bottom - 38;
        int viewportHeight = Math.max(1, viewportBottom - viewportTop);
        detailScroll = Math.min(detailScroll, detailMaxScroll);
        enableDetailsScissor(x + 4, viewportTop, w - 12, viewportHeight);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, -detailScroll, 0.0F);

        int iconSize = Math.min(60, Math.max(44, w - 30));
        int iconX = x + (w - iconSize) / 2;
        drawFramedPanel(iconX, y + 4, iconSize, iconSize, FIELD, PANEL_EDGE);
        drawRect(iconX + 3, y + 3 + iconSize, iconX + iconSize - 3, y + 4 + iconSize, AMBER);
        drawFeatureIcon(x + w / 2, y + 4 + iconSize / 2, feature);

        int textY = y + 4 + iconSize + 10;
        SmoothCodexFont.drawStringWithShadow(feature.name,
                x + (w - SmoothCodexFont.getStringWidth(feature.name)) / 2, textY, AMBER);
        textY += 19;
        String subtitle = getDiscipline(feature) + " / " + feature.difficulty.numeral + " - " + feature.difficulty.title;
        SmoothCodexFont.drawString(subtitle,
                x + (w - SmoothCodexFont.getStringWidth(subtitle)) / 2, textY, MUTED);
        textY += 20;
        String state = disabled ? "Disabled by server"
                : available ? "Available" : "Specialization required";
        int stateColor = disabled ? MUTED : available ? 0xFF78D191 : 0xFF83B8EF;
        int stateWidth = Math.min(w - 24, SmoothCodexFont.getStringWidth(state) + 14);
        drawStatusPill(x + 12, textY, stateWidth, 16, state,
                disabled ? 0xFF8A778F : available ? 0xFF6CBF86 : 0xFF8F8BC5);
        textY += 24;
        drawRect(x + 12, textY, x + w - 12, textY + 1, DIVIDER);
        textY += 16;

        SmoothCodexFont.drawString("WHAT IT DOES", x + 12, textY, AMBER);
        textY = drawWrappedText(feature.description, x + 12, textY + 17, w - 28, 0xFFF0F0F0) + 12;
        SmoothCodexFont.drawString("PRACTICAL APPLICATIONS", x + 12, textY, AMBER);
        textY = drawWrappedText(feature.usefulness, x + 12, textY + 17, w - 28, 0xFFF0F0F0) + 12;

        SmoothCodexFont.drawString("MAGICAL REQUIREMENTS", x + 12, textY, AMBER);
        textY += 18;
        String nodeId = ChantSkillTree.getClientFeatureNodeRequirement(feature);
        ChantSkillTree.Node node = nodeId == null ? null : ChantSkillTree.getNode(nodeId);
        String specialization;
        if (!ChantSkillTree.isClientTreeEnabled()) {
            specialization = "Specialization is disabled by server configuration.";
        } else if (node == null) {
            specialization = "No specialization node required.";
        } else {
            int rank = ChantSkillTree.getClientRank(node.id);
            specialization = (rank > 0 ? "Satisfied: " : "Missing: ") + node.name + " (rank "
                    + rank + "/1; " + ChantSkillTree.getClientCostPerRank(node) + " skill point(s)).";
            String[] prerequisites = ChantSkillTree.getClientPrerequisites(node);
            if (prerequisites.length > 0) specialization += " Prerequisite: " + formatPrerequisite(prerequisites[0]) + ".";
        }
        textY = drawLabeledText(x, textY, w, "Specialization", specialization, 0xFF78D191);
        textY = drawLabeledText(x, textY, w, "Magical strain", MagicalLoad.getCodexStrainInfo(feature), 0xFFFFA24A);
        textY = drawLabeledText(x, textY, w, "Control type", MagicalLoad.getCodexControlInfo(feature), 0xFFE6E6E6);
        drawRect(x + 12, textY, x + w - 12, textY + 1, DIVIDER);
        textY += 16;

        SmoothCodexFont.drawString("SUPPORTED SHAPES & PARAMETERS", x + 12, textY, AMBER);
        textY = drawWrappedText(MagicalLoad.getCodexSupportedShapes(feature), x + 12, textY + 17,
                w - 28, 0xFFF0F0F0) + 5;
        textY = drawLabeledText(x, textY, w, "Example arguments", getExampleParameters(feature), 0xFFE3E3E3) + 5;

        SmoothCodexFont.drawString("EXAMPLE CHANT", x + 12, textY, AMBER);
        textY += 15;
        int exampleLines = Math.max(1, SmoothCodexFont.listFormattedStringToWidth(feature.example, Math.max(20, w - 40)).size());
        int exampleHeight = Math.max(28, exampleLines * SmoothCodexFont.FONT_HEIGHT + 12);
        drawRect(x + 12, textY, x + w - 12, textY + exampleHeight, FIELD);
        SmoothCodexFont.drawSplitString(feature.example, x + 20, textY + 7, Math.max(20, w - 40), AMBER);
        textY += exampleHeight + 16;

        if (disabled) {
            textY = drawWrappedText(feature.category == ChantingCodex.Category.POWERS
                            ? "This power has been disabled by server configuration."
                            : "This feature has been disabled by server configuration.",
                    x + 12, textY, w - 28, 0xFFFF8D7A) + 8;
        }

        GlStateManager.popMatrix();
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        detailMaxScroll = Math.max(0, textY + 10 - viewportBottom);
        detailScroll = Math.min(detailScroll, detailMaxScroll);
        drawDetailScrollbar(x + w - 8, viewportTop, viewportHeight);
    }

    private int drawLabeledText(int x, int y, int w, String label, String value, int color) {
        SmoothCodexFont.drawString(label.toUpperCase(), x + 12, y, 0xFFE3E3E3);
        return drawWrappedText(value, x + 12, y + 13, w - 28, color) + 8;
    }

    private int drawWrappedText(String value, int x, int y, int maxWidth, int color) {
        int widthLimit = Math.max(20, maxWidth);
        List<String> lines = SmoothCodexFont.listFormattedStringToWidth(value, widthLimit);
        SmoothCodexFont.drawSplitString(value, x, y, widthLimit, color);
        return y + Math.max(1, lines.size()) * SmoothCodexFont.FONT_HEIGHT;
    }

    private String formatPrerequisite(String value) {
        String[] parts = value.split(":", 2);
        ChantSkillTree.Node required = ChantSkillTree.getNode(parts[0]);
        String name = required == null ? parts[0].replace('_', ' ') : required.name;
        return name + " rank " + (parts.length == 2 ? parts[1] : "1");
    }

    private String getExampleParameters(ChantingCodex.Feature feature) {
        String[] pieces = feature.example.split(",\\s*");
        List<String> parameters = new java.util.ArrayList<>();
        for (String piece : pieces) {
            String token = piece.trim();
            if (token.equalsIgnoreCase("mana") || token.startsWith("shape ")
                    || token.startsWith("element ") || token.startsWith("filter ")) continue;
            token = stripPowerPrefix(token);
            if (token.isEmpty()) continue;
            parameters.add(token);
        }
        return parameters.isEmpty() ? "No extra parameters are shown in this example." : String.join(", ", parameters);
    }

    private String stripPowerPrefix(String token) {
        String normalized = token.toLowerCase(java.util.Locale.ROOT);
        List<ChantingCodex.Feature> powers = ChantingCodex.getFeatures(ChantingCodex.Category.POWERS);
        for (ChantingCodex.Feature power : powers) {
            for (String alias : power.aliases) {
                String normalizedAlias = alias.toLowerCase(java.util.Locale.ROOT);
                if (normalized.equals(normalizedAlias)) return "";
                if (normalized.startsWith(normalizedAlias + " ")) {
                    return token.substring(alias.length()).trim();
                }
            }
        }
        return token;
    }

    private void drawDetailScrollbar(int x, int y, int viewportHeight) {
        detailScrollbarX = x;
        detailScrollbarY = y;
        detailScrollbarHeight = Math.max(1, viewportHeight);
        int contentHeight = detailScrollbarHeight + detailMaxScroll;
        detailScrollbarThumbHeight = Math.max(18,
                detailScrollbarHeight * detailScrollbarHeight / Math.max(1, contentHeight));
        detailScrollbarThumbHeight = Math.min(detailScrollbarHeight, detailScrollbarThumbHeight);
        int travel = detailScrollbarHeight - detailScrollbarThumbHeight;
        detailScrollbarThumbY = y + (detailMaxScroll <= 0 ? 0 : travel * detailScroll / detailMaxScroll);
        if (detailMaxScroll <= 0) return;
        drawRect(x, y, x + 3, y + detailScrollbarHeight, FIELD);
        drawRect(x, detailScrollbarThumbY, x + 3, detailScrollbarThumbY + detailScrollbarThumbHeight,
                draggingDetailScrollbar ? AMBER : 0xFF967BAA);
    }

    private void setDetailScrollFromMouse(int mouseY) {
        int travel = Math.max(1, detailScrollbarHeight - detailScrollbarThumbHeight);
        int thumbTop = Math.max(detailScrollbarY, Math.min(detailScrollbarY + travel,
                mouseY - detailScrollbarDragOffset));
        detailScroll = Math.max(0, Math.min(detailMaxScroll,
                (thumbTop - detailScrollbarY) * detailMaxScroll / travel));
        detailScrollbarThumbY = thumbTop;
    }

    private void drawOverview(int x, int y, int w, int bottom) {
        int viewportTop = y + 2;
        int viewportBottom = bottom - 38;
        int viewportHeight = Math.max(1, viewportBottom - viewportTop);
        detailScroll = Math.min(detailScroll, detailMaxScroll);
        enableDetailsScissor(x + 4, viewportTop, w - 12, viewportHeight);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, -detailScroll, 0.0F);
        int textY = y + 7;
        SmoothCodexFont.drawString("MAGIC SYSTEMS", x + 12, textY, AMBER);
        textY = drawWrappedText("The Codex is an encyclopedia. All registered entries are readable; the skill tree controls casting capability.",
                x + 12, textY + 16, w - 28, 0xFFF0F0F0) + 16;
        SmoothCodexFont.drawString("SPECIALIZATION", x + 12, textY, AMBER);
        textY = drawWrappedText("Wand Casting and Chanting share Magical Experience and one Skill Point pool. Successful, paid magic advances permanent progression; vanilla experience remains free to spend. Higher Skill Point thresholds lead toward mastery.",
                x + 12, textY + 16, w - 28, 0xFFF0F0F0) + 16;
        SmoothCodexFont.drawString("MAGICAL STRAIN", x + 12, textY, AMBER);
        textY = drawWrappedText("Strain accumulates after successful Chants and recovers over time. Larger workloads and stronger parameters generate more strain. Wand casting does not generate strain.",
                x + 12, textY + 16, w - 28, 0xFFF0F0F0) + 16;
        GlStateManager.popMatrix();
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        detailMaxScroll = Math.max(0, textY + 10 - viewportBottom);
        detailScroll = Math.min(detailScroll, detailMaxScroll);
        drawDetailScrollbar(x + w - 8, viewportTop, viewportHeight);
    }
    private void enableDetailsScissor(int x, int y, int w, int h) {
        net.minecraft.client.gui.ScaledResolution resolution = new net.minecraft.client.gui.ScaledResolution(mc);
        int scale = resolution.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * scale, (height - y - h) * scale, Math.max(1, w * scale), Math.max(1, h * scale));
    }

    private String getDiscipline(ChantingCodex.Feature feature) {
        if (feature.category != ChantingCodex.Category.POWERS) return feature.category.title + " technique";
        String id = feature.id.substring(feature.id.indexOf('.') + 1);
        if (isOneOf(id, "ignite", "freeze", "thunder", "light", "illuminate", "spill", "vaporize", "extinguish", "color")) {
            return "Elemental manipulation";
        }
        if (isOneOf(id, "heal", "restore", "repair", "resurrect", "saturate")) return "Healing and restoration";
        if (isOneOf(id, "shield", "reflect", "fortify", "barricade")) return "Defensive magic";
        if (isOneOf(id, "teleport", "focus_tp", "change_dimension", "move", "pull", "undo_gravity")) {
            return "Spatial manipulation";
        }
        if (isOneOf(id, "attack", "explode", "disarm", "knockback", "rust")) return "Combat magic";
        return "Arcane manipulation";
    }

    private String getMasteryLabel(ChantingCodex.Feature feature) {
        return feature.difficulty.numeral + " - " + feature.difficulty.title;
    }

    private String compactTabLabel(ChantingCodex.Category category) {
        switch (category) {
            case OVERVIEW: return "Intro";
            case PARAMETERS: return "Params";
            case CONDITIONS: return "Conds";
            case COSMETICS: return "FX";
            default: return category.title;
        }
    }
    private void drawFeatureIcon(int centerX, int centerY, ChantingCodex.Feature feature) {
        if (feature.category == ChantingCodex.Category.POWERS) {
            drawAnimatedPower(centerX, centerY, feature);
        } else {
            drawRect(centerX - 9, centerY - 9, centerX + 10, centerY + 10, AMBER);
            drawRect(centerX - 5, centerY - 5, centerX + 6, centerY + 6, 0xFF382F1E);
            drawRect(centerX - 1, centerY - 1, centerX + 2, centerY + 2, AMBER);
        }
    }

    /** Animated, power-specific sigil preview shown for every Powers entry. */
    private void drawAnimatedPower(int centerX, int centerY, ChantingCodex.Feature feature) {
        String id = feature.id.substring(feature.id.indexOf('.') + 1);
        int color = powerColor(id);
        int accent = brighter(color);
        float time = (System.currentTimeMillis() % 6000L) / 6000.0F * (float) (Math.PI * 2.0D);
        float pulse = 1.0F + 0.08F * (float) Math.sin(time * 2.0F);

        drawRect(centerX - 24, centerY - 24, centerX + 24, centerY + 24, FIELD);
        drawRect(centerX - 24, centerY - 24, centerX + 24, centerY - 23, color);
        drawRect(centerX - 24, centerY + 23, centerX + 24, centerY + 24, color);
        drawRect(centerX - 24, centerY - 24, centerX - 23, centerY + 24, color);
        drawRect(centerX + 23, centerY - 24, centerX + 24, centerY + 24, color);

        GlStateManager.pushMatrix();
        GlStateManager.translate(centerX, centerY, 0.0F);
        GlStateManager.disableTexture2D();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        drawPowerRings(time, pulse, color, accent, id.hashCode());
        drawPowerGlyph(id, time, color, accent);
        drawPowerParticles(time, id.hashCode(), color, accent);

        GL11.glLineWidth(1.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableDepth();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private void drawPowerRings(float time, float pulse, int color, int accent, int seed) {
        float[] main = rgb(color);
        float[] bright = rgb(accent);
        GL11.glLineWidth(1.25F);
        for (int ring = 0; ring < 2; ring++) {
            float radius = (ring == 0 ? 17.0F : 12.0F) * pulse;
            float[] tint = ring == 0 ? main : bright;
            GL11.glColor4f(tint[0], tint[1], tint[2], ring == 0 ? 0.42F : 0.72F);
            for (int arc = 0; arc < 4; arc++) {
                double start = time * (ring == 0 ? -0.55D : 0.8D)
                        + arc * Math.PI / 2.0D + (seed & 7) * 0.04D;
                GL11.glBegin(GL11.GL_LINE_STRIP);
                for (int step = 0; step <= 7; step++) {
                    double angle = start + step * Math.PI / 28.0D;
                    GL11.glVertex2d(Math.cos(angle) * radius, Math.sin(angle) * radius);
                }
                GL11.glEnd();
            }
        }
    }

    private void drawPowerParticles(float time, int seed, int color, int accent) {
        for (int i = 0; i < 6; i++) {
            double angle = time * (i % 2 == 0 ? 0.8D : -0.65D)
                    + i * Math.PI / 3.0D + (seed & 15) * 0.13D;
            double radius = 17.0D + 1.8D * Math.sin(time * 2.0D + i);
            float size = i % 2 == 0 ? 1.7F : 1.1F;
            int particleColor = i % 2 == 0 ? accent : color;
            float[] rgb = rgb(particleColor);
            GL11.glColor4f(rgb[0], rgb[1], rgb[2], 0.9F);
            double x = Math.cos(angle) * radius;
            double y = Math.sin(angle) * radius;
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glVertex2d(x - size, y - size);
            GL11.glVertex2d(x + size, y - size);
            GL11.glVertex2d(x + size, y + size);
            GL11.glVertex2d(x - size, y + size);
            GL11.glEnd();
        }
    }

    private void drawPowerGlyph(String id, float time, int color, int accent) {
        float[] main = rgb(color);
        float[] bright = rgb(accent);
        GL11.glColor4f(main[0], main[1], main[2], 0.98F);

        if (isOneOf(id, "ignite", "extinguish", "vaporize", "spill")) {
            drawFlameGlyph(main, bright);
        } else if (isOneOf(id, "thunder", "make_weather", "accelerate")) {
            drawBoltGlyph(main, bright);
        } else if ("freeze".equals(id)) {
            drawSnowGlyph(time, bright);
        } else if (isOneOf(id, "explode", "attack", "knockback")) {
            drawBurstGlyph(time, main, bright);
        } else if (isOneOf(id, "repair", "heal", "restore", "fortify", "undo_magic")) {
            drawCrossGlyph(bright);
        } else if (isOneOf(id, "locate", "sense", "sleep")) {
            drawRadarGlyph(time, main, bright);
        } else if (isOneOf(id, "shield", "reflect", "barricade")) {
            drawShieldGlyph(time, main, bright);
        } else if (isOneOf(id, "move", "teleport", "change_dimension", "pull", "undo_gravity")) {
            drawArrowGlyph(time, bright);
        } else {
            drawRuneGlyph(id, time, main, bright);
        }
    }

    private void drawFlameGlyph(float[] main, float[] bright) {
        GL11.glColor4f(main[0], main[1], main[2], 1.0F);
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        GL11.glVertex2f(0.0F, -9.0F);
        GL11.glVertex2f(-3.0F, -3.0F); GL11.glVertex2f(-7.0F, 1.0F);
        GL11.glVertex2f(-6.0F, 7.0F); GL11.glVertex2f(0.0F, 10.0F);
        GL11.glVertex2f(6.0F, 7.0F); GL11.glVertex2f(7.0F, 1.0F);
        GL11.glVertex2f(3.0F, -3.0F); GL11.glVertex2f(0.0F, -9.0F);
        GL11.glEnd();
        GL11.glColor4f(bright[0], bright[1], bright[2], 1.0F);
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        GL11.glVertex2f(0.0F, 6.0F);
        GL11.glVertex2f(-3.0F, 2.0F); GL11.glVertex2f(-1.0F, -3.0F);
        GL11.glVertex2f(2.0F, 0.0F); GL11.glVertex2f(3.0F, 4.0F);
        GL11.glVertex2f(0.0F, 6.0F);
        GL11.glEnd();
    }

    private void drawBoltGlyph(float[] main, float[] bright) {
        GL11.glBegin(GL11.GL_POLYGON);
        GL11.glVertex2f(1.0F, -10.0F); GL11.glVertex2f(-7.0F, 1.0F);
        GL11.glVertex2f(-1.0F, 1.0F); GL11.glVertex2f(-3.0F, 10.0F);
        GL11.glVertex2f(7.0F, -2.0F); GL11.glVertex2f(1.0F, -2.0F);
        GL11.glEnd();
        GL11.glColor4f(bright[0], bright[1], bright[2], 0.9F);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2f(1.0F, -7.0F); GL11.glVertex2f(-4.0F, 0.0F);
        GL11.glVertex2f(-4.0F, 0.0F); GL11.glVertex2f(0.0F, 0.0F);
        GL11.glEnd();
    }

    private void drawSnowGlyph(float time, float[] color) {
        GL11.glColor4f(color[0], color[1], color[2], 1.0F);
        GL11.glLineWidth(2.0F);
        GL11.glPushMatrix();
        GL11.glRotatef((float) Math.sin(time) * 8.0F, 0.0F, 0.0F, 1.0F);
        GL11.glBegin(GL11.GL_LINES);
        for (int arm = 0; arm < 3; arm++) {
            double angle = arm * Math.PI / 3.0D;
            double dx = Math.cos(angle) * 9.0D;
            double dy = Math.sin(angle) * 9.0D;
            GL11.glVertex2d(-dx, -dy); GL11.glVertex2d(dx, dy);
            for (int side = -1; side <= 1; side += 2) {
                double bx = side * dx * 0.58D;
                double by = side * dy * 0.58D;
                GL11.glVertex2d(bx, by);
                GL11.glVertex2d(bx - Math.cos(angle + 0.7D) * 3.5D,
                        by - Math.sin(angle + 0.7D) * 3.5D);
                GL11.glVertex2d(bx, by);
                GL11.glVertex2d(bx - Math.cos(angle - 0.7D) * 3.5D,
                        by - Math.sin(angle - 0.7D) * 3.5D);
            }
        }
        GL11.glEnd();
        GL11.glPopMatrix();
    }

    private void drawBurstGlyph(float time, float[] main, float[] bright) {
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4.0D + time * 0.3D;
            float[] color = i % 2 == 0 ? bright : main;
            GL11.glColor4f(color[0], color[1], color[2], 1.0F);
            GL11.glBegin(GL11.GL_TRIANGLES);
            GL11.glVertex2d(Math.cos(angle) * 3.0D, Math.sin(angle) * 3.0D);
            GL11.glVertex2d(Math.cos(angle - 0.18D) * 10.0D, Math.sin(angle - 0.18D) * 10.0D);
            GL11.glVertex2d(Math.cos(angle + 0.18D) * 10.0D, Math.sin(angle + 0.18D) * 10.0D);
            GL11.glEnd();
        }
        GL11.glColor4f(bright[0], bright[1], bright[2], 1.0F);
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        GL11.glVertex2f(0.0F, 0.0F);
        for (int i = 0; i <= 16; i++) {
            double angle = i * Math.PI * 2.0D / 16.0D;
            GL11.glVertex2d(Math.cos(angle) * 3.5D, Math.sin(angle) * 3.5D);
        }
        GL11.glEnd();
    }

    private void drawCrossGlyph(float[] color) {
        GL11.glColor4f(color[0], color[1], color[2], 1.0F);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(-2.5F, -9.0F); GL11.glVertex2f(2.5F, -9.0F);
        GL11.glVertex2f(2.5F, 9.0F); GL11.glVertex2f(-2.5F, 9.0F);
        GL11.glVertex2f(-9.0F, -2.5F); GL11.glVertex2f(9.0F, -2.5F);
        GL11.glVertex2f(9.0F, 2.5F); GL11.glVertex2f(-9.0F, 2.5F);
        GL11.glEnd();
    }

    private void drawRadarGlyph(float time, float[] main, float[] bright) {
        GL11.glColor4f(main[0], main[1], main[2], 0.9F);
        for (int ring = 1; ring <= 2; ring++) {
            GL11.glBegin(GL11.GL_LINE_LOOP);
            for (int i = 0; i < 20; i++) {
                double angle = i * Math.PI * 2.0D / 20.0D;
                GL11.glVertex2d(Math.cos(angle) * ring * 4.0D, Math.sin(angle) * ring * 4.0D);
            }
            GL11.glEnd();
        }
        GL11.glColor4f(bright[0], bright[1], bright[2], 1.0F);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2f(0.0F, 0.0F);
        GL11.glVertex2d(Math.cos(time) * 9.0D, Math.sin(time) * 9.0D);
        GL11.glEnd();
    }

    private void drawShieldGlyph(float time, float[] main, float[] bright) {
        GL11.glColor4f(main[0], main[1], main[2], 0.85F);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        GL11.glVertex2f(-8.0F, -8.0F); GL11.glVertex2f(0.0F, -10.0F);
        GL11.glVertex2f(8.0F, -8.0F); GL11.glVertex2f(7.0F, 2.0F);
        GL11.glVertex2f(0.0F, 10.0F); GL11.glVertex2f(-7.0F, 2.0F);
        GL11.glEnd();
        GL11.glColor4f(bright[0], bright[1], bright[2], 1.0F);
        GL11.glBegin(GL11.GL_LINES);
        float offset = (float) Math.sin(time * 2.0F) * 2.0F;
        GL11.glVertex2f(-4.0F, offset); GL11.glVertex2f(4.0F, offset);
        GL11.glEnd();
    }

    private void drawArrowGlyph(float time, float[] color) {
        GL11.glColor4f(color[0], color[1], color[2], 1.0F);
        GL11.glLineWidth(2.0F);
        GL11.glBegin(GL11.GL_LINES);
        float shift = (float) Math.sin(time * 2.0F) * 2.0F;
        GL11.glVertex2f(-9.0F + shift, 0.0F); GL11.glVertex2f(8.0F, 0.0F);
        GL11.glVertex2f(8.0F, 0.0F); GL11.glVertex2f(2.0F, -6.0F);
        GL11.glVertex2f(8.0F, 0.0F); GL11.glVertex2f(2.0F, 6.0F);
        GL11.glEnd();
    }

    private void drawRuneGlyph(String id, float time, float[] main, float[] bright) {
        int seed = id.hashCode();
        GL11.glPushMatrix();
        GL11.glRotatef((time * (seed % 2 == 0 ? 24.0F : -31.0F)) % 360.0F, 0.0F, 0.0F, 1.0F);
        GL11.glColor4f(main[0], main[1], main[2], 0.9F);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 4; i++) {
            double angle = Math.PI / 4.0D + i * Math.PI / 2.0D;
            GL11.glVertex2d(Math.cos(angle) * 10.0D, Math.sin(angle) * 10.0D);
        }
        GL11.glEnd();
        GL11.glColor4f(bright[0], bright[1], bright[2], 1.0F);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 4; i++) {
            double angle = Math.PI / 4.0D + i * Math.PI / 2.0D;
            GL11.glVertex2d(Math.cos(angle) * 5.0D, Math.sin(angle) * 5.0D);
        }
        GL11.glEnd();
        GL11.glPopMatrix();
    }

    private int powerColor(String id) {
        if (mc.player != null && ChantTheme.isClientSecondVoiceAvailable(mc.player)) return ChantTheme.GOLD;
        if (isOneOf(id, "ignite", "explode", "vaporize", "extinguish")) return 0xFFFF8B32;
        if (isOneOf(id, "thunder", "make_weather", "accelerate")) return 0xFF58C8FF;
        if ("freeze".equals(id)) return 0xFF8FE8FF;
        if (isOneOf(id, "break", "rust", "remove", "undo_gravity")) return 0xFFC69B67;
        if (isOneOf(id, "repair", "heal", "restore", "fortify", "growth", "grow", "harvest", "saturate")) return 0xFF75DD83;
        if (isOneOf(id, "reflect", "shield", "barricade", "disarm")) return 0xFFF1A400;
        if (isOneOf(id, "locate", "sense", "sleep", "light", "illuminate")) return 0xFFFFE46E;
        if (isOneOf(id, "spill", "pull", "teleport", "move", "change_dimension")) return 0xFF66D8E8;
        if (isOneOf(id, "color", "disguise", "enchant", "replica", "create", "transform", "summon")) return 0xFFBE8BFF;
        if (isOneOf(id, "mute", "undo_magic")) return 0xFFB7A4DC;
        if (isOneOf(id, "shrink", "knockback", "attack")) return 0xFFFF6978;
        int[] fallback = {0xFFFFA24A, 0xFF5BC9F5, 0xFF83D788, 0xFFC19BFF, 0xFFFFD76B};
        return fallback[Math.floorMod(id.hashCode(), fallback.length)];
    }

    private int brighter(int color) {
        int red = Math.min(255, ((color >> 16) & 255) + 55);
        int green = Math.min(255, ((color >> 8) & 255) + 55);
        int blue = Math.min(255, (color & 255) + 55);
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    private float[] rgb(int color) {
        return new float[]{((color >> 16) & 255) / 255.0F,
                ((color >> 8) & 255) / 255.0F, (color & 255) / 255.0F};
    }

    private static final class CodexButton extends net.minecraft.client.gui.GuiButton {
        private CodexButton(int buttonId, int x, int y, int width, int height, String label) {
            super(buttonId, x, y, width, height, label);
        }

        @Override
        public void drawButton(Minecraft minecraft, int mouseX, int mouseY, float partialTicks) {
            if (!visible) return;
            boolean hovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
            int top = enabled ? (hovered ? 0xFF382544 : 0xFF281A35) : 0xFF211B27;
            int bottom = enabled ? (hovered ? 0xFF25172F : 0xFF1E1428) : 0xFF19151D;
            Gui.drawRect(x, y, x + width, y + height, bottom);
            Gui.drawRect(x + 1, y + 1, x + width - 1,
                    y + Math.max(2, height / 2), top);
            int edge = !enabled ? 0xFF493F50 : hovered ? AMBER : 0xFF563968;
            Gui.drawRect(x, y, x + width, y + 1, edge);
            Gui.drawRect(x, y + height - 1, x + width, y + height, hovered ? AMBER : 0xFF382746);
            Gui.drawRect(x, y, x + 1, y + height, edge);
            Gui.drawRect(x + width - 1, y, x + width, y + height, edge);
            if (width >= 92) drawButtonIcon(id, x + 13, y + height / 2, enabled ? AMBER : MUTED);
            int textWidth = SmoothCodexFont.getStringWidth(displayString);
            int textLeft = width >= 92 ? x + 23 : x + 4;
            int available = Math.max(1, x + width - 5 - textLeft);
            int textX = textLeft + Math.max(0, (available - textWidth) / 2);
            if (textWidth > available) textX = x + Math.max(2, (width - textWidth) / 2);
            SmoothCodexFont.drawStringWithShadow(displayString, textX,
                    y + (height - SmoothCodexFont.FONT_HEIGHT) / 2, enabled ? 0xFFF0E8F4 : 0xFF9B929F);
        }

        private static void drawButtonIcon(int id, int cx, int cy, int color) {
            int icon = id == 505 ? ICON_PALETTE : id == 503 ? ICON_SKILL_TREE : id == 501
                    ? ICON_STAR : id == 502 ? ICON_MICROPHONE : ICON_LIST;
            drawCodexIcon(icon, cx, cy, 15.0F, color);
        }
    }

    private boolean isOneOf(String value, String... options) {
        for (String option : options) if (option.equals(value)) return true;
        return false;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0) {
            int tabY = getTabsY();
            int tabGap = 4;
            boolean compactTabs = panelWidth < 580;
            int columns = compactTabs ? 4 : ChantingCodex.Category.values().length;
            int tabHeight = compactTabs ? 22 : 28;
            int tabGapY = compactTabs ? 3 : 0;
            int tabWidth = (panelWidth - 28 - tabGap * (columns - 1)) / columns;
            int index = 0;
            for (ChantingCodex.Category tab : ChantingCodex.Category.values()) {
                int column = index % columns;
                int row = index / columns;
                int tabX = panelX + 14 + column * (tabWidth + tabGap);
                int currentTabY = tabY + row * (tabHeight + tabGapY);
                if (mouseX >= tabX && mouseX <= tabX + tabWidth
                        && mouseY >= currentTabY && mouseY <= currentTabY + tabHeight) {
                    category = tab;
                    scroll = 0;
                    detailScroll = 0;
                    selectFirstFeature();
                    return;
                }
                index++;
            }
            List<ChantingCodex.Feature> features = ChantingCodex.getFeatures(category);
            int rowY = listY;
            int visibleRows = Math.max(1, (listHeight - 8) / ROW_STEP);
            if (detailMaxScroll > 0 && mouseX >= detailScrollbarX - 3
                    && mouseX <= detailScrollbarX + 7 && mouseY >= detailScrollbarY
                    && mouseY <= detailScrollbarY + detailScrollbarHeight) {
                draggingDetailScrollbar = true;
                detailScrollbarDragOffset = mouseY >= detailScrollbarThumbY
                        && mouseY <= detailScrollbarThumbY + detailScrollbarThumbHeight
                        ? mouseY - detailScrollbarThumbY : detailScrollbarThumbHeight / 2;
                setDetailScrollFromMouse(mouseY);
                return;
            }
            if (features.size() > visibleRows && mouseX >= scrollbarX - 2
                    && mouseX <= scrollbarX + 6 && mouseY >= scrollbarY
                    && mouseY <= scrollbarY + scrollbarHeight) {
                draggingScrollbar = true;
                if (mouseY >= scrollbarThumbY && mouseY <= scrollbarThumbY + scrollbarThumbHeight) {
                    scrollbarDragOffset = mouseY - scrollbarThumbY;
                } else {
                    scrollbarDragOffset = scrollbarThumbHeight / 2;
                    setScrollFromMouse(mouseY);
                }
                return;
            }
            for (int i = scroll; i < features.size() && i < scroll + visibleRows; i++) {
                if (mouseX >= listX + 8 && mouseX <= listX + listWidth - 8
                        && mouseY >= rowY && mouseY <= rowY + ROW_HEIGHT) {
                    selected = features.get(i);
                    detailScroll = 0;
                    return;
                }
                rowY += ROW_STEP;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceMouseClick) {
        if (draggingDetailScrollbar && clickedMouseButton == 0) {
            setDetailScrollFromMouse(mouseY);
            return;
        }
        if (draggingScrollbar && clickedMouseButton == 0) {
            setScrollFromMouse(mouseY);
            return;
        }
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceMouseClick);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        draggingScrollbar = false;
        draggingDetailScrollbar = false;
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            int mouseX = Mouse.getX() * width / mc.displayWidth;
            int mouseY = height - Mouse.getY() * height / mc.displayHeight - 1;
            if (mouseX >= detailPanelX && mouseX <= detailPanelX + detailPanelWidth
                    && mouseY >= detailPanelY && mouseY <= detailPanelBottom - 38) {
                detailScroll = Math.max(0, Math.min(detailMaxScroll, detailScroll + (wheel < 0 ? 16 : -16)));
            } else {
                int visibleRows = Math.max(1, (listHeight - 8) / ROW_STEP);
                int max = Math.max(0, ChantingCodex.getFeatures(category).size() - visibleRows);
                scroll = Math.max(0, Math.min(max, scroll + (wheel < 0 ? 1 : -1)));
            }
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
