package avira.ui;

import avira.ui.render.RenderUtil;

public final class Widgets {

    private Widgets() {
    }

    public static void glass(float x, float y, float w, float h, float radius, float alpha) {
        int top = Skin.glass(alpha, true);
        int bottom = Skin.glass(alpha, false);
        RenderUtil.roundedRectGradient(x, y, w, h, radius, top, Skin.glassTopRight(alpha), bottom, bottom);
        RenderUtil.roundedOutline(x, y, w, h, radius, 1f / RenderUtil.scaleFactor(), Theme.BORDER);
    }

    public static void toggle(float x, float y, float w, float h, float on) {
        RenderUtil.roundedRect(x, y, w, h, h / 2f, RenderUtil.lerpColor(Skin.toggleOff(), Theme.ACCENT, on));
        float knob = h - 2f * (h * 0.14f);
        float inset = (h - knob) / 2f;
        float knobX = x + inset + (w - knob - inset * 2f) * on;
        if (Style.modern()) {
            RenderUtil.circle(knobX + knob / 2f, y + h / 2f + h * 0.05f, knob / 2f + h * 0.04f, 0x38000000);
        }
        RenderUtil.circle(knobX + knob / 2f, y + h / 2f, knob / 2f, 0xFFFFFFFF);
    }

    public static boolean inside(int mouseX, int mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    public static float approach(float value, float target, float delta, float speed) {
        return value + (target - value) * Math.min(1f, delta * speed);
    }
}
