package avira.modules.impl;

import avira.modules.KeyActivation;
import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;

public class ZoomModule extends Module {

    private static final float MIN_FACTOR = 1.5f;
    private static final float MAX_FACTOR = 40f;

    private final ModeSetting activation = mode("Activation", "Hold", "Toggle");
    private final NumberSetting amount = number("Zoom", 2f, 10f, 0.5f, 4f, "x");
    private final BooleanSetting smooth = bool("Smooth zoom", true);
    private final BooleanSetting scroll = bool("Scroll to zoom", true);
    private final BooleanSetting lowerSensitivity = bool("Lower sensitivity", true);
    private final BooleanSetting cinematic = bool("Cinematic camera", false);

    private final KeyActivation key = new KeyActivation();
    private boolean active;
    private boolean setSmoothCamera;
    private float scrollFactor = 1f;
    private float factor = 1f;
    private long lastFrame;

    public ZoomModule() {
        super("Zoom", "Zoom in with C, scroll to zoom further.", true);
    }

    public float apply(float fov) {
        boolean wanted = key.isActive(mc.gameSettings.ofKeyBindZoom, activation.is("Toggle"));
        if (wanted != active) {
            active = wanted;
            scrollFactor = 1f;
            updateCinematic();
        }
        long now = System.nanoTime();
        float delta = lastFrame == 0L ? 0f : Math.min(0.1f, (now - lastFrame) / 1.0E9f);
        lastFrame = now;
        float target = active ? Math.max(MIN_FACTOR, Math.min(MAX_FACTOR, amount.get() * scrollFactor)) : 1f;
        factor = smooth.get() ? factor + (target - factor) * Math.min(1f, delta * 12f) : target;
        if (Math.abs(factor - target) < 0.001f) {
            factor = target;
        }
        return fov / factor;
    }

    private void updateCinematic() {
        if (active && cinematic.get() && !mc.gameSettings.smoothCamera) {
            mc.gameSettings.smoothCamera = true;
            setSmoothCamera = true;
        } else if (!active && setSmoothCamera) {
            mc.gameSettings.smoothCamera = false;
            setSmoothCamera = false;
        }
    }

    public boolean onScroll(int wheel) {
        if (!active || !scroll.get()) {
            return false;
        }
        float total = amount.get() * scrollFactor * (wheel > 0 ? 1.25f : 0.8f);
        scrollFactor = Math.max(MIN_FACTOR, Math.min(MAX_FACTOR, total)) / amount.get();
        return true;
    }

    public float sensitivityFactor() {
        return lowerSensitivity.get() && factor > 1f ? 1f / factor : 1f;
    }

    @Override
    protected void onDisable() {
        active = false;
        key.reset();
        factor = 1f;
        updateCinematic();
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.ZOOM, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
