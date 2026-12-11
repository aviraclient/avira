package avira.modules.impl;

import org.lwjgl.opengl.GL11;

import avira.modules.Module;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.ui.render.RenderUtil;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.AxisAlignedBB;

public class BlockOverlayModule extends Module {

    private final ColorSetting color = color("Color", 0xFFFFFFFF);
    private final NumberSetting outlineOpacity = number("Outline opacity", 10f, 100f, 5f, 60f, "%");
    private final NumberSetting width = number("Outline width", 1f, 6f, 0.5f, 2f, " px");
    private final BooleanSetting fill = bool("Fill", false);
    private final NumberSetting fillOpacity = number("Fill opacity", 5f, 80f, 5f, 20f, "%").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return fill.get();
        }
    });

    public BlockOverlayModule() {
        super("Block Overlay", "Customize the outline of the block you look at.", false);
    }

    public void applyOutlineStyle() {
        setColor(outlineOpacity.get() / 100f);
        GL11.glLineWidth(width.get());
    }

    public void fill(AxisAlignedBB box) {
        if (!fill.get()) {
            return;
        }
        setColor(fillOpacity.get() / 100f);
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        double x0 = box.minX, y0 = box.minY, z0 = box.minZ, x1 = box.maxX, y1 = box.maxY, z1 = box.maxZ;
        quad(wr, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        quad(wr, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(wr, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        quad(wr, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(wr, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        quad(wr, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        tessellator.draw();
        applyOutlineStyle();
    }

    private void setColor(float alpha) {
        int c = color.get();
        GlStateManager.color((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, alpha);
    }

    private static void quad(WorldRenderer wr, double... xyz) {
        for (int i = 0; i < 12; i += 3) {
            wr.pos(xyz[i], xyz[i + 1], xyz[i + 2]).endVertex();
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        float s = Math.min(maxHeight * 0.55f, 30f * maxHeight / 50f);
        float d = s * 0.35f;
        float x = centerX - (s + d) / 2f, y = centerY - (s - d) / 2f;
        int line = RenderUtil.withAlpha(color.get(), Math.max(0.35f, outlineOpacity.get() / 100f));
        if (fill.get()) {
            RenderUtil.rect(x, y, x + s, y + s, RenderUtil.withAlpha(color.get(), fillOpacity.get() / 100f));
        }
        float lineWidth = Math.max(1f, width.get() * RenderUtil.scaleFactor() / 2f);
        RenderUtil.polyline(new float[] { x, y, x + s, y, x + s, y + s, x, y + s }, 8, true, lineWidth, line, true);
        RenderUtil.polyline(new float[] { x + d, y - d, x + s + d, y - d, x + s + d, y + s - d }, 6, false, lineWidth, line, true);
        RenderUtil.polyline(new float[] { x, y, x + d, y - d }, 4, false, lineWidth, line, false);
        RenderUtil.polyline(new float[] { x + s, y, x + s + d, y - d }, 4, false, lineWidth, line, false);
        RenderUtil.polyline(new float[] { x + s, y + s, x + s + d, y + s - d }, 4, false, lineWidth, line, false);
    }
}
