package avira.modules.impl;

import avira.modules.Module;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;

public class FullbrightModule extends Module {

    private final NumberSetting strength = number("Strength", 200f, 1500f, 100f, 1000f, "%");
    private float previousGamma = 1f;

    public FullbrightModule() {
        super("Fullbright", "Lets you see clearly in caves and at night.", false);
    }

    @Override
    protected void onEnable() {
        previousGamma = Math.min(1f, mc.gameSettings.gammaSetting);
    }

    @Override
    public void onTick() {
        mc.gameSettings.gammaSetting = strength.get() / 100f;
    }

    @Override
    protected void onDisable() {
        mc.gameSettings.gammaSetting = previousGamma;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        float size = Math.min(maxHeight * 0.6f, 26f * maxHeight / 50f);
        RenderUtil.glow(centerX, centerY - size * 0.15f, size * 1.4f, 0x59FFD166);
        Icons.draw(Icons.FULLBRIGHT, centerX, centerY - size * 0.15f, size, Theme.WHITE);
        float barWidth = size * 1.4f;
        RenderUtil.roundedRect(centerX - barWidth / 2f, centerY + size * 0.55f, barWidth, size * 0.1f, size * 0.05f, Theme.WARN);
    }
}
