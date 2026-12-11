package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;

public class HitColorModule extends Module {

    private final ColorSetting color = color("Color", 0xFFFF0000);
    private final NumberSetting opacity = number("Opacity", 0f, 100f, 5f, 30f, "%");

    public HitColorModule() {
        super("Hit Color", "Changes the color players flash when hit.", false);
    }

    public float[] color() {
        int c = color.get();
        return new float[] { (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, opacity.get() / 100f };
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.HIT_COLOR, centerX, centerY, maxHeight, RenderUtil.withAlpha(color.get(), 0.4f + 0.6f * opacity.get() / 100f));
    }
}
