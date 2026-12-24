package astramusfate.wizardry_tales.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A small antialiased serif font atlas used only by the Chanting Codex. */
public final class SmoothCodexFont {
    public static final int FONT_HEIGHT = 13;

    private static final int ATLAS_WIDTH = 512;
    private static final int ATLAS_HEIGHT = 512;
    private static final int CELL_WIDTH = 32;
    private static final int CELL_HEIGHT = 40;
    private static final float UI_SCALE = 0.4F;
    private static final Font FONT = new Font(Font.SERIF, Font.PLAIN, 28);
    private static final Map<Character, Glyph> GLYPHS = new HashMap<>();
    private static ResourceLocation textureLocation;
    private static boolean initialized;

    private SmoothCodexFont() {
    }

    public static int getStringWidth(String text) {
        if (text == null || text.isEmpty()) return 0;
        ensureAtlas();
        float width = 0.0F;
        for (int i = 0; i < text.length(); i++) {
            Glyph glyph = glyphFor(text.charAt(i));
            width += glyph.advance * UI_SCALE;
        }
        return (int) Math.ceil(width);
    }

    public static int drawString(String text, int x, int y, int color) {
        return drawStringAt(text, x, y, color);
    }

    public static int drawStringWithShadow(String text, int x, int y, int color) {
        drawStringAt(text, x + 1, y + 1, 0x88000000);
        return drawStringAt(text, x, y, color);
    }

    public static void drawSplitString(String text, int x, int y, int maxWidth, int color) {
        List<String> lines = listFormattedStringToWidth(text, maxWidth);
        for (String line : lines) {
            drawStringAt(line, x, y, color);
            y += FONT_HEIGHT;
        }
    }

    public static List<String> listFormattedStringToWidth(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text == null) {
            lines.add("");
            return lines;
        }
        int width = Math.max(1, maxWidth);
        String[] paragraphs = text.split("\\n", -1);
        for (String paragraph : paragraphs) wrapParagraph(paragraph, width, lines);
        if (lines.isEmpty()) lines.add("");
        return lines;
    }

    private static void wrapParagraph(String paragraph, int maxWidth, List<String> lines) {
        if (paragraph.isEmpty()) {
            lines.add("");
            return;
        }
        String[] words = paragraph.trim().split("\\s+");
        StringBuilder line = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (getStringWidth(candidate) <= maxWidth) {
                if (line.length() != 0) line.append(' ');
                line.append(word);
            } else {
                if (line.length() != 0) {
                    lines.add(line.toString());
                    line.setLength(0);
                }
                if (getStringWidth(word) <= maxWidth) {
                    line.append(word);
                } else {
                    StringBuilder part = new StringBuilder();
                    for (int i = 0; i < word.length(); i++) {
                        char next = word.charAt(i);
                        String candidatePart = part.toString() + next;
                        if (part.length() != 0 && getStringWidth(candidatePart) > maxWidth) {
                            lines.add(part.toString());
                            part.setLength(0);
                        }
                        part.append(next);
                    }
                    line.append(part);
                }
            }
        }
        if (line.length() != 0) lines.add(line.toString());
    }

    private static int drawStringAt(String text, int x, int y, int color) {
        if (text == null || text.isEmpty()) return 0;
        ensureAtlas();

        Minecraft minecraft = Minecraft.getMinecraft();
        minecraft.getTextureManager().bindTexture(textureLocation);
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        float red = ((color >> 16) & 255) / 255.0F;
        float green = ((color >> 8) & 255) / 255.0F;
        float blue = (color & 255) / 255.0F;
        float alpha = ((color >>> 24) & 255) / 255.0F;
        GlStateManager.color(red, green, blue, alpha == 0.0F ? 1.0F : alpha);

        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        float cursorX = x;
        for (int i = 0; i < text.length(); i++) {
            Glyph glyph = glyphFor(text.charAt(i));
            float advance = glyph.advance * UI_SCALE;
            if (glyph.advance > 0) {
                float glyphWidth = advance;
                float glyphHeight = FONT_HEIGHT;
                float x0 = cursorX;
                float x1 = cursorX + glyphWidth;
                float y0 = y;
                float y1 = y + glyphHeight;
                buffer.pos(x0, y1, 0).tex(glyph.u0, glyph.v1).endVertex();
                buffer.pos(x1, y1, 0).tex(glyph.u1, glyph.v1).endVertex();
                buffer.pos(x1, y0, 0).tex(glyph.u1, glyph.v0).endVertex();
                buffer.pos(x0, y0, 0).tex(glyph.u0, glyph.v0).endVertex();
            }
            cursorX += advance;
        }
        Tessellator.getInstance().draw();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        return (int) Math.ceil(cursorX - x);
    }

    private static Glyph glyphFor(char character) {
        Glyph glyph = GLYPHS.get(character);
        if (glyph == null) glyph = GLYPHS.get('?');
        return glyph;
    }

    private static void ensureAtlas() {
        if (initialized) return;
        initialized = true;

        BufferedImage image = new BufferedImage(ATLAS_WIDTH, ATLAS_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setFont(FONT);
        graphics.setColor(Color.WHITE);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        FontMetrics metrics = graphics.getFontMetrics();
        int glyphHeight = metrics.getHeight();
        int topInset = Math.max(0, (CELL_HEIGHT - glyphHeight) / 2);
        int baselineOffset = topInset + metrics.getAscent();

        String characters = makeCharacters();
        int columns = ATLAS_WIDTH / CELL_WIDTH;
        for (int i = 0; i < characters.length(); i++) {
            char character = characters.charAt(i);
            int cellX = (i % columns) * CELL_WIDTH;
            int cellY = (i / columns) * CELL_HEIGHT;
            int advance = metrics.charWidth(character);
            graphics.drawString(String.valueOf(character), cellX, cellY + baselineOffset);
            float u0 = (float) cellX / ATLAS_WIDTH;
            float u1 = (float) (cellX + Math.max(1, advance)) / ATLAS_WIDTH;
            float v0 = (float) (cellY + topInset) / ATLAS_HEIGHT;
            float v1 = (float) (cellY + topInset + glyphHeight) / ATLAS_HEIGHT;
            GLYPHS.put(character, new Glyph(advance, u0, v0, u1, v1));
        }
        graphics.dispose();

        DynamicTexture texture = new DynamicTexture(image);
        textureLocation = Minecraft.getMinecraft().getTextureManager()
                .getDynamicTextureLocation("wizardry_tales/codex_serif", texture);
        Minecraft.getMinecraft().getTextureManager().bindTexture(textureLocation);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
    }

    private static String makeCharacters() {
        StringBuilder characters = new StringBuilder();
        for (char character = 32; character <= 126; character++) characters.append(character);
        characters.append("\u2013\u2014\u2019\u2018\u201C\u201D\u2026\u2022\u00D7");
        characters.append("\u2727\u2726\u25D4\u2638\u2736\u2669\u2637\u2668\u25C7\u2261\u221E\u25CE\u25BD");
        return characters.toString();
    }

    private static final class Glyph {
        private final int advance;
        private final float u0;
        private final float v0;
        private final float u1;
        private final float v1;

        private Glyph(int advance, float u0, float v0, float u1, float v1) {
            this.advance = advance;
            this.u0 = u0;
            this.v0 = v0;
            this.u1 = u1;
            this.v1 = v1;
        }
    }
}
