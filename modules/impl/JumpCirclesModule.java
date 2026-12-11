package avira.modules.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import avira.modules.Module;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;

public class JumpCirclesModule extends Module {

    private static final int SEGMENTS = 48;
    private static final int MAX_CIRCLES = 48;

    private final ModeSetting trigger = mode("Show on", "Jump", "Land", "Both");
    private final ModeSetting style = mode("Style", "Ring", "Filled", "Glow");
    private final ColorSetting color = color("Color", Theme.ACCENT);
    private final NumberSetting size = number("Size", 0.5f, 3f, 0.1f, 1.4f, " blocks");
    private final NumberSetting duration = number("Duration", 0.3f, 2f, 0.1f, 0.8f, "s");
    private final BooleanSetting others = bool("Other players", false);

    private final List<double[]> circles = new ArrayList<double[]>();
    private final Map<Integer, Boolean> grounded = new HashMap<Integer, Boolean>();

    public JumpCirclesModule() {
        super("Jump Circles", "A ring spreads out under you when you jump or land.", false);
    }

    @Override
    protected void onDisable() {
        circles.clear();
        grounded.clear();
    }

    @Override
    public void onTick() {
        if (mc.theWorld == null || mc.thePlayer == null) {
            circles.clear();
            grounded.clear();
            return;
        }
        if (grounded.size() > 256) {
            grounded.clear();
        }
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            if (player != mc.thePlayer && (!others.get() || player.isInvisible())) {
                continue;
            }
            Boolean was = grounded.put(player.getEntityId(), player.onGround);
            if (was == null || player.capabilities.isFlying || player.ridingEntity != null) {
                continue;
            }
            boolean rising = player == mc.thePlayer ? player.motionY > 0.2 : player.posY - player.prevPosY > 0.05;
            if (was && !player.onGround && rising && !trigger.is("Land")) {
                spawn(player);
            } else if (!was && player.onGround && !trigger.is("Jump")) {
                spawn(player);
            }
        }
    }

    private void spawn(EntityPlayer player) {
        if (circles.size() >= MAX_CIRCLES) {
            circles.remove(0);
        }
        circles.add(new double[] { player.posX, player.onGround ? player.posY : Math.floor(player.posY + 0.01), player.posZ, Minecraft.getSystemTime() });
    }

    @Override
    public void onRender3D(float partialTicks) {
        if (circles.isEmpty()) {
            return;
        }
        RenderManager rm = mc.getRenderManager();
        long now = Minecraft.getSystemTime();
        float life = duration.get() * 1000f;
        boolean glow = style.is("Glow");
        GlStateManager.pushMatrix();
        mc.entityRenderer.disableLightmap();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, glow ? 1 : 771, 1, 0);
        GlStateManager.depthMask(false);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        Iterator<double[]> it = circles.iterator();
        while (it.hasNext()) {
            double[] c = it.next();
            float t = (now - (long) c[3]) / life;
            if (t >= 1f) {
                it.remove();
                continue;
            }
            float grow = 1f - (1f - t) * (1f - t) * (1f - t);
            float radius = size.get() * (0.12f + 0.88f * grow);
            float alpha = (1f - t) * (1f - t);
            draw(c[0] - rm.viewerPosX, c[1] + 0.015 - rm.viewerPosY, c[2] - rm.viewerPosZ, radius, alpha);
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

    private void draw(double x, double y, double z, float radius, float alpha) {
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        float inner = style.is("Ring") ? radius * 0.84f : style.is("Glow") ? radius * 0.45f : 0f;
        float innerAlpha = style.is("Ring") ? alpha * 0.9f : style.is("Glow") ? 0f : alpha * 0.18f;
        wr.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i <= SEGMENTS; i++) {
            double angle = Math.PI * 2.0 * i / SEGMENTS;
            float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
            int c = color.get(i / (float) SEGMENTS);
            vertex(wr, x + cos * inner, y, z + sin * inner, c, innerAlpha);
            vertex(wr, x + cos * radius, y, z + sin * radius, c, alpha);
        }
        Tessellator.getInstance().draw();
        if (!style.is("Ring")) {
            wr.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
            float outer = radius * (style.is("Glow") ? 1.25f : 1.06f);
            for (int i = 0; i <= SEGMENTS; i++) {
                double angle = Math.PI * 2.0 * i / SEGMENTS;
                float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
                int c = color.get(i / (float) SEGMENTS);
                vertex(wr, x + cos * radius, y, z + sin * radius, c, alpha);
                vertex(wr, x + cos * outer, y, z + sin * outer, c, 0f);
            }
            Tessellator.getInstance().draw();
        }
    }

    private static void vertex(WorldRenderer wr, double x, double y, double z, int color, float alpha) {
        wr.pos(x, y, z).color((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, alpha).endVertex();
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        float t = (Minecraft.getSystemTime() % 1400L) / 1400f;
        float radius = maxHeight * 0.55f;
        GlStateManager.pushMatrix();
        GlStateManager.translate(centerX, centerY + maxHeight * 0.12f, 0f);
        GlStateManager.scale(1f, 0.38f, 1f);
        for (int k = 0; k < 2; k++) {
            float p = (t + k * 0.5f) % 1f;
            float grow = 1f - (1f - p) * (1f - p) * (1f - p);
            float alpha = (1f - p) * (1f - p);
            RenderUtil.ring(0f, 0f, radius * (0.15f + 0.85f * grow), 3f, RenderUtil.withAlpha(color.get() & 0xFFFFFF, alpha));
        }
        GlStateManager.popMatrix();
    }
}
