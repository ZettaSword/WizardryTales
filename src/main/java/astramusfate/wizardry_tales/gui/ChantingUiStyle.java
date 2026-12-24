package astramusfate.wizardry_tales.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

/** Shared plum-and-gold presentation for the Chanting configuration screens. */
final class ChantingUiStyle {
    static final int GOLD = 0xFFFFC45B;
    static final int BACKGROUND = 0xFF160E1D;
    static final int PANEL = 0xFF1E1428;
    static final int PANEL_EDGE = 0xFF49305C;
    static final int ROW = 0xFF281B35;
    static final int MUTED = 0xFFB4AABD;
    static final int TEXT = 0xFFE9E1EE;

    private ChantingUiStyle() {
    }

    static void drawBackdrop(int width, int height) {
        int top = 0xFF0B0711;
        int bottom = 0xFF1B1025;
        GlStateManager.disableTexture2D();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        buffer.pos(0, height, 0).color((bottom >> 16 & 255) / 255.0F,
                (bottom >> 8 & 255) / 255.0F, (bottom & 255) / 255.0F, 1.0F).endVertex();
        buffer.pos(width, height, 0).color((bottom >> 16 & 255) / 255.0F,
                (bottom >> 8 & 255) / 255.0F, (bottom & 255) / 255.0F, 1.0F).endVertex();
        buffer.pos(width, 0, 0).color((top >> 16 & 255) / 255.0F,
                (top >> 8 & 255) / 255.0F, (top & 255) / 255.0F, 1.0F).endVertex();
        buffer.pos(0, 0, 0).color((top >> 16 & 255) / 255.0F,
                (top >> 8 & 255) / 255.0F, (top & 255) / 255.0F, 1.0F).endVertex();
        Tessellator.getInstance().draw();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    static void drawPanel(int x, int y, int width, int height, int fill) {
        if (width < 2 || height < 2) return;
        Gui.drawRect(x, y, x + width, y + height, fill);
        Gui.drawRect(x, y, x + width, y + 1, PANEL_EDGE);
        Gui.drawRect(x, y + height - 1, x + width, y + height, PANEL_EDGE);
        Gui.drawRect(x, y, x + 1, y + height, PANEL_EDGE);
        Gui.drawRect(x + width - 1, y, x + width, y + height, PANEL_EDGE);
        int corner = Math.min(7, Math.min(width / 3, height / 3));
        int accent = 0xFF79542F;
        Gui.drawRect(x + 1, y + 1, x + corner, y + 2, accent);
        Gui.drawRect(x + 1, y + 1, x + 2, y + corner, accent);
        Gui.drawRect(x + width - corner, y + 1, x + width - 1, y + 2, accent);
        Gui.drawRect(x + width - 2, y + 1, x + width - 1, y + corner, accent);
        Gui.drawRect(x + 1, y + height - 2, x + corner, y + height - 1, accent);
        Gui.drawRect(x + 1, y + height - corner, x + 2, y + height - 1, accent);
        Gui.drawRect(x + width - corner, y + height - 2, x + width - 1, y + height - 1, accent);
        Gui.drawRect(x + width - 2, y + height - corner, x + width - 1, y + height - 1, accent);
    }

    static void drawDivider(int x, int y, int width) {
        if (width < 8) return;
        int center = x + width / 2;
        Gui.drawRect(x, y, center - 5, y + 1, PANEL_EDGE);
        Gui.drawRect(center + 5, y, x + width, y + 1, PANEL_EDGE);
        Gui.drawRect(center - 2, y - 2, center + 2, y + 2, GOLD);
        Gui.drawRect(center - 4, y - 1, center + 4, y + 1, 0xFF8A633C);
    }

    static int textWidth(String text) {
        return SmoothCodexFont.getStringWidth(text);
    }

    static void centered(String text, int centerX, int y, int color) {
        SmoothCodexFont.drawString(text, centerX - textWidth(text) / 2, y, color);
    }

    static void heading(String title, String subtitle, int x, int y) {
        SmoothCodexFont.drawStringWithShadow(title, x, y, GOLD);
        if (subtitle != null && !subtitle.isEmpty()) {
            SmoothCodexFont.drawString(subtitle, x, y + 18, MUTED);
        }
    }

    static final class Button extends GuiButton {
        Button(int id, int x, int y, int width, int height, String label) {
            super(id, x, y, width, height, label);
        }

        @Override
        public void drawButton(Minecraft minecraft, int mouseX, int mouseY, float partialTicks) {
            if (!visible) return;
            boolean hovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
            int fill = enabled ? (hovered ? 0xFF34213F : PANEL) : 0xFF1B1521;
            Gui.drawRect(x, y, x + width, y + height, fill);
            Gui.drawRect(x + 1, y + 1, x + width - 1, y + 2,
                    enabled && hovered ? GOLD : 0xFF593D68);
            int edge = !enabled ? 0xFF403749 : hovered ? GOLD : PANEL_EDGE;
            Gui.drawRect(x, y, x + width, y + 1, edge);
            Gui.drawRect(x, y + height - 1, x + width, y + height, edge);
            Gui.drawRect(x, y, x + 1, y + height, edge);
            Gui.drawRect(x + width - 1, y, x + width, y + height, edge);
            int labelWidth = textWidth(displayString);
            int labelX = x + Math.max(4, (width - labelWidth) / 2);
            int labelY = y + Math.max(0, (height - SmoothCodexFont.FONT_HEIGHT) / 2);
            SmoothCodexFont.drawStringWithShadow(displayString, labelX, labelY,
                    enabled ? TEXT : MUTED);
        }
    }

    static final class TextField extends GuiTextField {
        TextField(int id, net.minecraft.client.gui.FontRenderer fontRenderer,
                  int x, int y, int width, int height) {
            super(id, fontRenderer, x, y, width, height);
            setTextColor(TEXT);
            setDisabledTextColour(MUTED);
        }

        @Override
        public void drawTextBox() {
            Gui.drawRect(x, y, x + width, y + height, 0xFF100A17);
            int edge = isFocused() ? GOLD : PANEL_EDGE;
            Gui.drawRect(x, y, x + width, y + 1, edge);
            Gui.drawRect(x, y + height - 1, x + width, y + height, edge);
            Gui.drawRect(x, y, x + 1, y + height, edge);
            Gui.drawRect(x + width - 1, y, x + width, y + height, edge);

            String text = getText();
            int cursor = Math.max(0, Math.min(text.length(), getCursorPosition()));
            int availableWidth = Math.max(1, width - 10);
            int start = 0;
            while (start < cursor && textWidth(text.substring(start, cursor)) > availableWidth - 8) start++;

            Minecraft minecraft = Minecraft.getMinecraft();
            ScaledResolution resolution = new ScaledResolution(minecraft);
            int scale = resolution.getScaleFactor();
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor((x + 4) * scale,
                    (resolution.getScaledHeight() - y - height + 3) * scale,
                    Math.max(1, (width - 8) * scale), Math.max(1, (height - 6) * scale));
            int textX = x + 5;
            int textY = y + Math.max(0, (height - SmoothCodexFont.FONT_HEIGHT) / 2);
            SmoothCodexFont.drawString(text.substring(start), textX, textY, TEXT);
            if (isFocused() && (System.currentTimeMillis() / 500L) % 2L == 0L) {
                int cursorX = textX + textWidth(text.substring(start, cursor));
                Gui.drawRect(cursorX, y + 3, cursorX + 1, y + height - 3, GOLD);
            }
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }
    }
}
