package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.entity.EntityLivingBase;

public class SwingSpeedModule extends Module {

    private static final int VANILLA = 6;

    private final NumberSetting speed = number("Swing speed", 0.5f, 2f, 0.1f, 1f, "x");
    private final BooleanSetting ignoreHaste = bool("Ignore Haste and Mining Fatigue", true);
    private final BooleanSetting others = bool("Other players too", false);

    public SwingSpeedModule() {
        super("Swing Speed", "Changes how fast your arm swing animation plays.", false);
    }

    public int duration(EntityLivingBase entity, int vanilla) {
        if (entity != mc.thePlayer && !others.get()) {
            return vanilla;
        }
        int base = ignoreHaste.get() ? VANILLA : vanilla;
        return Math.max(2, Math.min(30, Math.round(base / speed.get())));
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.ANIMATIONS, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
