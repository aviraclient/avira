package avira.modules.impl;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;

public class ClockModule extends TextModule {

    private final ModeSetting format = mode("Format", "12 hour", "24 hour");
    private final BooleanSetting showSeconds = bool("Show seconds", false);
    private final BooleanSetting showDate = bool("Show date", false);

    public ClockModule() {
        super("Clock", "Shows the current time and date.", false, 0.88f, 0.015f);
        showLabel.set(false);
    }

    @Override
    protected String label() {
        return "Time";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        String pattern = format.is("12 hour") ? (showSeconds.get() ? "h:mm:ss a" : "h:mm a") : (showSeconds.get() ? "HH:mm:ss" : "HH:mm");
        if (showDate.get()) {
            pattern = "MMM d, " + pattern;
        }
        Date time = preview ? new Date(1793108100000L) : new Date();
        return new SimpleDateFormat(pattern, Locale.ENGLISH).format(time);
    }
}
