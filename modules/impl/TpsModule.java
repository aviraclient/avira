package avira.modules.impl;

import java.util.Locale;

import avira.modules.TextModule;
import avira.ui.Theme;
import net.minecraft.client.Minecraft;

public class TpsModule extends TextModule {

    private static final int SAMPLES = 5;

    private final float[] samples = new float[SAMPLES];
    private int sampleCount;
    private int sampleIndex;
    private long lastTotal = -1L;
    private long lastTime;
    private Object world;

    public TpsModule() {
        super("TPS", "Estimates how fast the server is running.", false, 0.01f, 0.53f);
    }

    public void onTimeUpdate(long totalWorldTime) {
        long now = Minecraft.getSystemTime();
        if (mc.theWorld != world) {
            world = mc.theWorld;
            lastTotal = -1L;
            sampleCount = 0;
        }
        if (lastTotal >= 0L && now > lastTime) {
            float seconds = (now - lastTime) / 1000f;
            float tps = Math.max(0f, Math.min(20f, (totalWorldTime - lastTotal) / seconds));
            samples[sampleIndex] = tps;
            sampleIndex = (sampleIndex + 1) % SAMPLES;
            sampleCount = Math.min(SAMPLES, sampleCount + 1);
        }
        lastTotal = totalWorldTime;
        lastTime = now;
    }

    private float tps() {
        if (sampleCount == 0) {
            return 20f;
        }
        float total = 0f;
        for (int i = 0; i < sampleCount; i++) {
            total += samples[i];
        }
        return total / sampleCount;
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && !mc.isSingleplayer();
    }

    @Override
    protected String label() {
        return "TPS";
    }

    @Override
    protected String value(boolean preview) {
        return String.format(Locale.ROOT, "%.1f", preview ? 19.9f : tps());
    }

    @Override
    protected int valueColor(boolean preview) {
        float tps = preview ? 19.9f : tps();
        return tps >= 18f ? Theme.GOOD : tps >= 14f ? Theme.WARN : Theme.BAD;
    }
}
