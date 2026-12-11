package avira.ui.render;

import org.lwjgl.opengl.GL11;

import avira.ClientSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.src.Config;

public final class HudCache {

    private static final long[] INTERVALS = { 1000000000L / 144L, 1000000000L / 60L, 0L };

    private static Framebuffer buffer;
    private static long lastDraw;
    private static boolean valid;
    private static boolean drawing;
    private static boolean active;
    private static int previous;

    private HudCache() {
    }

    private static boolean usable() {
        long interval = INTERVALS[ClientSettings.get().hudRefresh.getIndex()];
        return interval > 0L && OpenGlHelper.isFramebufferEnabled() && !Config.isShaders();
    }

    public static boolean begin() {
        Minecraft mc = Minecraft.getMinecraft();
        active = usable();
        if (!active) {
            valid = false;
            return true;
        }
        if (buffer == null) {
            buffer = new Framebuffer(mc.displayWidth, mc.displayHeight, true);
            buffer.setFramebufferColor(0f, 0f, 0f, 0f);
            valid = false;
        } else if (buffer.framebufferWidth != mc.displayWidth || buffer.framebufferHeight != mc.displayHeight) {
            buffer.createBindFramebuffer(mc.displayWidth, mc.displayHeight);
            buffer.setFramebufferColor(0f, 0f, 0f, 0f);
            valid = false;
        }
        long now = System.nanoTime();
        if (valid && now - lastDraw < INTERVALS[ClientSettings.get().hudRefresh.getIndex()]) {
            return false;
        }
        lastDraw = now;
        valid = true;
        drawing = true;
        previous = GL11.glGetInteger(0x8CA6);
        buffer.framebufferClear();
        buffer.bindFramebuffer(true);
        GlStateManager.setAlphaAccumulation(true);
        return true;
    }

    public static void end(float screenWidth, float screenHeight) {
        if (!active) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (drawing) {
            drawing = false;
            GlStateManager.setAlphaAccumulation(false);
            OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, previous);
            GlStateManager.viewport(0, 0, mc.displayWidth, mc.displayHeight);
        }
        boolean depth = GlStateManager.isDepthEnabled();
        GlStateManager.disableDepth();
        GlStateManager.enableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(1, 771, 1, 771);
        GlStateManager.color(1f, 1f, 1f, 1f);
        buffer.bindFramebufferTexture();
        float u = buffer.framebufferWidth / (float) buffer.framebufferTextureWidth;
        float v = buffer.framebufferHeight / (float) buffer.framebufferTextureHeight;
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        wr.pos(0.0, screenHeight, 0.0).tex(0.0, 0.0).endVertex();
        wr.pos(screenWidth, screenHeight, 0.0).tex(u, 0.0).endVertex();
        wr.pos(screenWidth, 0.0, 0.0).tex(u, v).endVertex();
        wr.pos(0.0, 0.0, 0.0).tex(0.0, v).endVertex();
        Tessellator.getInstance().draw();
        buffer.unbindFramebufferTexture();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        if (depth) {
            GlStateManager.enableDepth();
        }
    }

    public static void invalidate() {
        valid = false;
    }
}
