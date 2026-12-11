package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;

public class HitFixModule extends Module {

    private final BooleanSetting missDelay = bool("Remove miss delay", true);
    private final BooleanSetting mouseDelay = bool("Mouse delay fix", true);

    public HitFixModule() {
        super("Hit Fix", "Fixes 1.8 bugs that make hits not register.", true);
    }

    public int missDelay(int vanilla) {
        return missDelay.get() ? 0 : vanilla;
    }

    public boolean fixesMouseDelay() {
        return mouseDelay.get();
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.HIT_FIX, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
