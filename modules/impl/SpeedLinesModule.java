package avira.modules.impl;

import java.util.Random;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;

public class SpeedLinesModule extends Module {

    private static final int LINES = 48;

    private final ColorSetting color = color("Color", 0xFFFFFFFF);
    private final NumberSetting intensity = number("Intensity", 10f, 100f, 5f, 45f, "%");
    private final NumberSetting threshold = number("Start at speed", 4f, 12f, 0.5f, 6.5f, " b/s");

    private final float[] angles = new float[LINES];
    private final float[] lengths = new float[LINES];
    private final Random random = new Random();
    private float strength;
    private long lastShuffle;

    public SpeedLinesModule() {
        super("Speed Lines", "Anime-style lines stream past the edges when you move fast.", false);
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null) {
            strength = 0f;
            return;
        }
        double dx = mc.thePlayer.posX - mc.thePlayer.prevPosX;
        double dz = mc.thePlayer.posZ - mc.thePlayer.prevPosZ;
        float speed = (float) Math.sqrt(dx * dx + dz * dz) * 20f;
        float goal = Math.max(0f, Math.min(1f, (speed - threshold.get()) / 6f));
        strength += (goal - strength) * 0.3f;
    }

    @Override
    public void onRender2D(int width, int height, float partialTicks) {
        if (strength < 0.02f || mc.currentScreen != null) {
            return;
        }
        long now = Minecraft.getSystemTime();
        if (now - lastShuffle > 45L) {
            lastShuffle = now;
            for (int i = 0; i < LINES; i++) {
                angles[i] = (float) (Math.PI * 2.0 * (i + random.nextFloat()) / LINES);
                lengths[i] = 0.12f + random.nextFloat() * 0.22f;
            }
        }
        float cx = width / 2f, cy = height / 2f;
        float outer = (float) Math.hypot(cx, cy);
        float alpha = strength * intensity.get() / 100f;
        int c = color.get() & 0xFFFFFF;
        float[] xy = new float[LINES * 6];
        int[] colors = new int[LINES * 3];
        int n = 0;
        for (int i = 0; i < LINES; i++) {
            if (lengths[i] <= 0f) {
                continue;
            }
            float a = angles[i];
            float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
            float inner = outer * (1f - lengths[i] * (0.6f + strength * 0.8f));
            float spread = 0.012f + 0.01f * strength;
            float ox1 = cx + (float) Math.cos(a - spread) * outer, oy1 = cy + (float) Math.sin(a - spread) * outer;
            float ox2 = cx + (float) Math.cos(a + spread) * outer, oy2 = cy + (float) Math.sin(a + spread) * outer;
            float ix = cx + cos * inner, iy = cy + sin * inner;
            xy[n * 6] = ox1;
            xy[n * 6 + 1] = oy1;
            xy[n * 6 + 2] = ox2;
            xy[n * 6 + 3] = oy2;
            xy[n * 6 + 4] = ix;
            xy[n * 6 + 5] = iy;
            colors[n * 3] = RenderUtil.withAlpha(c, alpha);
            colors[n * 3 + 1] = RenderUtil.withAlpha(c, alpha);
            colors[n * 3 + 2] = c;
            n++;
        }
        RenderUtil.triangles(xy, colors, n * 3);
    }

    @Override
    protected void onDisable() {
        strength = 0f;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.named("speed"), centerX, centerY, maxHeight, color.get());
    }
}
