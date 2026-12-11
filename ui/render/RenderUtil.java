package avira.ui.render;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

public final class RenderUtil {

    private static final int CORNER_SEGMENTS = 6;
    private static final int CIRCLE_SEGMENTS = 48;
    private static final float[] CORNER_COS = new float[(CORNER_SEGMENTS + 1) * 4];
    private static final float[] CORNER_SIN = new float[(CORNER_SEGMENTS + 1) * 4];
    private static final float[] CIRCLE_COS = new float[CIRCLE_SEGMENTS + 1];
    private static final float[] CIRCLE_SIN = new float[CIRCLE_SEGMENTS + 1];

    static {
        for (int q = 0; q < 4; q++) {
            for (int s = 0; s <= CORNER_SEGMENTS; s++) {
                double a = Math.toRadians(180.0 + q * 90.0 + 90.0 * s / CORNER_SEGMENTS);
                CORNER_COS[q * (CORNER_SEGMENTS + 1) + s] = (float) Math.cos(a);
                CORNER_SIN[q * (CORNER_SEGMENTS + 1) + s] = (float) Math.sin(a);
            }
        }
        for (int i = 0; i <= CIRCLE_SEGMENTS; i++) {
            double a = Math.PI * 2 * i / CIRCLE_SEGMENTS;
            CIRCLE_COS[i] = (float) Math.cos(a);
            CIRCLE_SIN[i] = (float) Math.sin(a);
        }
    }

    private static float opacity = 1f;
    private static boolean cullWasEnabled;
    private static final float[] PATH_A = new float[(CORNER_SEGMENTS + 1) * 8];
    private static final float[] PATH_B = new float[(CORNER_SEGMENTS + 1) * 8];
    private static final float[] RING = new float[CIRCLE_SEGMENTS * 2];
    private static int cachedWidth = -1, cachedHeight = -1, cachedGuiScale = -1, cachedScale = 1;
    private static boolean cachedUnicode;

    private RenderUtil() {
    }

    public static void setOpacity(float value) {
        opacity = value < 0f ? 0f : value > 1f ? 1f : value;
    }

    public static float getOpacity() {
        return opacity;
    }

    public static int applyOpacity(int argb) {
        if (opacity >= 1f) {
            return argb;
        }
        int alpha = Math.round((argb >>> 24) * opacity);
        return alpha << 24 | argb & 0xFFFFFF;
    }

    public static int withAlpha(int rgb, float alpha) {
        int a = Math.round(Math.max(0f, Math.min(1f, alpha)) * 255f);
        return a << 24 | rgb & 0xFFFFFF;
    }

    public static int lerpColor(int from, int to, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = lerp(from >>> 24, to >>> 24, t);
        int r = lerp(from >> 16 & 255, to >> 16 & 255, t);
        int g = lerp(from >> 8 & 255, to >> 8 & 255, t);
        int b = lerp(from & 255, to & 255, t);
        return a << 24 | r << 16 | g << 8 | b;
    }

    private static int lerp(int from, int to, float t) {
        return Math.round(from + (to - from) * t);
    }

    public static int scaleFactor() {
        Minecraft mc = Minecraft.getMinecraft();
        boolean unicode = mc.isUnicode();
        if (mc.displayWidth != cachedWidth || mc.displayHeight != cachedHeight || mc.gameSettings.guiScale != cachedGuiScale || unicode != cachedUnicode) {
            cachedWidth = mc.displayWidth;
            cachedHeight = mc.displayHeight;
            cachedGuiScale = mc.gameSettings.guiScale;
            cachedUnicode = unicode;
            cachedScale = new ScaledResolution(mc).getScaleFactor();
        }
        return cachedScale;
    }

    public static float snap(float size) {
        int scale = scaleFactor();
        return Math.max(1, Math.round(size * scale)) / (float) scale;
    }

    public static void rect(float x1, float y1, float x2, float y2, int color) {
        quad(x1, y1, x2, y2, color, color, color, color);
    }

    public static void gradientV(float x1, float y1, float x2, float y2, int top, int bottom) {
        quad(x1, y1, x2, y2, top, top, bottom, bottom);
    }

    public static void gradientH(float x1, float y1, float x2, float y2, int left, int right) {
        quad(x1, y1, x2, y2, left, right, right, left);
    }

    private static void quad(float x1, float y1, float x2, float y2, int topLeft, int topRight, int bottomRight, int bottomLeft) {
        WorldRenderer wr = begin(GL11.GL_QUADS);
        vertex(wr, x1, y1, topLeft);
        vertex(wr, x1, y2, bottomLeft);
        vertex(wr, x2, y2, bottomRight);
        vertex(wr, x2, y1, topRight);
        end();
    }

    public static void roundedRect(float x, float y, float w, float h, float radius, int color) {
        roundedRectGradient(x, y, w, h, radius, color, color, color, color);
    }

    public static void roundedRectGradient(float x, float y, float w, float h, float radius,
            int topLeft, int topRight, int bottomRight, int bottomLeft) {
        float[] path = roundedPath(PATH_A, x, y, w, h, radius);
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
        vertex(wr, x + w / 2f, y + h / 2f, cornerBlend(topLeft, topRight, bottomRight, bottomLeft, 0.5f, 0.5f));
        for (int i = 0; i <= path.length; i += 2) {
            int k = i % path.length;
            int color = cornerBlend(topLeft, topRight, bottomRight, bottomLeft, (path[k] - x) / w, (path[k + 1] - y) / h);
            vertex(wr, path[k], path[k + 1], color);
        }
        end();
    }

    private static int cornerBlend(int topLeft, int topRight, int bottomRight, int bottomLeft, float fx, float fy) {
        return lerpColor(lerpColor(topLeft, topRight, fx), lerpColor(bottomLeft, bottomRight, fx), fy);
    }

    public static void roundedOutline(float x, float y, float w, float h, float radius, float thickness, int color) {
        float[] outer = roundedPath(PATH_A, x, y, w, h, radius);
        float[] inner = roundedPath(PATH_B, x + thickness, y + thickness, w - thickness * 2f, h - thickness * 2f, radius - thickness);
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= outer.length; i += 2) {
            int k = i % outer.length;
            vertex(wr, outer[k], outer[k + 1], color);
            vertex(wr, inner[k], inner[k + 1], color);
        }
        end();
    }

    public static void shadow(float x, float y, float w, float h, float radius, float size, int color) {
        if (size <= 0f || (color >>> 24) == 0) {
            return;
        }
        float[] inner = roundedPath(PATH_A, x, y, w, h, radius);
        float[] outer = roundedPath(PATH_B, x - size, y - size, w + size * 2f, h + size * 2f, radius + size);
        int clear = color & 0xFFFFFF;
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= inner.length; i += 2) {
            int k = i % inner.length;
            vertex(wr, inner[k], inner[k + 1], color);
            vertex(wr, outer[k], outer[k + 1], clear);
        }
        end();
    }

    private static float[] roundedPath(float[] path, float x, float y, float w, float h, float radius) {
        float r = Math.max(0f, Math.min(radius, Math.min(w, h) / 2f));
        int i = arc(path, 0, 0, x + r, y + r, r);
        i = arc(path, i, 1, x + w - r, y + r, r);
        i = arc(path, i, 2, x + w - r, y + h - r, r);
        arc(path, i, 3, x + r, y + h - r, r);
        return path;
    }

    private static int arc(float[] out, int index, int quarter, float cx, float cy, float r) {
        int base = quarter * (CORNER_SEGMENTS + 1);
        for (int s = 0; s <= CORNER_SEGMENTS; s++) {
            out[index++] = cx + r * CORNER_COS[base + s];
            out[index++] = cy + r * CORNER_SIN[base + s];
        }
        return index;
    }

    public static void circle(float cx, float cy, float radius, int color) {
        WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
        vertex(wr, cx, cy, color);
        for (int i = 0; i <= CIRCLE_SEGMENTS; i++) {
            vertex(wr, cx + radius * CIRCLE_COS[i], cy + radius * CIRCLE_SIN[i], color);
        }
        end();
        ring(cx, cy, radius, 1f, color);
    }

    public static void ring(float cx, float cy, float radius, float widthPx, int color) {
        float[] points = RING;
        for (int i = 0; i < CIRCLE_SEGMENTS; i++) {
            points[i * 2] = cx + radius * CIRCLE_COS[i];
            points[i * 2 + 1] = cy + radius * CIRCLE_SIN[i];
        }
        polyline(points, points.length, true, widthPx, color, false);
    }

    public static void glow(float cx, float cy, float radius, int color) {
        int middle = withAlpha(color, (color >>> 24) / 255f * 0.4f);
        int clear = color & 0xFFFFFF;
        float core = radius * 0.35f;

        WorldRenderer wr = begin(GL11.GL_TRIANGLE_FAN);
        vertex(wr, cx, cy, color);
        for (int i = 0; i <= CIRCLE_SEGMENTS; i++) {
            vertex(wr, cx + core * CIRCLE_COS[i], cy + core * CIRCLE_SIN[i], middle);
        }
        end();

        wr = begin(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= CIRCLE_SEGMENTS; i++) {
            float cos = CIRCLE_COS[i];
            float sin = CIRCLE_SIN[i];
            vertex(wr, cx + core * cos, cy + core * sin, middle);
            vertex(wr, cx + radius * cos, cy + radius * sin, clear);
        }
        end();
    }

    public static void triangles(float[] xy, int[] colors, int vertexCount) {
        if (vertexCount < 3) {
            return;
        }
        WorldRenderer wr = begin(GL11.GL_TRIANGLES);
        for (int i = 0; i < vertexCount; i++) {
            vertex(wr, xy[i * 2], xy[i * 2 + 1], colors[i]);
        }
        end();
    }

    public static void polyline(float[] points, int length, boolean closed, float widthPx, int color, boolean roundJoins) {
        if (length < 4) {
            return;
        }
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
        GL11.glLineWidth(widthPx);
        WorldRenderer wr = begin(closed ? GL11.GL_LINE_LOOP : GL11.GL_LINE_STRIP);
        for (int i = 0; i + 1 < length; i += 2) {
            vertex(wr, points[i], points[i + 1], color);
        }
        end();
        GL11.glLineWidth(1f);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);

        if (roundJoins && widthPx > 1.5f) {
            GL11.glEnable(GL11.GL_POINT_SMOOTH);
            GL11.glPointSize(widthPx);
            wr = begin(GL11.GL_POINTS);
            for (int i = 0; i + 1 < length; i += 2) {
                vertex(wr, points[i], points[i + 1], color);
            }
            end();
            GL11.glPointSize(1f);
            GL11.glDisable(GL11.GL_POINT_SMOOTH);
        }
    }

    public static void texture(int textureId, float x, float y, float w, float h, int color) {
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(textureId);
        textureRegion(x, y, w, h, 0f, 0f, 1f, 1f, color);
    }

    public static void textureRegion(float x, float y, float w, float h, float u0, float v0, float u1, float v1, int color) {
        int argb = applyOpacity(color);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.color((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);

        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        wr.pos(x, y + h, 0.0D).tex(u0, v1).endVertex();
        wr.pos(x + w, y + h, 0.0D).tex(u1, v1).endVertex();
        wr.pos(x + w, y, 0.0D).tex(u1, v0).endVertex();
        wr.pos(x, y, 0.0D).tex(u0, v0).endVertex();
        tessellator.draw();

        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.enableAlpha();
        GlStateManager.disableBlend();
    }

    public static void scissor(float x, float y, float w, float h) {
        Minecraft mc = Minecraft.getMinecraft();
        int scale = scaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(Math.round(x * scale), mc.displayHeight - Math.round((y + h) * scale),
                Math.max(0, Math.round(w * scale)), Math.max(0, Math.round(h * scale)));
    }

    public static void endScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    private static WorldRenderer begin(int mode) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        cullWasEnabled = GlStateManager.isCullEnabled();
        GlStateManager.disableCull();
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(mode, DefaultVertexFormats.POSITION_COLOR);
        return wr;
    }

    private static void end() {
        Tessellator.getInstance().draw();
        if (cullWasEnabled) {
            GlStateManager.enableCull();
        }
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    private static void vertex(WorldRenderer wr, float x, float y, int color) {
        int argb = applyOpacity(color);
        wr.pos(x, y, 0.0D).color((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f).endVertex();
    }
}
