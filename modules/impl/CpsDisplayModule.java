package avira.modules.impl;

import java.util.Collections;
import java.util.List;

import avira.modules.Cps;
import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.ui.font.AviraFont.Align;
import avira.ui.render.RenderUtil;

public class CpsDisplayModule extends HudModule {

    private static final float COLUMN = 37f;
    private static final float HEIGHT = 30f;

    private final BooleanSetting showRight = bool("Show right click", true);

    public CpsDisplayModule() {
        super("CPS Display", "Displays your clicks per second for left and right click.", false, 0.01f, 0.125f);
    }

    @Override
    protected List<String> vanillaLines(boolean preview) {
        String left = String.valueOf(preview ? 12 : Cps.left());
        String right = String.valueOf(preview ? 8 : Cps.right());
        return Collections.singletonList(bracket("CPS: " + left + (showRight.get() ? " | " + right : "")));
    }

    @Override
    protected float elementWidth(boolean preview) {
        return showRight.get() ? COLUMN * 2f : COLUMN;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return HEIGHT;
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        float w = elementWidth(preview) * scale;
        float h = HEIGHT * scale;
        background(x, y, w, h, scale);
        column(x + COLUMN * scale / 2f, y, scale, "LMB", preview ? 12 : Cps.left());
        if (showRight.get()) {
            RenderUtil.rect(x + w / 2f, y + 6f * scale, x + w / 2f + 1f / RenderUtil.scaleFactor(), y + h - 6f * scale,
                    RenderUtil.withAlpha(textColor.get(), 0.15f));
            column(x + COLUMN * scale * 1.5f, y, scale, "RMB", preview ? 8 : Cps.right());
        }
    }

    private void column(float centerX, float y, float scale, String label, int cps) {
        drawText(label, centerX, y + 11f * scale, accentColor.get(), 9f, scale, true, Align.CENTER);
        drawText(cps + " CPS", centerX, y + 21.5f * scale, textColor.get(), 7f, scale, false, Align.CENTER);
    }
}
