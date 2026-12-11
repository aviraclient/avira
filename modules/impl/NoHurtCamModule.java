package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;

public class NoHurtCamModule extends Module {

    private final NumberSetting shake = number("Shake", 0f, 100f, 5f, 0f, "%");

    public NoHurtCamModule() {
        super("No Hurt Cam", "Stops the screen shaking when you get hit.", false);
    }

    public float strength() {
        return shake.get() / 100f;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.HURT_CAM, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
