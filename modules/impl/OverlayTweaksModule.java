package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.ui.Theme;
import avira.ui.render.Icons;

public class OverlayTweaksModule extends Module {

    private final ModeSetting fire = mode("Fire on screen", "Normal", "Low", "Hidden");
    private final NumberSetting fireHeight = number("Fire height", 10f, 90f, 5f, 45f, "%").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return fire.is("Low");
        }
    });
    private final BooleanSetting pumpkin = bool("Hide pumpkin overlay", true);
    private final BooleanSetting water = bool("Hide underwater overlay", false);
    private final BooleanSetting vignette = bool("Hide vignette", false);

    public OverlayTweaksModule() {
        super("Overlay Tweaks", "Low fire, no pumpkin blur and other clean-ups.", false);
    }

    public boolean hideFire() {
        return fire.is("Hidden");
    }

    public float fireOffset() {
        return fire.is("Low") ? (1f - fireHeight.get() / 100f) * 0.5f : 0f;
    }

    public boolean hidePumpkin() {
        return pumpkin.get();
    }

    public boolean hideWater() {
        return water.get();
    }

    public boolean hideVignette() {
        return vignette.get();
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.OVERLAYS, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
