package avira.modules.impl;

import java.util.Locale;

import avira.modules.TextModule;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;

public class ReachDisplayModule extends TextModule {

    private final ModeSetting decimals = mode("Decimals", "1", "2");
    private final ModeSetting show = mode("Show", "Last hit", "Average", "Longest");
    private final NumberSetting hideAfter = number("Hide after", 1f, 10f, 1f, 3f, " s");

    private double reach;
    private final double[] recent = new double[10];
    private int recentCount;
    private int recentIndex;
    private long lastHit;

    public ReachDisplayModule() {
        super("Reach Display", "Shows the distance of your last hit.", false, 0.86f, 0.135f);
    }

    @Override
    public void onAttack(Entity target) {
        MovingObjectPosition aim = mc.objectMouseOver;
        if (mc.thePlayer == null || aim == null || aim.hitVec == null || aim.entityHit != target) {
            return;
        }
        reach = mc.thePlayer.getPositionEyes(1f).distanceTo(aim.hitVec);
        recent[recentIndex] = reach;
        recentIndex = (recentIndex + 1) % recent.length;
        recentCount = Math.min(recent.length, recentCount + 1);
        lastHit = Minecraft.getSystemTime();
    }

    @Override
    public boolean hasLiveData() {
        return lastHit != 0L && Minecraft.getSystemTime() - lastHit < hideAfter.get() * 1000f;
    }

    private double shown() {
        if (show.is("Last hit") || recentCount == 0) {
            return reach;
        }
        double total = 0.0, longest = 0.0;
        for (int i = 0; i < recentCount; i++) {
            total += recent[i];
            longest = Math.max(longest, recent[i]);
        }
        return show.is("Longest") ? longest : total / recentCount;
    }

    @Override
    protected String label() {
        return show.is("Average") ? "Avg reach" : show.is("Longest") ? "Max reach" : "Reach";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        double value = preview ? 3.12 : shown();
        return String.format(Locale.ROOT, decimals.is("1") ? "%.1f" : "%.2f", value) + " m";
    }
}
