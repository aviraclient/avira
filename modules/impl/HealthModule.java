package avira.modules.impl;

import java.util.Locale;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import avira.ui.Theme;
import avira.ui.render.RenderUtil;

public class HealthModule extends TextModule {

    private final BooleanSetting hearts = bool("Show as hearts", false);
    private final BooleanSetting absorption = bool("Show absorption", true);
    private final BooleanSetting colorByHealth = bool("Color by health", true);

    public HealthModule() {
        super("Health", "Your exact health as a number.", false, 0.01f, 0.58f);
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && !mc.thePlayer.capabilities.isCreativeMode;
    }

    @Override
    protected String label() {
        return "Health";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        float divisor = hearts.get() ? 2f : 1f;
        float health = (preview ? 17f : mc.thePlayer.getHealth()) / divisor;
        float extra = (preview ? 4f : mc.thePlayer.getAbsorptionAmount()) / divisor;
        String text = format(health);
        if (absorption.get() && extra > 0f) {
            text += " +" + format(extra);
        }
        return text;
    }

    private static String format(float value) {
        String text = String.format(Locale.ROOT, "%.1f", value);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }

    @Override
    protected int valueColor(boolean preview) {
        if (!colorByHealth.get()) {
            return accentColor.get();
        }
        float fraction = preview ? 0.85f : mc.thePlayer.getHealth() / mc.thePlayer.getMaxHealth();
        return RenderUtil.lerpColor(Theme.BAD, fraction > 0.5f ? Theme.GOOD : Theme.WARN, fraction > 0.5f ? (fraction - 0.5f) * 2f : fraction * 2f);
    }
}
