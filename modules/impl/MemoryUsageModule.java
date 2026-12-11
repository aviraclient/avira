package avira.modules.impl;

import avira.modules.TextModule;
import avira.modules.settings.ModeSetting;

public class MemoryUsageModule extends TextModule {

    private final ModeSetting display = mode("Display", "Percent", "Megabytes", "Both");

    public MemoryUsageModule() {
        super("Memory Usage", "Shows how much RAM the game is using.", false, 0.86f, 0.245f);
    }

    @Override
    protected String label() {
        return "RAM";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        Runtime runtime = Runtime.getRuntime();
        long max = preview ? 4096L : runtime.maxMemory() / 1048576L;
        long used = preview ? 1843L : (runtime.totalMemory() - runtime.freeMemory()) / 1048576L;
        String percent = Math.round(100f * used / max) + "%";
        String megabytes = used + " / " + max + " MB";
        return display.is("Percent") ? percent : display.is("Megabytes") ? megabytes : percent + "  " + megabytes;
    }
}
