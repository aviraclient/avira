package avira.modules.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

public class FightStatsModule extends TextModule {

    private final NumberSetting resetAfter = number("New fight after", 3f, 20f, 1f, 6f, " s");
    private final BooleanSetting playersOnly = bool("Players only", true);
    private final BooleanSetting showRatio = bool("Show hit ratio", true);
    private final BooleanSetting hideOutOfCombat = bool("Hide out of combat", false);

    private int landed, taken, combo, bestCombo;
    private long lastAction;
    private int lastHurtTime;

    public FightStatsModule() {
        super("Fight Stats", "Hits you land and take in the current fight.", false, 0.01f, 0.63f);
    }

    private void touch() {
        long now = Minecraft.getSystemTime();
        if (now - lastAction > resetAfter.get() * 1000f) {
            landed = taken = combo = bestCombo = 0;
        }
        lastAction = now;
    }

    @Override
    public void onAttack(Entity target) {
        if (!(target instanceof EntityLivingBase) || playersOnly.get() && !(target instanceof EntityPlayer)) {
            return;
        }
        if (((EntityLivingBase) target).hurtTime > 0) {
            return;
        }
        touch();
        landed++;
        combo++;
        bestCombo = Math.max(bestCombo, combo);
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null) {
            return;
        }
        int hurt = mc.thePlayer.hurtTime;
        if (hurt > lastHurtTime && Minecraft.getSystemTime() - lastAction < resetAfter.get() * 1000f) {
            touch();
            taken++;
            combo = 0;
        }
        lastHurtTime = hurt;
    }

    @Override
    public boolean hasLiveData() {
        if (mc.thePlayer == null) {
            return false;
        }
        return !hideOutOfCombat.get() || Minecraft.getSystemTime() - lastAction < resetAfter.get() * 1000f;
    }

    @Override
    protected List<String[]> entries(boolean preview) {
        int hits = preview ? 14 : landed;
        int hurt = preview ? 6 : taken;
        List<String[]> entries = new ArrayList<String[]>();
        entries.add(new String[] { "Hits", String.valueOf(hits) });
        entries.add(new String[] { "Taken", String.valueOf(hurt) });
        entries.add(new String[] { "Best combo", String.valueOf(preview ? 5 : bestCombo) });
        if (showRatio.get()) {
            entries.add(new String[] { "Ratio", String.format(Locale.ROOT, "%.2f", hurt == 0 ? (float) hits : hits / (float) hurt) });
        }
        return entries;
    }
}
