package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;

public class DamageTintModule extends Module {

    private final ModeSetting style = mode("Style", "Edges", "Full screen");
    private final ColorSetting color = color("Color", 0xFFFF2B3B);
    private final NumberSetting intensity = number("Intensity", 10f, 100f, 5f, 45f, "%");

    public DamageTintModule() {
        super("Damage Tint", "Flashes the screen red when you take a hit.", false);
    }

    @Override
    public void onRender2D(int width, int height, float partialTicks) {
        if (mc.thePlayer == null || mc.thePlayer.hurtTime <= 0 || mc.thePlayer.maxHurtTime <= 0) {
            return;
        }
        float strength = Math.max(0f, (mc.thePlayer.hurtTime - partialTicks) / mc.thePlayer.maxHurtTime) * intensity.get() / 100f;
        int c = color.get();
        int solid = RenderUtil.withAlpha(c, strength);
        if (style.is("Full screen")) {
            RenderUtil.rect(0, 0, width, height, RenderUtil.withAlpha(c, strength * 0.5f));
            return;
        }
        int clear = c & 0xFFFFFF;
        float depth = Math.min(width, height) * 0.2f;
        RenderUtil.gradientV(0, 0, width, depth, solid, clear);
        RenderUtil.gradientV(0, height - depth, width, height, clear, solid);
        RenderUtil.gradientH(0, 0, depth, height, solid, clear);
        RenderUtil.gradientH(width - depth, 0, width, height, clear, solid);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.DAMAGE_TINT, centerX, centerY, maxHeight, color.get());
    }
}
