package avira.modules.impl;

import java.util.Locale;

import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.font.AviraFont.Align;
import avira.ui.render.RenderUtil;

public class FrameGraphModule extends HudModule {

    private static final int SAMPLES = 120;
    private static final float PAD = 5f;
    private static final float HEADER = 11f;

    private final ModeSetting show = mode("Show", "Frame time", "FPS");
    private final NumberSetting graphWidth = number("Width", 80f, 200f, 10f, 120f, " px");
    private final NumberSetting graphHeight = number("Height", 20f, 70f, 5f, 34f, " px");
    private final BooleanSetting showStats = bool("Show min / avg / max", true);

    private final float[] frames = new float[SAMPLES];
    private final float[] points = new float[SAMPLES * 2];
    private final float[] fill = new float[SAMPLES * 12];
    private final int[] fillColors = new int[SAMPLES * 6];
    private int head;
    private int count;
    private long lastFrame;

    public FrameGraphModule() {
        super("Frame Graph", "A live graph of your frame times, so you can spot stutters.", false, 0.01f, 0.42f);
    }

    @Override
    public void onRender2D(int screenWidth, int screenHeight, float partialTicks) {
        long now = System.nanoTime();
        if (lastFrame != 0L) {
            float ms = (now - lastFrame) / 1000000f;
            if (ms < 1000f) {
                frames[head] = ms;
                head = (head + 1) % SAMPLES;
                count = Math.min(SAMPLES, count + 1);
            }
        }
        lastFrame = now;
    }

    @Override
    protected void onDisable() {
        count = 0;
        lastFrame = 0L;
    }

    @Override
    public boolean hasLiveData() {
        return count > 1;
    }

    private float sample(int i, boolean preview) {
        if (preview) {
            float wave = (float) Math.sin(i * 0.35f) * 1.4f + (float) Math.sin(i * 1.7f) * 0.6f;
            return 6.9f + wave + (i % 37 == 20 ? 9f : 0f);
        }
        int n = Math.min(count, SAMPLES);
        return frames[(head - n + i + SAMPLES) % SAMPLES];
    }

    private int samples(boolean preview) {
        return preview ? SAMPLES : count;
    }

    private float value(float ms) {
        return show.is("FPS") ? 1000f / Math.max(0.1f, ms) : ms;
    }

    @Override
    protected float elementWidth(boolean preview) {
        return PAD * 2f + graphWidth.get();
    }

    @Override
    protected float elementHeight(boolean preview) {
        return PAD * 2f + graphHeight.get() + (showStats.get() ? HEADER : 0f);
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        background(x, y, elementWidth(preview) * scale, elementHeight(preview) * scale, scale);
        int n = samples(preview);
        float min = Float.MAX_VALUE, max = 0f, sum = 0f;
        for (int i = 0; i < n; i++) {
            float v = value(sample(i, preview));
            min = Math.min(min, v);
            max = Math.max(max, v);
            sum += v;
        }
        float avg = n > 0 ? sum / n : 0f;
        String unit = show.is("FPS") ? " fps" : " ms";
        float top = y + PAD * scale;
        if (showStats.get()) {
            float mid = top + HEADER * scale / 2f - 1f * scale;
            float left = x + PAD * scale;
            String now = format(n > 0 ? value(sample(n - 1, preview)) : 0f) + unit;
            drawText(now, left, mid, accentColor.get(), 8f, scale, true, Align.LEFT);
            String stats = format(min) + " / " + format(avg) + " / " + format(max);
            drawText(stats, x + (PAD + graphWidth.get()) * scale, mid, textColor.get(), 6.5f, scale, false, Align.RIGHT);
            top += HEADER * scale;
        }
        float w = graphWidth.get() * scale;
        float h = graphHeight.get() * scale;
        float left = x + PAD * scale;
        RenderUtil.rect(left, top + h, left + w, top + h + Math.max(0.5f, 0.5f * scale), RenderUtil.withAlpha(textColor.get() & 0xFFFFFF, 0.2f));
        if (n < 2) {
            return;
        }
        float ceiling = Math.max(show.is("FPS") ? 60f : 16.7f, max * 1.1f);
        float avgY = top + h - Math.min(1f, avg / ceiling) * h;
        RenderUtil.rect(left, avgY, left + w, avgY + Math.max(0.5f, 0.5f * scale), RenderUtil.withAlpha(textColor.get() & 0xFFFFFF, 0.25f));
        int line = accentColor.get();
        int under = RenderUtil.withAlpha(line & 0xFFFFFF, 0.28f);
        int clear = line & 0xFFFFFF;
        for (int i = 0; i < n; i++) {
            points[i * 2] = left + w * i / (SAMPLES - 1f) + w * (SAMPLES - n) / (SAMPLES - 1f);
            points[i * 2 + 1] = top + h - Math.min(1f, value(sample(i, preview)) / ceiling) * h;
        }
        for (int i = 0; i < n - 1; i++) {
            float x0 = points[i * 2], y0 = points[i * 2 + 1], x1 = points[i * 2 + 2], y1 = points[i * 2 + 3];
            float bottom = top + h;
            int f = i * 12;
            fill[f] = x0;
            fill[f + 1] = y0;
            fill[f + 2] = x1;
            fill[f + 3] = y1;
            fill[f + 4] = x0;
            fill[f + 5] = bottom;
            fill[f + 6] = x1;
            fill[f + 7] = y1;
            fill[f + 8] = x1;
            fill[f + 9] = bottom;
            fill[f + 10] = x0;
            fill[f + 11] = bottom;
            int k = i * 6;
            fillColors[k] = under;
            fillColors[k + 1] = under;
            fillColors[k + 2] = clear;
            fillColors[k + 3] = under;
            fillColors[k + 4] = clear;
            fillColors[k + 5] = clear;
        }
        RenderUtil.triangles(fill, fillColors, (n - 1) * 6);
        RenderUtil.polyline(points, n * 2, false, Math.max(1f, 1.2f * scale * RenderUtil.scaleFactor() / 2f), line, false);
        for (int i = 0; i < n; i++) {
            float ms = sample(i, preview);
            if (ms > 50f || (preview && i % 37 == 20)) {
                RenderUtil.circle(points[i * 2], points[i * 2 + 1], 1.4f * scale, Theme.BAD);
            }
        }
    }

    private static String format(float v) {
        return v >= 100f ? String.valueOf(Math.round(v)) : String.format(Locale.ROOT, "%.1f", v);
    }
}
