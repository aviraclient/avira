package avira.modules.impl;

import java.util.Collections;
import java.util.List;

import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.ui.font.AviraFont.Align;
import avira.ui.render.RenderUtil;

public class DirectionHudModule extends HudModule {

    private static final float WIDTH = 130f;
    private static final float STRIP = 17f;
    private static final float DEGREES = 9f;
    private static final float SPAN = 60f;
    private static final String[] SHORT = { "N", "NE", "E", "SE", "S", "SW", "W", "NW" };
    private static final String[] FULL = { "North", "North East", "East", "South East", "South", "South West", "West", "North West" };

    private final BooleanSetting showDegrees = bool("Show degrees", false);
    private final BooleanSetting showIntercardinals = bool("Show NE / SE / SW / NW", true);

    public DirectionHudModule() {
        super("Direction HUD", "Shows your current direction in-game.", true, 0.4f, 0.015f);
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null;
    }

    private float heading(boolean preview) {
        return preview ? 0f : ((mc.thePlayer.rotationYaw + 180f) % 360f + 360f) % 360f;
    }

    @Override
    protected List<String> vanillaLines(boolean preview) {
        float heading = heading(preview);
        String name = FULL[Math.round(heading / 45f) % 8];
        String degrees = showDegrees.get() ? " (" + Math.round(heading) % 360 + "\u00B0)" : "";
        return Collections.singletonList(bracket("Facing: " + name + degrees));
    }

    @Override
    protected float elementWidth(boolean preview) {
        return WIDTH;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return STRIP + (showDegrees.get() ? DEGREES : 0f);
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        float w = WIDTH * scale;
        float h = elementHeight(preview) * scale;
        float centerX = x + w / 2f;
        float middle = y + STRIP * scale / 2f;
        float half = w / 2f - 8f * scale;
        background(x, y, w, h, scale);

        float heading = heading(preview);
        int text = textColor.get();
        for (int angle = 0; angle < 360; angle += 15) {
            float delta = ((angle - heading) % 360f + 540f) % 360f - 180f;
            if (Math.abs(delta) > SPAN) {
                continue;
            }
            float px = centerX + delta / SPAN * half;
            float fade = 1f - Math.abs(delta) / SPAN;
            float closeness = Math.max(0f, 1f - Math.abs(delta) / 12f);
            if (angle % 90 == 0) {
                int color = RenderUtil.withAlpha(RenderUtil.lerpColor(text, accentColor.get(), closeness), 0.25f + 0.75f * fade);
                drawText(SHORT[angle / 45], px, middle, color, 8f, scale, true, Align.CENTER);
            } else if (angle % 45 == 0 && showIntercardinals.get()) {
                drawText(SHORT[angle / 45], px, middle, RenderUtil.withAlpha(text, 0.6f * fade), 5.5f, scale, false, Align.CENTER);
            } else {
                RenderUtil.circle(px, middle, 0.8f * scale, RenderUtil.withAlpha(text, 0.35f * fade));
            }
        }
        float tick = 1f / RenderUtil.scaleFactor();
        RenderUtil.rect(centerX - tick, y + 1.5f * scale, centerX + tick, y + 4f * scale, accentColor.get());
        RenderUtil.rect(centerX - tick, y + STRIP * scale - 4f * scale, centerX + tick, y + STRIP * scale - 1.5f * scale, accentColor.get());
        if (showDegrees.get()) {
            drawText(String.valueOf(Math.round(heading) % 360), centerX, y + (STRIP + 3f) * scale, RenderUtil.withAlpha(text, 0.75f),
                    6.5f, scale, false, Align.CENTER);
        }
    }
}
