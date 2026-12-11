package avira.modules.impl;

import java.util.ArrayList;
import java.util.List;

import avira.modules.Cps;
import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;

public class HitAccuracyModule extends TextModule {

    private final NumberSetting resetAfter = number("Reset after", 2f, 30f, 1f, 6f, " s");
    private final BooleanSetting showCounts = bool("Show hits / clicks", true);
    private final BooleanSetting hideIdle = bool("Hide outside fights", true);

    private long clickBase = -1L;
    private int hits;
    private long lastActivity;
    private long lastClicks;

    public HitAccuracyModule() {
        super("Hit Accuracy", "How many of your clicks actually hit someone this fight.", false, 0.01f, 0.6f);
    }

    @Override
    public void onAttack(Entity target) {
        hits++;
        lastActivity = Minecraft.getSystemTime();
    }

    @Override
    public void onTick() {
        long total = Cps.leftTotal();
        long now = Minecraft.getSystemTime();
        if (clickBase < 0L) {
            clickBase = total;
        }
        if (total != lastClicks) {
            lastClicks = total;
            lastActivity = now;
        }
        if (now - lastActivity > resetAfter.get() * 1000f) {
            clickBase = total;
            hits = 0;
        }
    }

    private int clicks() {
        return (int) Math.max(hits, Cps.leftTotal() - Math.max(0L, clickBase));
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && (!hideIdle.get() || hits > 0);
    }

    @Override
    protected String label() {
        return "Accuracy";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    private int percent(boolean preview) {
        if (preview) {
            return 72;
        }
        int clicks = clicks();
        return clicks == 0 ? 0 : Math.round(hits * 100f / clicks);
    }

    @Override
    protected String value(boolean preview) {
        return percent(preview) + "%";
    }

    @Override
    protected List<String[]> entries(boolean preview) {
        if (!showCounts.get()) {
            return super.entries(preview);
        }
        List<String[]> entries = new ArrayList<String[]>();
        entries.add(new String[] { "Accuracy", value(preview) });
        entries.add(new String[] { "Hits", preview ? "18 / 25" : hits + " / " + clicks() });
        return entries;
    }

    @Override
    protected int valueColor(boolean preview) {
        int p = percent(preview);
        return p >= 65 ? Theme.GOOD : p >= 40 ? Theme.WARN : Theme.BAD;
    }
}
