package avira.modules.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import avira.modules.ServerMessages;
import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import net.minecraft.client.Minecraft;

public class DuelsStatsModule extends TextModule {

    private static final long DEBOUNCE = 6000L;

    private final BooleanSetting showRatio = bool("Show W/L ratio", true);
    private final BooleanSetting showBest = bool("Show best streak", false);

    private int wins, losses, streak, best;
    private long lastResult;

    public DuelsStatsModule() {
        super("Duels Stats", "Session wins, losses and winstreak on Hypixel and Minemen.", false, 0.01f, 0.48f);
    }

    @Override
    public void onChat(String text) {
        if (mc.thePlayer == null || ServerMessages.isChat(text) || !ServerMessages.isWinnerLine(text)) {
            return;
        }
        long now = Minecraft.getSystemTime();
        if (now - lastResult < DEBOUNCE) {
            return;
        }
        lastResult = now;
        boolean won = text.toLowerCase(Locale.ROOT).contains(mc.thePlayer.getName().toLowerCase(Locale.ROOT));
        if (won) {
            wins++;
            streak++;
            best = Math.max(best, streak);
        } else {
            losses++;
            streak = 0;
        }
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null;
    }

    @Override
    protected List<String[]> entries(boolean preview) {
        int w = preview ? 12 : wins;
        int l = preview ? 4 : losses;
        List<String[]> entries = new ArrayList<String[]>();
        entries.add(new String[] { "Wins", String.valueOf(w) });
        entries.add(new String[] { "Losses", String.valueOf(l) });
        entries.add(new String[] { "Streak", String.valueOf(preview ? 5 : streak) });
        if (showBest.get()) {
            entries.add(new String[] { "Best", String.valueOf(preview ? 7 : best) });
        }
        if (showRatio.get()) {
            entries.add(new String[] { "W/L", String.format(Locale.ROOT, "%.2f", l == 0 ? (float) w : w / (float) l) });
        }
        return entries;
    }
}
