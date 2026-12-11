package avira.cosmetics;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

public final class Shapes {

    private static float light = 1f;
    private static boolean lightingWas;
    private static boolean cullWas;

    private Shapes() {
    }

    public static void begin(float brightness) {
        light = brightness;
        lightingWas = GlStateManager.isLightingEnabled();
        cullWas = GlStateManager.isCullEnabled();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
    }

    public static void end() {
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.disableBlend();
        if (cullWas) {
            GlStateManager.enableCull();
        }
        if (lightingWas) {
            GlStateManager.enableLighting();
        }
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    public static void additive(boolean on) {
        if (on) {
            GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
            GlStateManager.depthMask(false);
        } else {
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.depthMask(true);
        }
    }

    private static void vertex(WorldRenderer wr, double x, double y, double z, int color, float shade) {
        float k = shade * light;
        wr.pos(x, y, z).color((color >> 16 & 255) / 255f * k, (color >> 8 & 255) / 255f * k, (color & 255) / 255f * k, (color >>> 24) / 255f)
                .endVertex();
    }

    public static void box(float x1, float y1, float z1, float x2, float y2, float z2, int color) {
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        quad(wr, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, color, 1f);
        quad(wr, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, color, 0.5f);
        quad(wr, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, color, 0.8f);
        quad(wr, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, color, 0.8f);
        quad(wr, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, color, 0.65f);
        quad(wr, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, color, 0.65f);
        tessellator.draw();
    }

    private static void quad(WorldRenderer wr, double ax, double ay, double az, double bx, double by, double bz, double cx, double cy, double cz,
            double dx, double dy, double dz, int color, float shade) {
        vertex(wr, ax, ay, az, color, shade);
        vertex(wr, bx, by, bz, color, shade);
        vertex(wr, cx, cy, cz, color, shade);
        vertex(wr, dx, dy, dz, color, shade);
    }

    public static void ring(float y, float inner, float outer, int innerColor, int outerColor, int segments) {
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i <= segments; i++) {
            double angle = Math.PI * 2.0 * i / segments;
            double cos = Math.cos(angle), sin = Math.sin(angle);
            vertex(wr, cos * inner, y, sin * inner, innerColor, 1f);
            vertex(wr, cos * outer, y, sin * outer, outerColor, 1f);
        }
        tessellator.draw();
    }

    public static void tube(float y, float radius, float thickness, int color, int segments) {
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i <= segments; i++) {
            double angle = Math.PI * 2.0 * i / segments;
            double cos = Math.cos(angle), sin = Math.sin(angle);
            vertex(wr, cos * radius, y - thickness / 2f, sin * radius, color, 0.75f);
            vertex(wr, cos * radius, y + thickness / 2f, sin * radius, color, 0.75f);
        }
        tessellator.draw();
    }

    public static void cone(float baseY, float radius, float tipY, int colorA, int colorB, int segments) {
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < segments; i++) {
            double a1 = Math.PI * 2.0 * i / segments, a2 = Math.PI * 2.0 * (i + 1) / segments;
            int color = i % 2 == 0 ? colorA : colorB;
            float shade = 0.7f + 0.3f * (float) Math.abs(Math.cos((a1 + a2) / 2.0 - 0.8));
            vertex(wr, 0, tipY, 0, color, shade);
            vertex(wr, Math.cos(a1) * radius, baseY, Math.sin(a1) * radius, color, shade);
            vertex(wr, Math.cos(a2) * radius, baseY, Math.sin(a2) * radius, color, shade);
            vertex(wr, 0, baseY, 0, color, 0.5f);
            vertex(wr, Math.cos(a2) * radius, baseY, Math.sin(a2) * radius, color, 0.5f);
            vertex(wr, Math.cos(a1) * radius, baseY, Math.sin(a1) * radius, color, 0.5f);
        }
        tessellator.draw();
    }

    public static void fan(float[] points, int rootColor, int edgeColor, float z) {
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        vertex(wr, points[0], points[1], z, rootColor, 1f);
        for (int i = 2; i + 1 < points.length; i += 2) {
            vertex(wr, points[i], points[i + 1], z, edgeColor, 0.9f);
        }
        tessellator.draw();
    }

    public static void texQuad(float x0, float x1, float y, float z0, float z1, float u0, float u1, float v0, float v1) {
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        float k = light;
        wr.pos(x0, y, z0).tex(u0, v0).color(k, k, k, 1f).endVertex();
        wr.pos(x1, y, z0).tex(u1, v0).color(k, k, k, 1f).endVertex();
        wr.pos(x1, y, z1).tex(u1, v1).color(k, k, k, 1f).endVertex();
        wr.pos(x0, y, z1).tex(u0, v1).color(k, k, k, 1f).endVertex();
        tessellator.draw();
    }

    public static void panel(float x0, float x1, float y0, float y1, float u0, float u1, float v0, float v1) {
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        float k = light;
        wr.pos(x0, y0, 0).tex(u0, v0).color(k, k, k, 1f).endVertex();
        wr.pos(x1, y0, 0).tex(u1, v0).color(k, k, k, 1f).endVertex();
        wr.pos(x1, y1, 0).tex(u1, v1).color(k, k, k, 1f).endVertex();
        wr.pos(x0, y1, 0).tex(u0, v1).color(k, k, k, 1f).endVertex();
        tessellator.draw();
    }

    public static void bone(float x1, float y1, float x2, float y2, float width, float z, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length <= 0f) {
            return;
        }
        float nx = -dy / length * width / 2f, ny = dx / length * width / 2f;
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        vertex(wr, x1 + nx, y1 + ny, z, color, 1f);
        vertex(wr, x2 + nx * 0.5f, y2 + ny * 0.5f, z, color, 1f);
        vertex(wr, x2 - nx * 0.5f, y2 - ny * 0.5f, z, color, 1f);
        vertex(wr, x1 - nx, y1 - ny, z, color, 1f);
        tessellator.draw();
    }
}
