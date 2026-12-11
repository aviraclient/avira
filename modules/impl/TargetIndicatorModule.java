package avira.modules.impl;

import org.lwjgl.opengl.GL11;

import avira.modules.Combat;
import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLivingBase;

public class TargetIndicatorModule extends Module {

    private static final int SEGMENTS = 56;

    private final ModeSetting style = mode("Style", "Halo", "Ring", "Orbit");
    private final ColorSetting color = color("Color", Theme.ACCENT);
    private final NumberSetting speed = number("Speed", 0.2f, 3f, 0.1f, 1f, "x");
    private final NumberSetting forgetAfter = number("Forget target after", 2f, 15f, 1f, 5f, " s");

    public TargetIndicatorModule() {
        super("Target Indicator", "A glowing ring moves up and down the player you're fighting.", false);
    }

    @Override
    public void onRender3D(float partialTicks) {
        EntityLivingBase target = Combat.target((long) (forgetAfter.get() * 1000f));
        if (target == null || target == mc.thePlayer || target.isInvisible()) {
            return;
        }
        RenderManager rm = mc.getRenderManager();
        double x = target.lastTickPosX + (target.posX - target.lastTickPosX) * partialTicks - rm.viewerPosX;
        double y = target.lastTickPosY + (target.posY - target.lastTickPosY) * partialTicks - rm.viewerPosY;
        double z = target.lastTickPosZ + (target.posZ - target.lastTickPosZ) * partialTicks - rm.viewerPosZ;
        float t = Minecraft.getSystemTime() * speed.get() / 1000f;
        float height = target.height;
        float radius = target.width * 0.85f;
        float hurt = target.hurtTime > 0 ? target.hurtTime / 10f : 0f;

        GlStateManager.pushMatrix();
        mc.entityRenderer.disableLightmap();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        GlStateManager.depthMask(false);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        if (style.is("Orbit")) {
            for (int k = 0; k < 3; k++) {
                float phase = t * 2.2f + k * (float) (Math.PI * 2.0 / 3.0);
                double oy = y + height * (0.5f + 0.35f * (float) Math.sin(t * 1.3f + k));
                orb(x + Math.cos(phase) * radius, oy, z + Math.sin(phase) * radius, 0.13f + hurt * 0.05f, k / 3f);
            }
        } else {
            float bob = (float) (Math.sin(t * 2.0) * 0.5 + 0.5);
            double ringY = y + bob * height;
            float ribbon = style.is("Halo") ? 0.45f : 0.06f;
            float trail = bob > 0.5f ? -ribbon : ribbon;
            if (Math.cos(t * 2.0) < 0) {
                trail = -trail;
            }
            ring(x, ringY, z, radius * (1f + hurt * 0.15f), trail, style.is("Halo"));
        }
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.depthMask(true);
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        mc.entityRenderer.enableLightmap();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    private void ring(double x, double y, double z, float radius, float trail, boolean halo) {
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i <= SEGMENTS; i++) {
            double angle = Math.PI * 2.0 * i / SEGMENTS;
            double cx = x + Math.cos(angle) * radius;
            double cz = z + Math.sin(angle) * radius;
            int c = color.get(i / (float) SEGMENTS);
            vertex(wr, cx, y, cz, c, halo ? 0.85f : 0.9f);
            vertex(wr, cx, y + trail, cz, c, 0f);
        }
        Tessellator.getInstance().draw();
        if (!halo) {
            wr.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i <= SEGMENTS; i++) {
                double angle = Math.PI * 2.0 * i / SEGMENTS;
                double cx = x + Math.cos(angle) * radius;
                double cz = z + Math.sin(angle) * radius;
                int c = color.get(i / (float) SEGMENTS);
                vertex(wr, cx, y, cz, c, 0.9f);
                vertex(wr, cx, y - trail, cz, c, 0f);
            }
            Tessellator.getInstance().draw();
        }
    }

    private void orb(double x, double y, double z, float size, float offset) {
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        RenderManager rm = mc.getRenderManager();
        double yaw = Math.toRadians(-rm.playerViewY);
        double pitch = Math.toRadians(rm.playerViewX);
        double rx = Math.cos(yaw), rz = -Math.sin(yaw);
        double ux = Math.sin(yaw) * Math.sin(pitch), uy = Math.cos(pitch), uz = Math.cos(yaw) * Math.sin(pitch);
        int c = color.get(offset);
        wr.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        vertex(wr, x, y, z, c, 0.95f);
        for (int i = 0; i <= 16; i++) {
            double a = Math.PI * 2.0 * i / 16;
            double cos = Math.cos(a) * size, sin = Math.sin(a) * size;
            vertex(wr, x + rx * cos + ux * sin, y + uy * sin, z + rz * cos + uz * sin, c, 0f);
        }
        Tessellator.getInstance().draw();
    }

    private static void vertex(WorldRenderer wr, double x, double y, double z, int color, float alpha) {
        wr.pos(x, y, z).color((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, alpha).endVertex();
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.named("my_location"), centerX, centerY, maxHeight, color.get());
    }
}
