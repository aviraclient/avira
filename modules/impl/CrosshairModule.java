package avira.modules.impl;

import avira.modules.Module;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.ui.render.RenderUtil;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;

public class CrosshairModule extends Module {

    private final ModeSetting style = mode("Style", "Cross", "Dot", "Circle", "Square");
    private final ColorSetting color = color("Color", 0xFFFFFFFF);
    private final NumberSetting size = number("Size", 1f, 10f, 0.5f, 4f, " px");
    private final NumberSetting gap = number("Gap", 0f, 6f, 0.5f, 1.5f, " px").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return style.is("Cross");
        }
    });
    private final NumberSetting thickness = number("Thickness", 0.5f, 3f, 0.5f, 1f, " px").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return !style.is("Dot");
        }
    });
    private final BooleanSetting outline = bool("Outline", true);
    private final BooleanSetting centerDot = bool("Center dot", false).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return !style.is("Dot");
        }
    });

    public CrosshairModule() {
        super("Crosshair", "Design your own crosshair.", false);
    }

    public void draw(int screenWidth, int screenHeight) {
        draw(screenWidth / 2f, screenHeight / 2f, 1f);
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
        mc.getTextureManager().bindTexture(Gui.icons);
    }

    private void draw(float cx, float cy, float k) {
        float s = size.get() * k;
        float t = thickness.get() * k;
        int c = color.get();
        float o = outline.get() ? 0.5f * k : 0f;
        int shadow = RenderUtil.withAlpha(0x000000, 0.7f);
        if (style.is("Cross")) {
            float g = gap.get() * k;
            bar(cx - t / 2f, cy - g - s, cx + t / 2f, cy - g, c, o, shadow);
            bar(cx - t / 2f, cy + g, cx + t / 2f, cy + g + s, c, o, shadow);
            bar(cx - g - s, cy - t / 2f, cx - g, cy + t / 2f, c, o, shadow);
            bar(cx + g, cy - t / 2f, cx + g + s, cy + t / 2f, c, o, shadow);
        } else if (style.is("Dot")) {
            if (o > 0f) {
                RenderUtil.circle(cx, cy, s / 2f + o, shadow);
            }
            RenderUtil.circle(cx, cy, s / 2f, c);
        } else if (style.is("Circle")) {
            float px = k * RenderUtil.scaleFactor();
            if (o > 0f) {
                RenderUtil.ring(cx, cy, s, (t + o * 2f) * RenderUtil.scaleFactor(), shadow);
            }
            RenderUtil.ring(cx, cy, s, Math.max(1f, thickness.get() * px), c);
        } else {
            bar(cx - s, cy - s, cx + s, cy - s + t, c, o, shadow);
            bar(cx - s, cy + s - t, cx + s, cy + s, c, o, shadow);
            bar(cx - s, cy - s + t, cx - s + t, cy + s - t, c, o, shadow);
            bar(cx + s - t, cy - s + t, cx + s, cy + s - t, c, o, shadow);
        }
        if (centerDot.get() && !style.is("Dot")) {
            bar(cx - t / 2f, cy - t / 2f, cx + t / 2f, cy + t / 2f, c, o, shadow);
        }
    }

    private static void bar(float x1, float y1, float x2, float y2, int color, float outline, int shadow) {
        if (outline > 0f) {
            RenderUtil.rect(x1 - outline, y1 - outline, x2 + outline, y2 + outline, shadow);
        }
        RenderUtil.rect(x1, y1, x2, y2, color);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        RenderUtil.roundedRect(centerX - maxHeight * 0.45f, centerY - maxHeight * 0.45f, maxHeight * 0.9f, maxHeight * 0.9f,
                maxHeight * 0.08f, 0x4D5A7A9C);
        draw(centerX, centerY, maxHeight / 26f);
    }
}
