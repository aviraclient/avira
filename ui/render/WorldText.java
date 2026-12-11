package avira.ui.render;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

public final class WorldText {

    private WorldText() {
    }

    public static void draw(String[] lines, int[] colors, double x, double y, double z, float scale, boolean throughWalls) {
        Minecraft mc = Minecraft.getMinecraft();
        RenderManager rm = mc.getRenderManager();
        FontRenderer fr = mc.fontRendererObj;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GL11.glNormal3f(0f, 1f, 0f);
        GlStateManager.rotate(-rm.playerViewY, 0f, 1f, 0f);
        GlStateManager.rotate(rm.playerViewX * (mc.gameSettings.thirdPersonView == 2 ? -1f : 1f), 1f, 0f, 0f);
        float s = 0.0267f * scale;
        GlStateManager.scale(-s, -s, s);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        if (throughWalls) {
            GlStateManager.disableDepth();
        }
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        int widest = 0;
        for (String line : lines) {
            widest = Math.max(widest, fr.getStringWidth(line));
        }
        int half = widest / 2;
        int height = lines.length * 10 - 1;
        GlStateManager.disableTexture2D();
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        wr.pos(-half - 2, -2, 0).color(0f, 0f, 0f, 0.35f).endVertex();
        wr.pos(-half - 2, height + 1, 0).color(0f, 0f, 0f, 0.35f).endVertex();
        wr.pos(half + 2, height + 1, 0).color(0f, 0f, 0f, 0.35f).endVertex();
        wr.pos(half + 2, -2, 0).color(0f, 0f, 0f, 0.35f).endVertex();
        Tessellator.getInstance().draw();
        GlStateManager.enableTexture2D();
        for (int i = 0; i < lines.length; i++) {
            fr.drawString(lines[i], -fr.getStringWidth(lines[i]) / 2, i * 10, colors[Math.min(i, colors.length - 1)], true);
        }
        if (throughWalls) {
            GlStateManager.enableDepth();
        }
        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }
}
