package avira.modules.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.KeySetting;
import net.minecraft.client.Minecraft;

public class StopwatchModule extends TextModule {

    private final KeySetting startStop = add(new KeySetting("Start / pause key"));
    private final KeySetting reset = add(new KeySetting("Reset key"));
    private final BooleanSetting showTenths = bool("Show tenths", true);
    private final BooleanSetting laps = bool("Lap on pause", false);

    private long startedAt;
    private long banked;
    private boolean running;
    private final List<Long> lapTimes = new ArrayList<Long>();

    public StopwatchModule() {
        super("Stopwatch", "A timer you start, pause and reset with your own keys.", false, 0.01f, 0.36f);
    }

    @Override
    public void onTick() {
        boolean inGame = mc.currentScreen == null;
        if (startStop.pressed() && inGame) {
            long now = Minecraft.getSystemTime();
            if (running) {
                banked += now - startedAt;
                if (laps.get()) {
                    lapTimes.add(banked);
                    if (lapTimes.size() > 3) {
                        lapTimes.remove(0);
                    }
                }
            } else {
                startedAt = now;
            }
            running = !running;
        }
        if (reset.pressed() && inGame) {
            running = false;
            banked = 0L;
            lapTimes.clear();
        }
    }

    private long elapsed() {
        return banked + (running ? Minecraft.getSystemTime() - startedAt : 0L);
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null;
    }

    @Override
    protected String label() {
        return "Timer";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        return format(preview ? 83400L : elapsed());
    }

    @Override
    protected List<String[]> entries(boolean preview) {
        List<Long> shown = preview ? Arrays.asList(41200L) : lapTimes;
        if (!laps.get() || shown.isEmpty()) {
            return super.entries(preview);
        }
        List<String[]> entries = new ArrayList<String[]>();
        entries.add(new String[] { "Timer", value(preview) });
        for (int i = 0; i < shown.size(); i++) {
            entries.add(new String[] { "Lap " + (i + 1), format(shown.get(i)) });
        }
        return entries;
    }

    @Override
    protected int valueColor(boolean preview) {
        return running || preview ? accentColor.get() : textColor.get();
    }

    private String format(long ms) {
        long totalSeconds = ms / 1000L;
        long hours = totalSeconds / 3600L;
        long minutes = totalSeconds / 60L % 60L;
        long seconds = totalSeconds % 60L;
        String base = hours > 0 ? String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds) : String.format(Locale.ROOT, "%d:%02d", minutes, seconds);
        return showTenths.get() ? base + "." + (ms / 100L % 10L) : base;
    }
}
