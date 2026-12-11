package avira.modules.impl;

import avira.modules.Module;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.ModeSetting;
import avira.ui.Theme;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts;
import avira.ui.font.Fonts.Face;
import avira.ui.render.RenderUtil;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

public class BowChargeModule extends Module {

    private final ModeSetting style = mode("Style", "Ring", "Bar");
    private final ColorSetting color = color("Color", Theme.ACCENT);
    private final ColorSetting fullColor = color("Fully drawn color", Theme.GOOD);
    private final BooleanSetting percent = bool("Show percent", false);

    public BowChargeModule() {
        super("Bow Charge", "Shows how far your bow is drawn.", false);
    }

    private static float charge(int ticks) {
        float f = ticks / 20f;
        f = (f * f + f * 2f) / 3f;
        return Math.min(1f, f);
    }

    @Override
    public void onRender2D(int width, int height, float partialTicks) {
        if (mc.thePlayer == null || mc.currentScreen != null) {
            return;
        }
        ItemStack using = mc.thePlayer.getItemInUse();
        if (using == null || using.getItem() != Items.bow) {
            return;
        }
        draw(width / 2f, height / 2f, charge(mc.thePlayer.getItemInUseDuration()), 1f);
    }

    private void draw(float cx, float cy, float charge, float k) {
        int c = charge >= 1f ? fullColor.get() : color.get();
        if (style.is("Ring")) {
            float radius = 9f * k;
            int segments = 40;
            float[] points = new float[(segments + 1) * 2];
            int filled = Math.max(1, Math.round(segments * charge));
            for (int i = 0; i <= filled; i++) {
                double angle = -Math.PI / 2.0 + Math.PI * 2.0 * i / segments;
                points[i * 2] = cx + radius * (float) Math.cos(angle);
                points[i * 2 + 1] = cy + radius * (float) Math.sin(angle);
            }
            RenderUtil.ring(cx, cy, radius, Math.max(1f, 1.5f * k * RenderUtil.scaleFactor() / 2f), 0x40FFFFFF);
            RenderUtil.polyline(points, (filled + 1) * 2, false, Math.max(1.5f, 2.5f * k * RenderUtil.scaleFactor() / 2f), c, true);
        } else {
            float w = 24f * k;
            float y = cy + 9f * k;
            RenderUtil.roundedRect(cx - w / 2f, y, w, 2f * k, k, 0x40FFFFFF);
            RenderUtil.roundedRect(cx - w / 2f, y, Math.max(2f * k, w * charge), 2f * k, k, c);
        }
        if (percent.get()) {
            Fonts.get(Face.SEMIBOLD, 6f * k, RenderUtil.scaleFactor()).draw(Math.round(charge * 100f) + "%", cx, cy + (style.is("Ring") ? 16f : 17f) * k,
                    c, 0f, Align.CENTER);
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        float k = maxHeight / 34f;
        RenderUtil.rect(centerX - 0.5f * k, centerY - 4f * k, centerX + 0.5f * k, centerY + 4f * k, 0xCCFFFFFF);
        RenderUtil.rect(centerX - 4f * k, centerY - 0.5f * k, centerX + 4f * k, centerY + 0.5f * k, 0xCCFFFFFF);
        draw(centerX, centerY, 0.7f, k);
    }
}
