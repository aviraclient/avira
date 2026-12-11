package avira.modules.impl;

import java.util.Locale;
import avira.modules.TextModule;
import avira.modules.settings.ModeSetting;
import net.minecraft.client.Minecraft;

public class PlaytimeModule extends TextModule {

    private static final long LAUNCHED = Minecraft.getSystemTime();

    private final ModeSetting countFrom = mode("Count from", "Joining a world", "Starting the game");

    private Object world;
    private long joined;

    public PlaytimeModule() {
        super("Playtime", "How long you've been playing this session.", false, 0.01f, 0.38f);
    }

    @Override
    public void onTick() {
        if (mc.theWorld != world) {
            world = mc.theWorld;
            joined = Minecraft.getSystemTime();
        }
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null;
    }

    @Override
    protected String label() {
        return "Playtime";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        long since = countFrom.is("Starting the game") ? LAUNCHED : joined;
        long seconds = preview ? 4380L : Math.max(0L, (Minecraft.getSystemTime() - since) / 1000L);
        long hours = seconds / 3600L;
        long minutes = seconds / 60L % 60L;
        long secs = seconds % 60L;
        return hours > 0L ? String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, secs) : String.format(Locale.ROOT, "%d:%02d", minutes, secs);
    }
}
