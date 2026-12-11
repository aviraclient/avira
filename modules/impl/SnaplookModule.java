package avira.modules.impl;

import avira.modules.KeyActivation;
import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.ModeSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;

public class SnaplookModule extends Module {

    private final ModeSetting activation = mode("Activation", "Hold", "Toggle");
    private final ModeSetting perspective = mode("Camera", "Front", "Behind");

    private final KeyActivation key = new KeyActivation();
    private boolean active;
    private int previousView;

    public SnaplookModule() {
        super("Snaplook", "Hold V to look behind you in third person.", false);
    }

    @Override
    public void onTick() {
        boolean wanted = mc.thePlayer != null && key.isActive(mc.gameSettings.keyBindSnaplook, activation.is("Toggle"));
        if (wanted == active) {
            return;
        }
        active = wanted;
        if (active) {
            previousView = mc.gameSettings.thirdPersonView;
            mc.gameSettings.thirdPersonView = perspective.is("Front") ? 2 : 1;
        } else {
            mc.gameSettings.thirdPersonView = previousView;
        }
    }

    @Override
    protected void onDisable() {
        if (active) {
            mc.gameSettings.thirdPersonView = previousView;
        }
        active = false;
        key.reset();
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.SNAPLOOK, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
