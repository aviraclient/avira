package avira.cosmetics;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;
import java.awt.image.BufferedImage;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureUtil;

public final class WingTexture {

    public enum Style {
        DRAGON(48, 32), FEATHER(40, 48), BUTTERFLY(40, 44);

        private final int width;
        private final int height;

        Style(int width, int height) {
            this.width = width;
            this.height = height;
        }
    }

    private final Style style;
    private final int base;
    private final int light;
    private final int dark;
    private final int frame;
    private int textureId = -1;

    public WingTexture(Style style, int base, int light, int dark, int frame) {
        this.style = style;
        this.base = base;
        this.light = light;
        this.dark = dark;
        this.frame = frame;
    }

    public Style getStyle() {
        return style;
    }

    public void bind() {
        if (textureId == -1) {
            textureId = TextureUtil.glGenTextures();
            TextureUtil.uploadTextureImageAllocate(textureId, paint(), false, true);
        }
        GlStateManager.bindTexture(textureId);
    }

    private static Color color(int argb) {
        return new Color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24);
    }

    private static int shade(int argb, float factor) {
        int r = Math.min(255, Math.round((argb >> 16 & 255) * factor));
        int g = Math.min(255, Math.round((argb >> 8 & 255) * factor));
        int b = Math.min(255, Math.round((argb & 255) * factor));
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }

    public BufferedImage paint() {
        BufferedImage image = new BufferedImage(style.width, style.height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        if (style == Style.DRAGON) {
            paintDragon(image, g);
        } else if (style == Style.FEATHER) {
            paintFeathers(image, g);
        } else {
            paintButterfly(image, g);
        }
        g.dispose();
        return image;
    }

    private void paintDragon(BufferedImage image, Graphics2D g) {
        int[][] tips = { { 46, 15 }, { 32, 27 }, { 17, 31 }, { 3, 26 } };
        GeneralPath membrane = new GeneralPath();
        membrane.moveTo(0, 4);
        membrane.lineTo(47, 3);
        membrane.lineTo(tips[0][0], tips[0][1]);
        for (int i = 1; i < tips.length; i++) {
            float mx = (tips[i - 1][0] + tips[i][0]) / 2f;
            float my = (tips[i - 1][1] + tips[i][1]) / 2f - 7f;
            membrane.quadTo(mx, my, tips[i][0], tips[i][1]);
        }
        membrane.lineTo(0, 21);
        membrane.closePath();
        g.setColor(color(base));
        g.fill(membrane);
        for (int y = 0; y < style.height; y++) {
            for (int x = 0; x < style.width; x++) {
                if ((image.getRGB(x, y) >>> 24) == 0) {
                    continue;
                }
                int a = Math.floorMod(x + y * 2, 8);
                int b = Math.floorMod(x - y * 2, 8);
                float distance = (float) Math.sqrt((x - 8) * (x - 8) + (y - 5) * (y - 5)) / 40f;
                int c = shade(base, 1.1f - distance * 0.45f);
                if (a == 0 || b == 0) {
                    c = shade(dark, 1f - distance * 0.2f);
                } else if (a == 1 || b == 1) {
                    c = shade(light, 1f - distance * 0.3f);
                }
                image.setRGB(x, y, c);
            }
        }
        g.setColor(color(shade(dark, 0.7f)));
        g.setStroke(new BasicStroke(1f));
        g.draw(membrane);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int[] tip : tips) {
            g.setColor(color(frame));
            g.drawLine(8, 5, tip[0], tip[1]);
        }
        g.setStroke(new BasicStroke(1f));
        g.setColor(color(shade(frame, 2.2f)));
        for (int[] tip : tips) {
            g.drawLine(8, 4, tip[0] - 1, tip[1] - 1);
        }
        g.setColor(color(frame));
        g.fillRect(0, 1, 48, 4);
        g.setColor(color(shade(frame, 2.2f)));
        g.fillRect(0, 1, 48, 1);
        g.setColor(color(shade(frame, 0.6f)));
        g.fillRect(0, 5, 48, 1);
        g.setColor(color(frame));
        g.fillRect(3, 0, 10, 8);
        g.setColor(color(shade(frame, 2.2f)));
        g.fillRect(3, 0, 10, 1);
    }

    private void paintFeathers(BufferedImage image, Graphics2D g) {
        GeneralPath wing = new GeneralPath();
        wing.moveTo(0, 22);
        wing.quadTo(6, 6, 24, 1);
        wing.lineTo(38, 0);
        wing.lineTo(40, 3);
        wing.lineTo(37, 11);
        int teeth = 9;
        float sx = 37f, sy = 11f, ex = 5f, ey = 47f;
        for (int i = 1; i <= teeth; i++) {
            float t0 = (i - 0.5f) / teeth, t1 = i / (float) teeth;
            float x0 = sx + (ex - sx) * t0, y0 = sy + (ey - sy) * t0;
            float x1 = sx + (ex - sx) * t1, y1 = sy + (ey - sy) * t1;
            wing.lineTo(x0 + 2.5f, y0 + 2.5f);
            wing.lineTo(x1, y1);
        }
        wing.lineTo(0, 40);
        wing.closePath();
        g.setColor(color(base));
        g.fill(wing);
        for (int y = 0; y < style.height; y++) {
            for (int x = 0; x < style.width; x++) {
                if ((image.getRGB(x, y) >>> 24) == 0) {
                    continue;
                }
                int stripe = Math.floorMod(x * 2 + y * 3, 11);
                int c = base;
                if (stripe == 0) {
                    c = dark;
                } else if (stripe == 1 || Math.floorMod(x * 7 + y * 13, 17) == 0) {
                    c = light;
                }
                float coverts = y < 18 - x * 0.3f ? 1.04f : 1f;
                image.setRGB(x, y, shade(c, coverts));
            }
        }
        boolean[] mask = new boolean[style.width * style.height];
        for (int y = 0; y < style.height; y++) {
            for (int x = 0; x < style.width; x++) {
                mask[y * style.width + x] = (image.getRGB(x, y) >>> 24) != 0;
            }
        }
        g.setColor(color(shade(dark, 0.95f)));
        for (int row = 0; row < 4; row++) {
            int ox = 4 + row * 8, oy = 10 + row * 8;
            g.drawLine(ox, oy, ox + 10, oy - 8);
        }
        g.setColor(color(shade(dark, 0.85f)));
        g.draw(wing);
        for (int y = 0; y < style.height; y++) {
            for (int x = 0; x < style.width; x++) {
                if (!mask[y * style.width + x]) {
                    image.setRGB(x, y, 0);
                }
            }
        }
    }

    private void paintButterfly(BufferedImage image, Graphics2D g) {
        GeneralPath upper = new GeneralPath();
        upper.moveTo(0, 18);
        upper.curveTo(4, 0, 30, -4, 39, 6);
        upper.curveTo(41, 14, 30, 22, 0, 22);
        upper.closePath();
        GeneralPath lower = new GeneralPath();
        lower.moveTo(0, 20);
        lower.curveTo(18, 20, 32, 30, 26, 40);
        lower.curveTo(18, 46, 4, 40, 0, 30);
        lower.closePath();
        g.setColor(color(base));
        g.fill(upper);
        g.fill(lower);
        for (int y = 0; y < style.height; y++) {
            for (int x = 0; x < style.width; x++) {
                if ((image.getRGB(x, y) >>> 24) == 0) {
                    continue;
                }
                float t = Math.min(1f, (float) Math.sqrt(x * x + (y - 20) * (y - 20)) / 34f);
                int c = shade(t > 0.55f ? light : base, 1.05f - t * 0.25f);
                image.setRGB(x, y, c);
            }
        }
        g.setColor(color(dark));
        g.fillOval(22, 6, 7, 7);
        g.fillOval(13, 29, 6, 6);
        g.setColor(color(0xFFFFFFFF));
        g.fillOval(24, 8, 3, 3);
        g.fillOval(15, 31, 2, 2);
        g.setColor(color(frame));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(upper);
        g.draw(lower);
    }
}
