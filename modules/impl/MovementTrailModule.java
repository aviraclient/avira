package avira.modules.impl;

import java.util.ArrayDeque;
import java.util.Iterator;

import org.lwjgl.opengl.GL11;

import avira.modules.Module;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.ui.Theme;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

public class MovementTrailModule extends Module {

    private static final int MAX_POINTS = 200;

    private final ModeSetting style = mode("Style", "Ribbon", "Line");
    private final ColorSetting color = color("Color", Theme.ACCENT);
    private final NumberSetting length = number("Length", 0.5f, 4f, 0.25f, 1.5f, "s");
    private final NumberSetting height = number("Height", 0.1f, 1.8f, 0.05f, 0.4f, " blocks").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return style.is("Ribbon");
        }
    });
    private final NumberSetting opacity = number("Opacity", 10f, 100f, 5f, 70f, "%");
    private final BooleanSetting firstPerson = bool("Show in first person", true);

    private final ArrayDeque<double[]> points = new ArrayDeque<double[]>();

    public MovementTrailModule() {
        super("Movement Trail", "Leaves a fading ribbon behind you as you move.", false);
    }

    @Override
    protected void onDisable() {
        points.clear();
    }

    @Override
    public void onTick() {
        EntityPlayerSP player = mc.thePlayer;
        if (player == null || mc.theWorld == null) {
            points.clear();
            return;
        }
        double[] last = points.peekLast();
        if (last != null) {
            double dx = player.posX - last[0], dy = player.posY - last[1], dz = player.posZ - last[2];
            double moved = dx * dx + dy * dy + dz * dz;
            if (moved > 16.0) {
                points.clear();
            } else if (moved < 0.0004) {
                return;
            }
        }
        points.addLast(new double[] { player.posX, player.posY, player.posZ, Minecraft.getSystemTime() });
        while (points.size() > MAX_POINTS) {
            points.removeFirst();
        }
    }

    @Override
    public void onRender3D(float partialTicks) {
        EntityPlayerSP player = mc.thePlayer;
        if (player == null || points.isEmpty() || !firstPerson.get() && mc.gameSettings.thirdPersonView == 0) {
            return;
        }
        long now = Minecraft.getSystemTime();
        float life = length.get() * 1000f;
        while (!points.isEmpty() && now - (long) points.peekFirst()[3] > life) {
            points.removeFirst();
        }
        if (points.isEmpty()) {
            return;
        }
        RenderManager rm = mc.getRenderManager();
        double headX = player.lastTickPosX + (player.posX - player.lastTickPosX) * partialTicks;
        double headY = player.lastTickPosY + (player.posY - player.lastTickPosY) * partialTicks;
        double headZ = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partialTicks;
        float base = opacity.get() / 100f;
        boolean ribbon = style.is("Ribbon");
        float top = height.get();

        GlStateManager.pushMatrix();
        mc.entityRenderer.disableLightmap();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(false);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        if (!ribbon) {
            GL11.glEnable(GL11.GL_LINE_SMOOTH);
            GL11.glLineWidth(2.5f);
        }
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(ribbon ? GL11.GL_TRIANGLE_STRIP : GL11.GL_LINE_STRIP, DefaultVertexFormats.POSITION_COLOR);
        int index = 0;
        Iterator<double[]> it = points.iterator();
        while (it.hasNext()) {
            double[] p = it.next();
            float fade = 1f - (now - (long) p[3]) / life;
            put(wr, p[0], p[1], p[2], rm, index++, fade * base, ribbon, top);
        }
        put(wr, headX, headY, headZ, rm, index, base, ribbon, top);
        Tessellator.getInstance().draw();
        if (!ribbon) {
            GL11.glLineWidth(1f);
            GL11.glDisable(GL11.GL_LINE_SMOOTH);
        }
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        mc.entityRenderer.enableLightmap();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    private void put(WorldRenderer wr, double x, double y, double z, RenderManager rm, int index, float alpha, boolean ribbon, float top) {
        int c = color.get(index * 0.015f);
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
        double rx = x - rm.viewerPosX, ry = y - rm.viewerPosY, rz = z - rm.viewerPosZ;
        if (ribbon) {
            wr.pos(rx, ry + 0.03, rz).color(r, g, b, alpha).endVertex();
            wr.pos(rx, ry + top, rz).color(r, g, b, alpha * 0.15f).endVertex();
        } else {
            wr.pos(rx, ry + 0.05, rz).color(r, g, b, alpha).endVertex();
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        int steps = 32;
        float width = Math.min(maxWidth, maxHeight * 2.4f);
        float shift = (Minecraft.getSystemTime() % 2000L) / 2000f * (float) Math.PI * 2f;
        float[] xy = new float[steps * 12];
        int[] colors = new int[steps * 6];
        int v = 0;
        for (int i = 0; i < steps; i++) {
            float[] a = sample(i / (float) steps, centerX, centerY, width, maxHeight, shift);
            float[] b = sample((i + 1) / (float) steps, centerX, centerY, width, maxHeight, shift);
            float ta = 1f - i / (float) steps, tb = 1f - (i + 1) / (float) steps;
            int ca = color.get(i * 0.02f), cb = color.get((i + 1) * 0.02f);
            float h = maxHeight * 0.32f;
            float[] quad = { a[0], a[1], b[0], b[1], b[0], b[1] - h, a[0], a[1], b[0], b[1] - h, a[0], a[1] - h };
            int[] shade = { RenderUtil.withAlpha(ca & 0xFFFFFF, ta), RenderUtil.withAlpha(cb & 0xFFFFFF, tb), RenderUtil.withAlpha(cb & 0xFFFFFF, tb * 0.1f),
                    RenderUtil.withAlpha(ca & 0xFFFFFF, ta), RenderUtil.withAlpha(cb & 0xFFFFFF, tb * 0.1f), RenderUtil.withAlpha(ca & 0xFFFFFF, ta * 0.1f) };
            for (int k = 0; k < 6; k++) {
                xy[v * 2] = quad[k * 2];
                xy[v * 2 + 1] = quad[k * 2 + 1];
                colors[v] = shade[k];
                v++;
            }
        }
        RenderUtil.triangles(xy, colors, v);
    }

    private static float[] sample(float t, float centerX, float centerY, float width, float height, float shift) {
        float x = centerX + width * (0.5f - t);
        float y = centerY + height * 0.3f + (float) Math.sin(t * Math.PI * 2.2 + shift) * height * 0.12f;
        return new float[] { x, y };
    }
}
