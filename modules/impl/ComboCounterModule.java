package avira.modules.impl;

import java.util.ArrayList;
import java.util.List;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

public class ComboCounterModule extends TextModule {

    private final NumberSetting resetAfter = number("Reset after", 1f, 5f, 0.5f, 2f, " s");
    private final BooleanSetting hideAtZero = bool("Hide when no combo", true);
    private final BooleanSetting showBest = bool("Show best combo", false);

    private int combo;
    private int best;
    private long lastHit;
    private int lastHurtTime;

    public ComboCounterModule() {
        super("Combo Counter", "Counts your hits in a row without getting hit.", false, 0.86f, 0.19f);
    }

    @Override
    public void onAttack(Entity target) {
        if (target instanceof EntityLivingBase && ((EntityLivingBase) target).hurtTime > 0) {
            return;
        }
        combo++;
        best = Math.max(best, combo);
        lastHit = Minecraft.getSystemTime();
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null) {
            combo = 0;
            return;
        }
        int hurtTime = mc.thePlayer.hurtTime;
        if (hurtTime > lastHurtTime) {
            combo = 0;
        }
        lastHurtTime = hurtTime;
        if (Minecraft.getSystemTime() - lastHit > resetAfter.get() * 1000f) {
            combo = 0;
        }
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && (combo > 0 || !hideAtZero.get());
    }

    @Override
    protected String label() {
        return "Combo";
    }

    @Override
    protected List<String[]> entries(boolean preview) {
        if (!showBest.get()) {
            return super.entries(preview);
        }
        List<String[]> entries = new ArrayList<String[]>();
        entries.add(new String[] { "Combo", value(preview) });
        entries.add(new String[] { "Best", String.valueOf(preview ? 9 : best) });
        return entries;
    }

    @Override
    protected String value(boolean preview) {
        return String.valueOf(preview ? 5 : combo);
    }
}
