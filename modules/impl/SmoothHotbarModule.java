package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;

public class SmoothHotbarModule extends Module {

    private final NumberSetting speed = number("Speed", 5f, 40f, 1f, 18f, "");

    private float position = -1f;
    private long lastFrame;

    public SmoothHotbarModule() {
        super("Smooth Hotbar", "The hotbar highlight slides between slots.", false);
    }

    public int offset(int slot) {
        long now = System.nanoTime();
        float dt = lastFrame == 0L ? 0f : Math.min(0.1f, (now - lastFrame) / 1.0e9f);
        lastFrame = now;
        if (position < 0f) {
            position = slot;
        }
        position += (slot - position) * Math.min(1f, dt * speed.get());
        if (Math.abs(slot - position) < 0.01f) {
            position = slot;
        }
        return Math.round(position * 20f);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.SMOOTH_HOTBAR, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
