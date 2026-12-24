package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.api.wizardry.RacialData;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.gui.SmoothCodexFont;
import astramusfate.wizardry_tales.proxy.ClientProxy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Scrollable, read-only guide to race abilities and their magic-system interaction. */
public final class GuiRacialGuide extends GuiScreen {
    private String selectedRace = Race.human;
    private int raceScroll;
    private int detailsScroll;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int listWidth;
    private int contentTop;
    private int contentBottom;
    private int listTop;
    private int listBottom;
    private int raceRowTop;
    private int visibleRaceRows;
    private int detailLeft;
    private int detailRight;
    private int detailTop;
    private int detailBottom;
    private int detailViewportTop;
    private int detailViewportBottom;
    private int detailMaxScroll;
    private static final int RACE_ROW_HEIGHT = 26;
    private static final int GOLD = 0xFFFFC45B;
    private static final int PAPER_TOP = 0xFFE9D09D;
    private static final int PAPER_BOTTOM = 0xFFC7A56A;
    private static final int PANEL_DARK = 0xFF191B20;

    public GuiRacialGuide() {
        if (net.minecraft.client.Minecraft.getMinecraft().player != null) {
            selectedRace = Race.get(net.minecraft.client.Minecraft.getMinecraft().player);
        }
    }

    @Override
    public void initGui() {
        super.initGui();
        left = 5;
        top = 4;
        panelWidth = Math.max(260, width - 10);
        panelHeight = Math.max(120, height - 43);
        contentTop = top + 49;
        contentBottom = top + panelHeight - 4;
        listWidth = Math.max(150, Math.min(205, panelWidth / 4));
        listTop = contentTop;
        listBottom = contentBottom;
        raceRowTop = listTop + 35;
        visibleRaceRows = Math.max(1, (listBottom - raceRowTop - 6) / RACE_ROW_HEIGHT);
        detailLeft = left + listWidth + 12;
        detailRight = left + panelWidth - 4;
        detailTop = contentTop;
        detailBottom = contentBottom;
        detailViewportTop = detailTop + 132;
        detailViewportBottom = detailBottom - 8;
        buttonList.clear();
        buttonList.add(new RacialButton(0, width - 112, height - 33, 100, 25, I18n.format("gui.done")));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawGradientRect(0, 0, width, height, 0xFF101216, 0xFF1D2028);
        drawFrame(left, top, panelWidth, panelHeight, 0xFF181A1F, 0xFF363A42, GOLD);
        drawHeaderBanner(mouseX, mouseY);
        drawRaceList(mouseX, mouseY);
        drawRaceDetails();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawHeaderBanner(int mouseX, int mouseY) {
        int right = left + panelWidth;
        drawGradientRect(left + 2, top + 2, right - 2, top + 45, 0xFF181B22, 0xFF283247);
        drawCastle(right - 248, top + 4, 240, 40, 0xFF273248);
        drawRect(left + 2, top + 44, right - 2, top + 45, GOLD);
        drawRaceIcon(Race.human, left + 32, top + 23, 30.0F, GOLD);
        SmoothCodexFont.drawStringWithShadow("RACIAL GUIDE", left + 58, top + 8, GOLD);
        String currentId = mc.player == null ? Race.human : Race.get(mc.player);
        String current = Race.info(currentId) == null ? "Human" : Race.info(currentId).displayName;
        SmoothCodexFont.drawString("Current race: " + current, left + 58, top + 26, 0xFFE1E3E8);
        int moonX = right - 30;
        int moonY = top + 14;
        drawDisc(moonX, moonY, 8.0F, 0xFFBAC6DF);
        drawDisc(moonX + 4, moonY - 2, 8.0F, 0xFF202A3A);
        for (int i = 0; i < 4; i++) drawRect(right - 196 + i * 31, top + 8 + (i % 2) * 5,
                right - 194 + i * 31, top + 10 + (i % 2) * 5, 0xFFA8B2C7);
    }

    private void drawRaceList(int mouseX, int mouseY) {
        int panelX = left + 3;
        int panelRight = left + listWidth + 4;
        drawFrame(panelX, listTop, panelRight - panelX, listBottom - listTop,
                0xFF181A1F, 0xFF3A3D44, 0xFF8A7652);
        String heading = "RACES";
        int headingX = panelX + ((panelRight - panelX) - SmoothCodexFont.getStringWidth(heading)) / 2;
        SmoothCodexFont.drawString(heading, headingX, listTop + 9, 0xFFE2E3E5);
        drawDivider(panelX + 14, listTop + 26, panelRight - panelX - 28, 0xFF62666D);

        List<String> ids = Race.ids();
        visibleRaceRows = Math.max(1, (listBottom - raceRowTop - 8) / RACE_ROW_HEIGHT);
        raceScroll = clamp(raceScroll, 0, Math.max(0, ids.size() - visibleRaceRows));
        String currentRace = mc.player == null ? Race.human : Race.get(mc.player);
        for (int i = 0; i < visibleRaceRows && i + raceScroll < ids.size(); i++) {
            String id = ids.get(i + raceScroll);
            int y = raceRowTop + i * RACE_ROW_HEIGHT;
            int rowX = panelX + 9;
            int rowRight = panelRight - 9;
            boolean selected = id.equals(selectedRace);
            boolean hovered = mouseX >= rowX && mouseX <= rowRight && mouseY >= y && mouseY < y + RACE_ROW_HEIGHT;
            if (selected) {
                drawRect(rowX, y + 1, rowRight, y + RACE_ROW_HEIGHT - 2, 0xFF49391F);
                drawRect(rowX, y + 1, rowRight, y + 2, GOLD);
                drawRect(rowX, y + RACE_ROW_HEIGHT - 3, rowRight, y + RACE_ROW_HEIGHT - 2, GOLD);
            } else if (hovered) {
                drawRect(rowX, y + 1, rowRight, y + RACE_ROW_HEIGHT - 2, 0xFF282A30);
            }
            if (!selected && i + raceScroll + 1 < ids.size()) {
                drawRect(rowX + 8, y + RACE_ROW_HEIGHT - 1, rowRight - 2, y + RACE_ROW_HEIGHT, 0xFF33363D);
            }
            drawRaceIcon(id, panelX + 23, y + RACE_ROW_HEIGHT / 2, 16.0F,
                    selected ? 0xFFFFD889 : 0xFFC9B891);
            if (id.equals(currentRace)) drawRect(panelX + 37, y + 8, panelX + 40, y + 11, GOLD);
            Race.RaceInfo info = Race.info(id);
            String name = info == null ? id : info.displayName;
            SmoothCodexFont.drawString(name, panelX + 42,
                    y + (RACE_ROW_HEIGHT - SmoothCodexFont.FONT_HEIGHT) / 2,
                    selected ? 0xFFFFE7B5 : 0xFFE1E1E3);
        }

        if (ids.size() > visibleRaceRows) {
            int trackX = panelRight - 8;
            int trackTop = raceRowTop;
            int trackHeight = listBottom - trackTop - 6;
            int thumbHeight = Math.max(20, trackHeight * visibleRaceRows / ids.size());
            int maxScroll = Math.max(1, ids.size() - visibleRaceRows);
            int thumbY = trackTop + (trackHeight - thumbHeight) * raceScroll / maxScroll;
            drawRect(trackX, trackTop, trackX + 3, trackTop + trackHeight, 0xFF101216);
            drawRect(trackX, thumbY, trackX + 3, thumbY + thumbHeight, 0xFF9D8B68);
        }
    }

    private void drawRaceDetails() {
        drawFrame(detailLeft, detailTop, detailRight - detailLeft, detailBottom - detailTop,
                PANEL_DARK, 0xFF9B783D, GOLD);
        drawGradientRect(detailLeft + 2, detailTop + 2, detailRight - 2, detailTop + 75,
                PAPER_TOP, PAPER_BOTTOM);
        drawCastle(detailRight - 260, detailTop + 4, 250, 69, 0xFFB99861);
        drawRect(detailLeft + 2, detailTop + 73, detailRight - 2, detailTop + 76, 0xFF8E6936);

        int iconX = detailLeft + 18;
        int iconY = detailTop + 10;
        drawFrame(iconX, iconY, 56, 55, 0xFF202229, 0xFF382C1F, GOLD);
        drawRaceIcon(selectedRace, iconX + 28, iconY + 27, 39.0F, 0xFFFFD071);
        List<String> allDetails = details(selectedRace);
        String title = allDetails.isEmpty() ? selectedRace : allDetails.get(0).replace("#", "");
        int titleX = detailLeft + 91;
        int availableTitleWidth = detailRight - titleX - 22;
        float titleScale = Math.min(1.75F, Math.max(1.0F,
                availableTitleWidth / (float) Math.max(1, SmoothCodexFont.getStringWidth(title))));
        GlStateManager.pushMatrix();
        GlStateManager.translate(titleX, detailTop + 23, 0.0F);
        GlStateManager.scale(titleScale, titleScale, 1.0F);
        SmoothCodexFont.drawString(title, 0, 0, 0xFF20170E);
        GlStateManager.popMatrix();

        String description = allDetails.size() > 2 ? allDetails.get(2) : "A legacy race retained for existing worlds.";
        List<String> descriptionLines = SmoothCodexFont.listFormattedStringToWidth(description,
                detailRight - detailLeft - 52);
        int descriptionY = detailTop + 87;
        for (String line : descriptionLines) {
            int lineX = detailLeft + ((detailRight - detailLeft) - SmoothCodexFont.getStringWidth(line)) / 2;
            SmoothCodexFont.drawString(line, lineX, descriptionY, 0xFFF1EEE8);
            descriptionY += SmoothCodexFont.FONT_HEIGHT + 2;
        }
        int dividerY = Math.max(detailTop + 122, descriptionY + 5);
        drawDivider(detailLeft + 18, dividerY, detailRight - detailLeft - 36, GOLD);
        detailViewportTop = dividerY + 10;

        List<GuideSection> sections = parseSections(allDetails);
        int iconCenterX = detailLeft + 30;
        int separatorX = detailLeft + 60;
        int labelX = detailLeft + 74;
        int bodyX = detailLeft + Math.min(205, Math.max(145, (detailRight - detailLeft) / 3));
        int bodyWidth = Math.max(50, detailRight - bodyX - 18);
        int contentHeight = 0;
        for (GuideSection section : sections) {
            section.wrapped.clear();
            for (String value : section.values) {
                section.wrapped.addAll(SmoothCodexFont.listFormattedStringToWidth(value, bodyWidth));
            }
            section.height = Math.max(34, section.wrapped.size() * (SmoothCodexFont.FONT_HEIGHT + 2) + 10);
            contentHeight += section.height;
        }
        detailMaxScroll = Math.max(0, contentHeight - Math.max(1, detailViewportBottom - detailViewportTop));
        detailsScroll = clamp(detailsScroll, 0, detailMaxScroll);

        enableDetailsScissor(detailLeft + 4, detailViewportTop,
                detailRight - detailLeft - 14, detailViewportBottom - detailViewportTop);
        int y = detailViewportTop - detailsScroll;
        for (int index = 0; index < sections.size(); index++) {
            GuideSection section = sections.get(index);
            int rowBottom = y + section.height;
            if (rowBottom >= detailViewportTop && y <= detailViewportBottom) {
                drawSectionIcon(index, iconCenterX, y + section.height / 2);
                drawRect(separatorX, y + 6, separatorX + 1, rowBottom - 6, 0xFF51483A);
                int labelY = y + Math.max(3, (section.height - SmoothCodexFont.FONT_HEIGHT) / 2);
                SmoothCodexFont.drawString(section.label, labelX, labelY, GOLD);
                int lineY = y + Math.max(4, (section.height - section.wrapped.size()
                        * (SmoothCodexFont.FONT_HEIGHT + 2)) / 2);
                for (String line : section.wrapped) {
                    SmoothCodexFont.drawString(line, bodyX, lineY, 0xFFE5E5E7);
                    lineY += SmoothCodexFont.FONT_HEIGHT + 2;
                }
                if (index + 1 < sections.size()) drawRect(detailLeft + 18, rowBottom,
                        detailRight - 18, rowBottom + 1, 0xFF45464B);
            }
            y = rowBottom;
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        drawDetailScrollbar(contentHeight);
    }

    private List<GuideSection> parseSections(List<String> lines) {
        List<GuideSection> result = new ArrayList<>();
        GuideSection current = null;
        for (int i = 3; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.startsWith("#")) {
                if (current != null) result.add(current);
                current = new GuideSection(line.substring(1));
            } else if (current != null) {
                current.values.add(line);
            }
        }
        if (current != null) result.add(current);
        return result;
    }

    private void drawDetailScrollbar(int contentHeight) {
        int viewportHeight = Math.max(1, detailViewportBottom - detailViewportTop);
        if (contentHeight <= viewportHeight) return;
        int trackX = detailRight - 8;
        int trackHeight = viewportHeight;
        int thumbHeight = Math.max(24, trackHeight * viewportHeight / contentHeight);
        int travel = trackHeight - thumbHeight;
        int thumbY = detailViewportTop + (detailMaxScroll <= 0 ? 0 : travel * detailsScroll / detailMaxScroll);
        drawRect(trackX, detailViewportTop, trackX + 3, detailViewportBottom, 0xFF101216);
        drawRect(trackX, thumbY, trackX + 3, thumbY + thumbHeight, 0xFF9D8B68);
    }

    private void enableDetailsScissor(int x, int y, int w, int h) {
        net.minecraft.client.gui.ScaledResolution resolution = new net.minecraft.client.gui.ScaledResolution(mc);
        int scale = resolution.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * scale, (height - y - h) * scale,
                Math.max(1, w * scale), Math.max(1, h * scale));
    }

    private void drawFrame(int x, int y, int w, int h, int fill, int edge, int accent) {
        drawRect(x, y, x + w, y + h, fill);
        drawRect(x, y, x + w, y + 1, edge);
        drawRect(x, y + h - 1, x + w, y + h, edge);
        drawRect(x, y, x + 1, y + h, edge);
        drawRect(x + w - 1, y, x + w, y + h, edge);
        int corner = Math.min(9, Math.min(w / 3, h / 3));
        drawRect(x + 1, y + 1, x + corner, y + 2, accent);
        drawRect(x + 1, y + 1, x + 2, y + corner, accent);
        drawRect(x + w - corner, y + 1, x + w - 1, y + 2, accent);
        drawRect(x + w - 2, y + 1, x + w - 1, y + corner, accent);
        drawRect(x + 1, y + h - 2, x + corner, y + h - 1, accent);
        drawRect(x + 1, y + h - corner, x + 2, y + h - 1, accent);
        drawRect(x + w - corner, y + h - 2, x + w - 1, y + h - 1, accent);
        drawRect(x + w - 2, y + h - corner, x + w - 1, y + h - 1, accent);
    }

    private void drawDivider(int x, int y, int w, int color) {
        int center = x + w / 2;
        drawRect(x, y, center - 5, y + 1, color);
        drawRect(center + 5, y, x + w, y + 1, color);
        drawRect(center - 2, y - 2, center + 2, y + 2, GOLD);
    }

    private void drawCastle(int x, int y, int w, int h, int color) {
        drawRect(x, y + h - 7, x + w, y + h, color);
        int[] heights = {14, 25, 18, 33, 22, 28, 15, 24};
        int towerW = Math.max(8, w / 17);
        for (int i = 0; i < heights.length; i++) {
            int towerX = x + i * (w - towerW) / (heights.length - 1);
            int towerH = Math.min(h - 5, heights[i]);
            drawRect(towerX, y + h - 7 - towerH, towerX + towerW, y + h - 7, color);
            drawRect(towerX - 2, y + h - 9 - towerH, towerX + towerW + 2, y + h - 7 - towerH, color);
        }
        drawRect(x + w / 2, y + h - 22, x + w / 2 + 5, y + h - 7, 0xFF292A2E);
    }

    private void drawRaceIcon(String race, int centerX, int centerY, float size, int color) {
        float scale = size / 20.0F;
        GlStateManager.pushMatrix();
        GlStateManager.translate(centerX, centerY, 0.0F);
        GlStateManager.scale(scale, scale, 1.0F);
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glLineWidth(1.35F);
        GlStateManager.color(((color >> 16) & 255) / 255.0F,
                ((color >> 8) & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);
        if (Race.succubus.equals(race)) {
            iconPath(new float[]{0, 6, -7, 0, -6, -4, -3, -5, 0, -2, 3, -5, 6, -4, 7, 0, 0, 6}, false);
        } else if (Race.angel.equals(race) || Race.forest_fairy.equals(race) || Race.sylvan.equals(race)) {
            iconPath(new float[]{0, 0, -8, -6, -6, 1, 0, 5, 6, 1, 8, -6, 0, 0}, false);
        } else if (Race.vampire.equals(race)) {
            iconPath(new float[]{-8, -2, -5, -6, -1, -3, 0, -1, 1, -3, 5, -6, 8, -2, 5, 3, 0, 6, -5, 3, -8, -2}, false);
            iconCircle(0, -1, 2.2F);
        } else if (Race.werewolf.equals(race) || Race.dragonborn.equals(race)) {
            iconPath(new float[]{-7, 5, -7, -2, -4, -1, -6, -8, 0, -4, 6, -8, 4, -1, 7, -2, 7, 5, 3, 8, -3, 8, -7, 5}, false);
            iconCircle(0, 1, 2.0F);
        } else if (Race.lich.equals(race)) {
            iconCircle(0, -1, 5.5F);
            iconPath(new float[]{-4, 2, -3, 7, 3, 7, 4, 2}, false);
            iconLine(-2, 0, -1, 0); iconLine(1, 0, 2, 0);
        } else if (Race.shadow.equals(race)) {
            iconCircle(-1, 0, 6.0F);
            iconCircle(2, -2, 5.5F);
        } else if (Race.slime.equals(race)) {
            iconPath(new float[]{-7, 5, -6, -1, -3, -4, 2, -4, 6, -1, 7, 5, 5, 7, -5, 7, -7, 5}, false);
            iconCircle(-2, 0, 0.7F); iconCircle(2, 0, 0.7F);
        } else if (Race.infernal.equals(race)) {
            iconLine(0, 7, 0, -5); iconLine(-6, -2, -6, -6); iconLine(6, -2, 6, -6);
            iconLine(-6, -3, 0, 0); iconLine(6, -3, 0, 0); iconLine(-6, -6, -6, -3); iconLine(6, -6, 6, -3);
        } else if (Race.tideborn.equals(race) || Race.zephyr.equals(race)) {
            iconPath(new float[]{-8, -3, -4, -5, 0, -3, 4, -5, 8, -3}, false);
            iconPath(new float[]{-8, 1, -4, -1, 0, 1, 4, -1, 8, 1}, false);
            iconPath(new float[]{-8, 5, -4, 3, 0, 5, 4, 3, 8, 5}, false);
        } else if (Race.stoneborn.equals(race)) {
            iconPath(new float[]{-8, 6, -3, -4, 0, 1, 3, -7, 8, 6, -8, 6}, false);
        } else if (Race.aetherborn.equals(race) || Race.voidborn.equals(race)) {
            iconPath(new float[]{0, -8, 2, -2, 8, 0, 2, 2, 0, 8, -2, 2, -8, 0, -2, -2, 0, -8}, false);
            iconCircle(0, 0, 2.0F);
        } else if (Race.crystallian.equals(race) || Race.frostborn.equals(race)) {
            iconPath(new float[]{0, -8, 6, -3, 5, 4, 0, 8, -5, 4, -6, -3, 0, -8}, false);
            iconLine(-5, -3, 5, 4); iconLine(5, -3, -5, 4);
        } else if (Race.changeling.equals(race)) {
            iconPath(new float[]{-7, -5, 0, -7, 7, -5, 6, 4, 0, 7, -6, 4, -7, -5}, false);
            iconLine(-4, -1, -1, -1); iconLine(1, -1, 4, -1);
        } else {
            iconCircle(0, -3, 3.2F);
            iconPath(new float[]{-6, 7, -5, 3, -2, 1, 2, 1, 5, 3, 6, 7, -6, 7}, false);
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture2D();
        GL11.glLineWidth(1.0F);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GlStateManager.popMatrix();
    }

    private void drawSectionIcon(int index, int centerX, int centerY) {
        if (index == 0) { // status crown
            drawRect(centerX - 7, centerY + 2, centerX + 7, centerY + 6, GOLD);
            drawRect(centerX - 7, centerY - 4, centerX - 5, centerY + 2, GOLD);
            drawRect(centerX - 1, centerY - 6, centerX + 1, centerY + 2, GOLD);
            drawRect(centerX + 5, centerY - 4, centerX + 7, centerY + 2, GOLD);
        } else if (index == 1) { // abilities spark
            drawRect(centerX - 1, centerY - 8, centerX + 1, centerY + 8, GOLD);
            drawRect(centerX - 8, centerY - 1, centerX + 8, centerY + 1, GOLD);
            drawRect(centerX - 5, centerY - 5, centerX - 3, centerY - 3, GOLD);
            drawRect(centerX + 3, centerY + 3, centerX + 5, centerY + 5, GOLD);
        } else if (index == 2) { // open book
            drawRect(centerX - 8, centerY - 6, centerX - 1, centerY + 6, GOLD);
            drawRect(centerX + 1, centerY - 6, centerX + 8, centerY + 6, GOLD);
            drawRect(centerX, centerY - 6, centerX + 1, centerY + 7, 0xFF271F16);
        } else if (index == 3) { // circular acquisition arrow
            drawGoldCircle(centerX, centerY, 7.0F);
            drawRect(centerX + 3, centerY - 8, centerX + 8, centerY - 6, GOLD);
            drawRect(centerX + 6, centerY - 8, centerX + 8, centerY - 2, GOLD);
        } else if (index == 4) { // ability key
            drawRect(centerX - 7, centerY - 7, centerX + 7, centerY + 7, GOLD);
            SmoothCodexFont.drawString("P", centerX - 3, centerY - SmoothCodexFont.FONT_HEIGHT / 2, 0xFF24211B);
        } else { // progression bars
            drawRect(centerX - 8, centerY + 4, centerX - 4, centerY + 8, GOLD);
            drawRect(centerX - 2, centerY, centerX + 2, centerY + 8, GOLD);
            drawRect(centerX + 4, centerY - 6, centerX + 8, centerY + 8, GOLD);
        }
    }

    private void drawDisc(float centerX, float centerY, float radius, int color) {
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.color(((color >> 16) & 255) / 255.0F,
                ((color >> 8) & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        GL11.glVertex2f(centerX, centerY);
        for (int i = 0; i <= 24; i++) {
            double angle = i * Math.PI * 2.0D / 24.0D;
            GL11.glVertex2d(centerX + Math.cos(angle) * radius, centerY + Math.sin(angle) * radius);
        }
        GL11.glEnd();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private void iconCircle(float x, float y, float radius) {
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI * 2.0D / 16.0D;
            GL11.glVertex2d(x + Math.cos(angle) * radius, y + Math.sin(angle) * radius);
        }
        GL11.glEnd();
    }

    private void iconLine(float x1, float y1, float x2, float y2) {
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2f(x1, y1);
        GL11.glVertex2f(x2, y2);
        GL11.glEnd();
    }

    private void iconPath(float[] points, boolean closed) {
        GL11.glBegin(closed ? GL11.GL_LINE_LOOP : GL11.GL_LINE_STRIP);
        for (int i = 0; i + 1 < points.length; i += 2) GL11.glVertex2f(points[i], points[i + 1]);
        GL11.glEnd();
    }

    private void drawTriangle(float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        GlStateManager.disableTexture2D();
        GlStateManager.color(((color >> 16) & 255) / 255.0F,
                ((color >> 8) & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);
        GL11.glBegin(GL11.GL_TRIANGLES);
        GL11.glVertex2f(x1, y1); GL11.glVertex2f(x2, y2); GL11.glVertex2f(x3, y3);
        GL11.glEnd();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture2D();
    }

    private void enableScissor(int x, int y, int w, int h) {
        net.minecraft.client.gui.ScaledResolution resolution = new net.minecraft.client.gui.ScaledResolution(mc);
        int scale = resolution.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * scale, (height - y - h) * scale,
                Math.max(1, w * scale), Math.max(1, h * scale));
    }

    private void drawGoldCircle(int centerX, int centerY, float radius) {
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.color(((GOLD >> 16) & 255) / 255.0F,
                ((GOLD >> 8) & 255) / 255.0F, (GOLD & 255) / 255.0F, 1.0F);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 20; i++) {
            double angle = i * Math.PI * 2.0D / 20.0D;
            GL11.glVertex2d(centerX + Math.cos(angle) * radius,
                    centerY + Math.sin(angle) * radius);
        }
        GL11.glEnd();
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private static final class GuideSection {
        private final String label;
        private final List<String> values = new ArrayList<>();
        private final List<String> wrapped = new ArrayList<>();
        private int height;

        private GuideSection(String label) { this.label = label; }
    }

    private List<String> details(String race) {
        Race.RaceInfo info = Race.info(race);
        List<String> out = new ArrayList<>();
        out.add("#" + (info == null ? race : info.displayName));
        out.add("#IDENTITY");
        out.add(info == null ? "A legacy race retained for existing worlds." : info.description);
        out.add("#STATUS");
        if (!Tales.races.isRaceEnabled(race)) out.add("Disabled by server configuration. Existing players are returned to Human form.");
        else out.add(race.equals(Race.get(mc.player)) ? "This is your current race." : "Browse this entry without changing your race.");
        out.add("#ABILITIES AND TRAITS");
        addRaceDetails(out, race);
        out.add("#MAGIC INTERACTION");
        addMagicDetails(out, race);
        out.add("#ACQUISITION");
        out.add(acquisition(race));
        out.add("#ABILITY KEY");
        if (Race.dragonborn.equals(race)) {
            out.add("P toggles breath; Sneak + P or Sneak + right-click extends/folds wings. Open wings enable flight. Jump to rise; Sneak to descend.");
        } else if (Race.elf.equals(race)) {
            out.add("No P ability. Sneak while jumping for an extra lift; fully draw a bow to use the stronger-shot bonus.");
        } else if (Race.dwarf.equals(race)) {
            out.add("No P ability. Right-click with a pickaxe to reveal nearby ores; this also grants Haste underground.");
        } else if (Race.dryad.equals(race)) {
            out.add("No P ability. Empty-hand right-click changes nearby surface biomes into Forest; 5-second cooldown.");
        } else if (Race.succubus.equals(race)) {
            out.add("Empty-hand right-click charms an eligible creature within 16 blocks. Eligible creatures may also be charmed passively within 8 blocks; player targets are disabled by default.");
        } else {
            out.add("P - shared racial ability key; the active race selects its action.");
        }
        out.add("#PROGRESSION");
        out.add("Race does not change your Wand Casting or Chanting skill points, Codex knowledge, saved chants, or voice shortcuts.");
        return out;
    }

    private void addRaceDetails(List<String> out, String race) {
        switch (race) {
            case Race.dragonborn: add(out, "Strong melee; powerful fire and elemental resistance; open bat-like wings for flight; mana-fed flame breath that burns and damages targets along your view direction.", "Cannot wear armor, wield swords, axes or shields; meat-only diet; sinks in water."); break;
            case Race.vampire: add(out, "A successful melee hit awakens Vampire state; use the racial ability key to toggle it. While active, spell potency doubles and night vision is granted. Each successful spell costs 1 health point (half a heart), once per cast. Melee attacks steal life; eligible summons or consenting players can become temporary familiars.", "Direct sunlight burns without head protection."); break;
            case Race.succubus: add(out, "Empty-hand right-click charms an eligible creature at range; eligible creatures can also be charmed passively. Melee hits seduce and weaken targets while healing and strengthening you. Succubi are immune to fire and lava.", "Lower maximum health, 20% less melee damage and 10% more damage from non-fire sources. Necromancy is amplified; other elements are less effective."); break;
            case Race.werewolf: add(out, "Toggle a fast, strong wolf form; night vision and short-range creature sensing; full-moon regeneration and bonuses.", "Wolf form cannot cast; only meat is digestible; human-form magic has reduced potency."); break;
            case Race.angel: add(out, "Artifact-linked flight; ordinary damage resistance; undead can be attacked.", "Ordinary living targets cannot be harmed; hostile mobs still target you; non-radiant magic remains dangerous."); break;
            case Race.lich: add(out, "Undead; poison and decay immunity; no food requirement; limited fatal-hit protection paid with experience.", "Cannot sleep; sun burns without head protection; physical damage hurts more; healing potions harm."); break;
            case Race.forest_fairy: add(out, "Small body, flight, wind gust, nature affinity, and partial Earth/Lightning magic resistance.", "Reduced maximum health."); break;
            case Race.shadow: add(out, "Use the racial ability key, or sneak and right-click with empty hands, to phase through blocks and creatures. No wand is needed. You become invisible automatically in low light.", "Phasing costs mana and has a cooldown; increased incoming damage; reduced physical damage; bows are disabled."); break;
            case Race.slime: add(out, "Elastic, reduced knockback, and a strong landing bounce.", "Small stature and reduced physical strength."); break;
            case Race.infernal: add(out, "Fire and lava cannot hurt you, and lava restores health over time. Press P to enter Living Flame: a visible fiery form whose aura ignites and damages nearby creatures. It drains mana while active and stops if toggled off, your mana runs out, or you get wet.", "Water and frost are dangerous; fire spells generate less strain."); break;
            case Race.tideborn: add(out, "Water breathing, underwater vision and speed; can shape currents.", "Hot, dry environments and the Nether weaken you."); break;
            case Race.stoneborn: add(out, "High health and armor, knockback resistance, no food need, and mineral-based healing.", "Slow and heavy; sinks in water; magic generates more strain."); break;
            case Race.aetherborn: add(out, "Expanded mana, strain recovery, and nearby magical-object awareness.", "Lower health and melee strength; suppression strongly disrupts racial magic."); break;
            case Race.sylvan: add(out, "Sunlight recovery, nearby crop growth, nature-magic efficiency, and a defensive root stance.", "Fire and the Nether hinder you; recovery is weaker without sun or water."); break;
            case Race.voidborn: add(out, "Void Step, fall immunity, and more efficient spatial magic; Endermen remain neutral.", "Lower natural recovery; spatial anchors can block Void Step."); break;
            case Race.crystallian: add(out, "Resists magical projectiles, reflects part of incoming magic, and stores/transfers mana. Sneak and use the ability key to store mana.", "Physical impacts are more dangerous; mana regenerates more slowly."); break;
            case Race.zephyr: add(out, "Fast movement, slow falling, and an air dash.", "Lower health; heavy armor disables the dash."); break;
            case Race.changeling: add(out, "Look at a supported creature and press the racial ability key to copy it; press the key again to return to normal.", "Player appearance copying is off by default. Servers can enable it; players opt in with /racialconsent disguise on. No copied abilities or permissions."); break;
            case Race.frostborn: add(out, "Ice immunity and amplification, snow-biome recovery, and a temporary slowing frost aura.", "Fire and hot environments are dangerous."); break;
            case Race.elf:
                add(out,
                        "Legacy race with pointed ears. +10 maximum health points, +10% movement speed, -30% attack damage, and +10% height.",
                        "In Forest biomes: Speed and rapid food restoration. In non-Forest biomes at temperature 2.0 or higher: Weakness.",
                        "Sneaking while jumping adds lift. Fully drawing a bow (at least 45 charge) upgrades the shot to full charge.",
                        "Deals 40% more magical damage. These legacy traits remain active for existing Elf characters.");
                break;
            case Race.dwarf:
                add(out,
                        "Legacy race with a beard. -2 maximum health points, -10% movement speed, +25% attack damage, and 20% shorter height.",
                        "Takes 20% less non-magical damage and breaks blocks 25% faster. Anvils never break while you use them.",
                        "In dim underground areas, gains Night Vision. Right-click with a pickaxe to highlight nearby ores and stone; underground use also grants brief Haste.",
                        "The ore-finding pickaxe ability has a 3-second cooldown and uses pickaxe durability when ores are found.");
                break;
            case Race.dryad:
                add(out,
                        "Legacy nature race with vine visuals. In Forest biomes: +20 maximum health points, +20% attack speed, and rapid food restoration.",
                        "Outside Forest biomes, loses its Forest bonuses and receives Blindness.",
                        "Empty-hand right-click changes nearby surface biomes into Forest, within about 10 blocks; 5-second cooldown. Requires permission to modify the area.");
                break;
            default: add(out, "No supernatural restrictions. Humans may fully master either magic discipline.");
        }
    }

    private void addMagicDetails(List<String> out, String race) {
        if (race.equals(Race.dragonborn)) add(out, "Strain x1.20; spell potency x2.");
        else if (race.equals(Race.vampire)) add(out, "Night strain x0.85; empowered magic potency x2.");
        else if (race.equals(Race.succubus)) add(out, "Necromancy potency x" + Tales.races.succubusNecromancyPotencyMultiplier
                + "; other element potency x" + Tales.races.succubusOtherElementPotencyMultiplier + ".");
        else if (race.equals(Race.werewolf)) add(out, "Human form: strain x1.50. Beast form blocks casting.");
        else if (race.equals(Race.angel)) add(out, "Strain x0.80.");
        else if (race.equals(Race.lich)) add(out, "Strain x0.65.");
        else if (race.equals(Race.forest_fairy)) add(out, "Nature-magic strain x0.70.");
        else if (race.equals(Race.shadow)) add(out, "Strain x0.90; potency x1.30.");
        else if (race.equals(Race.infernal)) add(out, "Fire-magic strain x0.60; fire spells are amplified.");
        else if (race.equals(Race.tideborn)) add(out, "Underwater strain x0.65.");
        else if (race.equals(Race.stoneborn)) add(out, "Strain x1.25.");
        else if (race.equals(Race.aetherborn)) add(out, "Strain x0.65.");
        else if (race.equals(Race.sylvan)) add(out, "Nature-magic strain x0.60.");
        else if (race.equals(Race.voidborn)) add(out, "Spatial-magic strain x0.70.");
        else if (race.equals(Race.crystallian)) add(out, "Strain x0.85.");
        else if (race.equals(Race.zephyr)) add(out, "Movement-magic strain x0.65.");
        else if (race.equals(Race.changeling)) add(out, "Transformation-magic strain x0.60.");
        else if (race.equals(Race.frostborn)) add(out, "Ice-magic strain x0.60; ice spells are amplified.");
        else if (race.equals(Race.elf)) add(out, "Chanting Lightning potency x1.40. Wand spells gain x1.25 blast/range; Lightning wand potency x1.54 and Earth x1.10. Lightning/Earth wand spells cost and cool down at x0.50; other wand elements cost x3. Strain is unchanged.");
        else if (race.equals(Race.dwarf)) add(out, "Wand Fire/Earth potency x2. Other wand elements cost x3 and have x1.50 cooldown. Strain is unchanged.");
        else if (race.equals(Race.dryad)) add(out, "Chanting Earth potency x1.50. Wand Earth potency x7.50; other wand elements cost x10 and have x1.50 cooldown. Strain is unchanged.");
        else add(out, "Ordinary Magical Strain values; skill-tree progression works normally.");
        add(out, "These modifiers never grant Codex knowledge, skill nodes, infinite mana, or strain immunity.");
    }

    private String acquisition(String race) {
        if (race.equals(Race.human)) return "Default race; use the Humanity ritual to return to Human.";
        if (race.equals(Race.succubus)) return "Craft the Ritual of Lust and activate it in the Nether while Human. The ritual's consumed offering is configurable in server settings.";
        if (race.equals(Race.angel)) return "Equip the Angel artifact; removing it restores the previous race.";
        if (race.equals(Race.elf) || race.equals(Race.dwarf) || race.equals(Race.dryad)) return "Legacy race data is preserved for existing worlds.";
        List<String> ingredients = new ArrayList<>();
        String[] ids = Tales.races.ritualIngredientsFor(race);
        if (ids != null) {
            for (String id : ids) {
                if (id == null || id.trim().isEmpty()) continue;
                try {
                    net.minecraft.item.Item item = net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS
                            .getValue(new net.minecraft.util.ResourceLocation(id.trim()));
                    if (item != null) ingredients.add(new net.minecraft.item.ItemStack(item).getDisplayName());
                } catch (RuntimeException ignored) { }
            }
        }
        String displayName = Race.info(race) == null ? race : Race.info(race).displayName;
        String base = "Use the " + displayName + " ritual.";
        return ingredients.isEmpty() ? base + " See the ritual item for its configured ingredient list."
                : base + " Required items: " + String.join(", ", ingredients) + ".";
    }

    private static void add(List<String> out, String... values) { for (String value : values) out.add(value); }
    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 0) mc.displayGuiScreen(null);
    }

    private static final class RacialButton extends GuiButton {
        private RacialButton(int buttonId, int x, int y, int width, int height, String text) {
            super(buttonId, x, y, width, height, text);
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
            if (!visible) return;
            hovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
            int fill = !enabled ? 0xFF27282C : hovered ? 0xFF524027 : 0xFF34363B;
            int border = !enabled ? 0xFF55565A : hovered ? GOLD : 0xFF8A7652;
            Gui.drawRect(x, y, x + width, y + height, fill);
            Gui.drawRect(x, y, x + width, y + 1, border);
            Gui.drawRect(x, y + height - 1, x + width, y + height, border);
            Gui.drawRect(x, y, x + 1, y + height, border);
            Gui.drawRect(x + width - 1, y, x + width, y + height, border);
            int textColor = enabled ? (hovered ? 0xFFFFE6B0 : 0xFFE0DFDC) : 0xFF929292;
            int textX = x + (width - SmoothCodexFont.getStringWidth(displayString)) / 2;
            int textY = y + (height - SmoothCodexFont.FONT_HEIGHT) / 2;
            SmoothCodexFont.drawStringWithShadow(displayString, textX, textY, textColor);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) return;
        if (mouseX >= left + 8 && mouseX <= left + listWidth + 4
                && mouseY >= raceRowTop && mouseY < listBottom) {
            int row = (mouseY - raceRowTop) / RACE_ROW_HEIGHT;
            int index = raceScroll + row;
            if (index >= 0 && index < Race.ids().size()) {
                selectedRace = Race.ids().get(index);
                detailsScroll = 0;
            }
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int amount = Mouse.getEventDWheel();
        if (amount == 0) return;
        int mouseX = Mouse.getEventX() * width / mc.displayWidth;
        int mouseY = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        if (mouseX < left + listWidth + 8) {
            int maxRaceScroll = Math.max(0, Race.ids().size() - visibleRaceRows);
            raceScroll = clamp(raceScroll + (amount < 0 ? 1 : -1), 0, maxRaceScroll);
        } else {
            detailsScroll = clamp(detailsScroll + (amount < 0 ? 30 : -30), 0, detailMaxScroll);
        }
    }

    @Override public boolean doesGuiPauseGame() { return false; }
}
