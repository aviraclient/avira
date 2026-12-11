package avira.modules.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import avira.modules.HudModule;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.font.AviraFont.Align;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;

public class DamageTakenModule extends HudModule {

    private static final float PAD = 5f;
    private static final float ROW = 11f;
    private static final int MAX_ROWS = 5;

    private final NumberSetting fadeAfter = number("Fade after", 1f, 8f, 0.5f, 3f, " s");

    private static final class Hit {
        final float amount;
        final long time;

        Hit(float amount, long time) {
            this.amount = amount;
            this.time = time;
        }
    }

    private final List<Hit> hits = new ArrayList<Hit>();
    private float lastHealth = -1f;

    public DamageTakenModule() {
        super("Damage Taken", "A small log of every hit you take and how much it hurt.", false, 0.6f, 0.62f);
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null) {
            lastHealth = -1f;
            return;
        }
        float health = mc.thePlayer.getHealth() + mc.thePlayer.getAbsorptionAmount();
        if (lastHealth >= 0f && health < lastHealth - 0.01f && mc.thePlayer.getHealth() > 0f) {
            hits.add(0, new Hit(lastHealth - health, Minecraft.getSystemTime()));
            while (hits.size() > MAX_ROWS) {
                hits.remove(hits.size() - 1);
            }
        }
        lastHealth = health;
        long now = Minecraft.getSystemTime();
        for (int i = hits.size() - 1; i >= 0; i--) {
            long age = now - hits.get(i).time;
            if (age < 0L || age > fadeAfter.get() * 1000f + 400f) {
                hits.remove(i);
            }
        }
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && !hits.isEmpty();
    }

    private List<Hit> rows(boolean preview) {
        if (!preview) {
            return hits;
        }
        long now = Minecraft.getSystemTime();
        List<Hit> sample = new ArrayList<Hit>();
        sample.add(new Hit(3.5f, now));
        sample.add(new Hit(2f, now));
        sample.add(new Hit(6f, now));
        return sample;
    }

    @Override
    protected float elementWidth(boolean preview) {
        return 64f;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return PAD * 2f + Math.max(1, rows(preview).size()) * ROW - 2f;
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        List<Hit> rows = rows(preview);
        background(x, y, elementWidth(preview) * scale, elementHeight(preview) * scale, scale);
        long now = Minecraft.getSystemTime();
        float life = fadeAfter.get() * 1000f;
        for (int i = 0; i < rows.size(); i++) {
            Hit hit = rows.get(i);
            float age = preview ? 0f : now - hit.time;
            float alpha = age < life ? 1f : Math.max(0f, 1f - (age - life) / 400f);
            float mid = y + (PAD + i * ROW + 4f) * scale;
            float hearts = hit.amount / 2f;
            String text = String.format(Locale.ROOT, "-%.1f", hearts);
            int color = hearts >= 3f ? 0xFFFF4D5E : hearts >= 1.5f ? 0xFFFFA14D : Theme.WARN;
            float right = drawText(text, x + PAD * scale, mid, RenderUtil.withAlpha(color & 0xFFFFFF, alpha), 8f, scale, true, Align.LEFT);
            drawText("hearts", right + 3f * scale, mid, RenderUtil.withAlpha(textColor.get() & 0xFFFFFF, alpha * 0.7f), 6.5f, scale, false, Align.LEFT);
        }
    }
}
