package avira.modules.impl;

import org.lwjgl.opengl.GL11;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

public class ChunkBordersModule extends Module {

    private final ColorSetting color = color("Color", Theme.ACCENT);
    private final BooleanSetting grid = bool("Grid on chunk walls", true);
    private final BooleanSetting neighbours = bool("Neighbour chunk corners", true);

    public ChunkBordersModule() {
        super("Chunk Borders", "Outlines the chunk you're standing in.", false);
    }

    @Override
    public void onRender3D(float partialTicks) {
        if (mc.thePlayer == null) {
            return;
        }
        RenderManager rm = mc.getRenderManager();
        double ox = -rm.viewerPosX, oy = -rm.viewerPosY, oz = -rm.viewerPosZ;
        int cx = (int) Math.floor(mc.thePlayer.posX) >> 4 << 4;
        int cz = (int) Math.floor(mc.thePlayer.posZ) >> 4 << 4;
        int c = color.get();
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
        double low = Math.max(0, Math.floor(mc.thePlayer.posY) - 24);
        double high = Math.min(256, Math.floor(mc.thePlayer.posY) + 24);

        GlStateManager.pushMatrix();
        mc.entityRenderer.disableLightmap();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(false);
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();

        GL11.glLineWidth(1f);
        wr.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        if (neighbours.get()) {
            for (int dx = -16; dx <= 32; dx += 16) {
                for (int dz = -16; dz <= 32; dz += 16) {
                    boolean own = dx >= 0 && dx <= 16 && dz >= 0 && dz <= 16;
                    if (!own) {
                        line(wr, cx + dx + ox, 0 + oy, cz + dz + oz, cx + dx + ox, 256 + oy, cz + dz + oz, r, g, b, 0.25f);
                    }
                }
            }
        }
        if (grid.get()) {
            for (int i = 2; i < 16; i += 2) {
                line(wr, cx + i + ox, low + oy, cz + oz, cx + i + ox, high + oy, cz + oz, r, g, b, 0.3f);
                line(wr, cx + i + ox, low + oy, cz + 16 + oz, cx + i + ox, high + oy, cz + 16 + oz, r, g, b, 0.3f);
                line(wr, cx + ox, low + oy, cz + i + oz, cx + ox, high + oy, cz + i + oz, r, g, b, 0.3f);
                line(wr, cx + 16 + ox, low + oy, cz + i + oz, cx + 16 + ox, high + oy, cz + i + oz, r, g, b, 0.3f);
            }
            for (double y = Math.ceil(low / 2) * 2; y <= high; y += 2) {
                float a = y % 16 == 0 ? 0.6f : 0.3f;
                line(wr, cx + ox, y + oy, cz + oz, cx + 16 + ox, y + oy, cz + oz, r, g, b, a);
                line(wr, cx + ox, y + oy, cz + 16 + oz, cx + 16 + ox, y + oy, cz + 16 + oz, r, g, b, a);
                line(wr, cx + ox, y + oy, cz + oz, cx + ox, y + oy, cz + 16 + oz, r, g, b, a);
                line(wr, cx + 16 + ox, y + oy, cz + oz, cx + 16 + ox, y + oy, cz + 16 + oz, r, g, b, a);
            }
        }
        Tessellator.getInstance().draw();

        GL11.glLineWidth(2.5f);
        wr.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        for (int dx = 0; dx <= 16; dx += 16) {
            for (int dz = 0; dz <= 16; dz += 16) {
                line(wr, cx + dx + ox, 0 + oy, cz + dz + oz, cx + dx + ox, 256 + oy, cz + dz + oz, r, g, b, 0.9f);
            }
        }
        Tessellator.getInstance().draw();
        GL11.glLineWidth(1f);

        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        mc.entityRenderer.enableLightmap();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    private static void line(WorldRenderer wr, double x1, double y1, double z1, double x2, double y2, double z2, float r, float g, float b, float a) {
        wr.pos(x1, y1, z1).color(r, g, b, a).endVertex();
        wr.pos(x2, y2, z2).color(r, g, b, a).endVertex();
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.named("layers"), centerX, centerY, maxHeight, color.get());
    }
}
