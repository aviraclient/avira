package avira.modules.impl;

import java.util.Locale;

import avira.modules.TextModule;
import avira.modules.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

public class SprintHitsModule extends TextModule {

    private final NumberSetting resetAfter = number("Reset after", 3f, 30f, 1f, 8f, " s");

    private int hits;
    private int sprintHits;
    private long lastHit;

    public SprintHitsModule() {
        super("Sprint Hits", "How many of your hits this fight had sprint knockback.", false, 0.01f, 0.30f);
    }

    @Override
    public void onAttack(Entity target) {
        if (mc.thePlayer == null || !(target instanceof EntityPlayer)) {
            return;
        }
        long now = Minecraft.getSystemTime();
        if (now - lastHit > resetAfter.get() * 1000f) {
            hits = 0;
            sprintHits = 0;
        }
        hits++;
        if (mc.thePlayer.isSprinting()) {
            sprintHits++;
        }
        lastHit = now;
    }

    @Override
    public boolean hasLiveData() {
        return hits > 0 && Minecraft.getSystemTime() - lastHit < resetAfter.get() * 1000f;
    }

    @Override
    protected String label() {
        return "Sprint hits";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        int total = preview ? 10 : hits, sprint = preview ? 7 : sprintHits;
        return String.format(Locale.ROOT, "%d/%d (%d%%)", sprint, total, total == 0 ? 0 : Math.round(sprint * 100f / total));
    }
}
