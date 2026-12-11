package avira.modules.impl;

import avira.ui.Theme;
import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.ui.render.Icons;

public class TimeChangerModule extends Module {

    private final ModeSetting time = mode("Time", "Day", "Sunset", "Night", "Custom");
    private final NumberSetting hour = number("Hour", 0f, 23f, 1f, 12f, ":00").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return time.is("Custom");
        }
    });
    private final BooleanSetting clearWeather = bool("Clear weather", true);

    public TimeChangerModule() {
        super("Time Changer", "Pick the time of day and clear the weather.", false);
    }

    public long time(long serverTime) {
        long day = Math.floorDiv(serverTime, 24000L) * 24000L;
        return day + timeOfDay();
    }

    private long timeOfDay() {
        if (time.is("Sunset")) {
            return 12500L;
        }
        if (time.is("Night")) {
            return 18000L;
        }
        if (time.is("Custom")) {
            return (long) (((hour.get() - 6f + 24f) % 24f) * 1000f);
        }
        return 6000L;
    }

    @Override
    public void onTick() {
        if (mc.theWorld == null) {
            return;
        }
        mc.theWorld.setWorldTime(time(mc.theWorld.getWorldTime()));
        if (clearWeather.get()) {
            mc.theWorld.setRainStrength(0f);
            mc.theWorld.setThunderStrength(0f);
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        int bar = time.is("Night") ? 0xFF6EA8FE : time.is("Sunset") ? 0xFFFF9F5C : Theme.WARN;
        Previews.icon(Icons.TIME, centerX, centerY, maxHeight, bar);
    }
}
