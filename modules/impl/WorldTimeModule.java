package avira.modules.impl;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;

public class WorldTimeModule extends TextModule {

    private final BooleanSetting showDay = bool("Show day number", true);
    private final BooleanSetting twelveHour = bool("12-hour clock", false);

    public WorldTimeModule() {
        super("World Time", "The in-game time of day, so you know when night is coming.", false, 0.01f, 0.54f);
    }

    @Override
    public boolean hasLiveData() {
        return mc.theWorld != null;
    }

    @Override
    protected List<String[]> entries(boolean preview) {
        return Collections.singletonList(new String[] { showDay.get() ? "Day " + day(preview) : "Time", value(preview) });
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    private long time(boolean preview) {
        return preview ? 37500L : mc.theWorld.getWorldTime();
    }

    private long day(boolean preview) {
        return time(preview) / 24000L + 1L;
    }

    @Override
    protected String value(boolean preview) {
        long ticks = ((time(preview) % 24000L) + 24000L) % 24000L;
        int hours = (int) ((ticks / 1000L + 6L) % 24L);
        int minutes = (int) (ticks % 1000L * 60L / 1000L);
        if (twelveHour.get()) {
            int shown = hours % 12 == 0 ? 12 : hours % 12;
            return String.format(Locale.ROOT, "%d:%02d %s", shown, minutes, hours < 12 ? "AM" : "PM");
        }
        return String.format(Locale.ROOT, "%02d:%02d", hours, minutes);
    }

    @Override
    protected int valueColor(boolean preview) {
        long ticks = ((time(preview) % 24000L) + 24000L) % 24000L;
        boolean night = ticks >= 12542L && ticks <= 23460L;
        return night ? 0xFF8FA8FF : accentColor.get();
    }
}
