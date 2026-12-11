package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.screens.quickplay.Quickplay;
import avira.ui.Theme;
import avira.ui.render.Icons;

public class BossBarModule extends Module {

    private final BooleanSetting onlyHypixel = bool("Only on Hypixel", false);

    public BossBarModule() {
        super("Hide Boss Bar", "Hides the boss bar Hypixel uses for adverts.", false);
    }

    public boolean hides() {
        return !onlyHypixel.get() || Quickplay.onHypixel();
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.BOSS_BAR, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
