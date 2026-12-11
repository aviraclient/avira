package avira.modules.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import net.minecraft.client.Minecraft;

public class KnockbackDisplayModule extends TextModule {

    private final NumberSetting hideAfter = number("Hide after", 1f, 10f, 0.5f, 3f, " s");
    private final BooleanSetting showVertical = bool("Show vertical", true);

    private int lastHurtTime;
    private int sampleTicks;
    private double horizontal;
    private double vertical;
    private long shownAt;

    public KnockbackDisplayModule() {
        super("Knockback Display", "How much knockback the last hit gave you.", false, 0.01f, 0.66f);
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null) {
            lastHurtTime = 0;
            return;
        }
        int hurtTime = mc.thePlayer.hurtTime;
        if (hurtTime > lastHurtTime) {
            sampleTicks = 3;
            horizontal = 0.0;
            vertical = 0.0;
        }
        lastHurtTime = hurtTime;
        if (sampleTicks > 0) {
            sampleTicks--;
            double h = Math.sqrt(mc.thePlayer.motionX * mc.thePlayer.motionX + mc.thePlayer.motionZ * mc.thePlayer.motionZ);
            horizontal = Math.max(horizontal, h);
            vertical = Math.max(vertical, mc.thePlayer.motionY);
            shownAt = Minecraft.getSystemTime();
        }
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && shownAt > 0L && Minecraft.getSystemTime() - shownAt < hideAfter.get() * 1000f;
    }

    @Override
    protected String label() {
        return "KB";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        return String.format(Locale.ROOT, "%.2f", preview ? 0.41 : horizontal);
    }

    @Override
    protected List<String[]> entries(boolean preview) {
        if (!showVertical.get()) {
            return super.entries(preview);
        }
        List<String[]> entries = new ArrayList<String[]>();
        entries.add(new String[] { "Horizontal", value(preview) });
        entries.add(new String[] { "Vertical", String.format(Locale.ROOT, "%.2f", preview ? 0.36 : Math.max(0.0, vertical)) });
        return entries;
    }
}
