package avira.ui.font;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import org.lwjgl.opengl.GL11;

import avira.ui.render.RenderUtil;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

public class AviraFont {

    public enum Align {
        LEFT, CENTER, RIGHT
    }

    private static final int FIRST_CHAR = 32;
    private static final int LAST_CHAR = 126;

    private final int pixelSize;
    private final int scaleFactor;
    private final int pad;
    private final int ascent;
    private final int cellHeight;
    private final float capHeight;
    private final int[] advance = new int[LAST_CHAR + 1];
    private final int[] cellX = new int[LAST_CHAR + 1];
    private final int[] cellY = new int[LAST_CHAR + 1];
    private final int textureWidth;
    private final int textureHeight;
    private final int textureId;

    AviraFont(Font base, int pixelSize, int scaleFactor) {
        this.pixelSize = pixelSize;
        this.scaleFactor = scaleFactor;
        Font font = base.deriveFont((float) pixelSize);

        Graphics2D probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        applyHints(probe);
        probe.setFont(font);
        FontMetrics metrics = probe.getFontMetrics();
        ascent = metrics.getAscent();
        capHeight = (float) font.createGlyphVector(probe.getFontRenderContext(), "H").getVisualBounds().getHeight();
        pad = 2 + pixelSize / 6;
        cellHeight = ascent + metrics.getDescent() + pad * 2;

        long area = 0;
        int widest = 0;
        for (int c = FIRST_CHAR; c <= LAST_CHAR; c++) {
            advance[c] = metrics.charWidth((char) c);
            int w = advance[c] + pad * 2;
            widest = Math.max(widest, w);
            area += (long) w * cellHeight;
        }
        probe.dispose();

        textureWidth = powerOfTwo(Math.max(widest, (int) Math.sqrt(area)));
        int x = 0;
        int y = 0;
        for (int c = FIRST_CHAR; c <= LAST_CHAR; c++) {
            int w = advance[c] + pad * 2;
            if (x + w > textureWidth) {
                x = 0;
                y += cellHeight;
            }
            cellX[c] = x;
            cellY[c] = y;
            x += w;
        }
        textureHeight = powerOfTwo(y + cellHeight);

        BufferedImage atlas = new BufferedImage(textureWidth, textureHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = atlas.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.setColor(new Color(255, 255, 255, 0));
        g.fillRect(0, 0, textureWidth, textureHeight);
        g.setComposite(AlphaComposite.SrcOver);
        applyHints(g);
        g.setFont(font);
        g.setColor(Color.WHITE);
        for (int c = FIRST_CHAR; c <= LAST_CHAR; c++) {
            g.drawString(String.valueOf((char) c), cellX[c] + pad, cellY[c] + pad + ascent);
        }
        g.dispose();

        textureId = TextureUtil.glGenTextures();
        TextureUtil.uploadTextureImageAllocate(textureId, atlas, true, true);
    }

    public float draw(String text, float x, float centerY, int color, float trackingEm, Align align) {
        if (text == null || text.isEmpty()) {
            return x;
        }
        float tracking = trackingEm * pixelSize;
        float width = widthPx(text, tracking);
        float start = x * scaleFactor;
        if (align == Align.CENTER) {
            start -= width / 2f;
        } else if (align == Align.RIGHT) {
            start -= width;
        }
        render(text, Math.round(start), baseline(centerY), color, tracking);
        return (start + width) / scaleFactor;
    }

    public void drawFitted(String text, float x, float centerY, int color, float width) {
        if (text == null || text.isEmpty()) {
            return;
        }
        float tracking = 0f;
        if (text.length() > 1) {
            tracking = Math.max(0f, (width * scaleFactor - widthPx(text, 0f)) / (text.length() - 1));
        }
        render(text, Math.round(x * scaleFactor), baseline(centerY), color, tracking);
    }

    public float getWidth(String text, float trackingEm) {
        return widthPx(text, trackingEm * pixelSize) / scaleFactor;
    }

    public float getCapHeight() {
        return capHeight / scaleFactor;
    }

    void delete() {
        TextureUtil.deleteTexture(textureId);
    }

    private float baseline(float centerY) {
        return Math.round(centerY * scaleFactor + capHeight / 2f);
    }

    private float widthPx(String text, float tracking) {
        if (text == null || text.isEmpty()) {
            return 0f;
        }
        float width = 0f;
        for (int i = 0; i < text.length(); i++) {
            width += advance[glyph(text.charAt(i))];
        }
        return width + tracking * (text.length() - 1);
    }

    private void render(String text, float startPx, float baselinePx, int color, float trackingPx) {
        int argb = RenderUtil.applyOpacity(color);
        float alpha = (argb >>> 24) / 255f;
        if (alpha <= 0.004f) {
            return;
        }

        GlStateManager.pushMatrix();
        GlStateManager.scale(1f / scaleFactor, 1f / scaleFactor, 1f);
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableAlpha();
        GlStateManager.bindTexture(textureId);
        GlStateManager.color((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, alpha);

        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        float top = baselinePx - ascent - pad;
        float bottom = top + cellHeight;
        float pen = startPx;
        for (int i = 0; i < text.length(); i++) {
            int c = glyph(text.charAt(i));
            float left = Math.round(pen) - pad;
            float right = left + advance[c] + pad * 2;
            float u0 = cellX[c] / (float) textureWidth;
            float u1 = (cellX[c] + advance[c] + pad * 2) / (float) textureWidth;
            float v0 = cellY[c] / (float) textureHeight;
            float v1 = (cellY[c] + cellHeight) / (float) textureHeight;
            wr.pos(left, bottom, 0.0D).tex(u0, v1).endVertex();
            wr.pos(right, bottom, 0.0D).tex(u1, v1).endVertex();
            wr.pos(right, top, 0.0D).tex(u1, v0).endVertex();
            wr.pos(left, top, 0.0D).tex(u0, v0).endVertex();
            pen += advance[c] + trackingPx;
        }
        tessellator.draw();

        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    private static int glyph(char c) {
        return c >= FIRST_CHAR && c <= LAST_CHAR ? c : '?';
    }

    private static int powerOfTwo(int value) {
        int size = 64;
        while (size < value) {
            size <<= 1;
        }
        return size;
    }

    private static void applyHints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }
}
