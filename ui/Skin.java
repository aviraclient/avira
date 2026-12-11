package avira.ui;

import avira.ui.render.RenderUtil;

public final class Skin {

    private Skin() {
    }

    public static float radius(float legacy, float modern) {
        return Style.modern() ? modern : legacy;
    }

    public static int pick(int legacy, int modern) {
        return Style.modern() ? modern : legacy;
    }

    public static boolean glows() {
        return Style.legacy();
    }

    public static int dim() {
        return pick(0x07040C, 0x050608);
    }

    public static void window(float x, float y, float w, float h, float u, float px) {
        if (Style.legacy()) {
            RenderUtil.glow(x + w / 2f, y + h / 2f, w * 0.7f, 0x6607040C);
            RenderUtil.roundedRectGradient(x, y, w, h, 10f * u, 0xF2140C1C, 0xF00E0915, 0xF20A0710, 0xF20C0814);
            RenderUtil.roundedOutline(x, y, w, h, 10f * u, px, Theme.BORDER);
            return;
        }
        RenderUtil.shadow(x, y + 8f * u, w, h, 16f * u, 34f * u, 0x80000000);
        RenderUtil.roundedRectGradient(x, y, w, h, 16f * u, 0xF8151619, 0xF8151619, 0xF80F1013, 0xF80F1013);
        RenderUtil.roundedOutline(x, y, w, h, 16f * u, px, 0x1AFFFFFF);
        RenderUtil.gradientH(x + 16f * u, y + px, x + w / 2f, y + px * 2f, 0x00FFFFFF, 0x1FFFFFFF);
        RenderUtil.gradientH(x + w / 2f, y + px, x + w - 16f * u, y + px * 2f, 0x1FFFFFFF, 0x00FFFFFF);
    }

    public static int card(float hover) {
        return Style.modern() ? RenderUtil.lerpColor(0xFF191A1F, 0xFF202127, hover) : RenderUtil.lerpColor(0xCC160E1F, 0xD91E1229, hover);
    }

    public static int cardBottom(float hover) {
        return Style.modern() ? RenderUtil.lerpColor(0xFF17181C, 0xFF1D1E23, hover) : 0xD90C0814;
    }

    public static int cardBorder(float hover, float on) {
        if (Style.modern()) {
            return RenderUtil.lerpColor(RenderUtil.lerpColor(0x12FFFFFF, 0x26FFFFFF, hover), Theme.accent(0xB3), on);
        }
        return RenderUtil.lerpColor(RenderUtil.lerpColor(0x1FFFFFFF, 0x40FFFFFF, hover), Theme.accent(0xCC), on);
    }

    public static int well() {
        return pick(0x40000000, 0xFF111215);
    }

    public static int control() {
        return pick(0x8C0A0610, 0xFF1B1C21);
    }

    public static int popup() {
        return pick(0xF7120A1A, 0xFC1C1D22);
    }

    public static int popupBorder() {
        return pick(0x40FFFFFF, 0x24FFFFFF);
    }

    public static void popupShadow(float x, float y, float w, float h, float u) {
        if (Style.modern()) {
            RenderUtil.shadow(x, y + 4f * u, w, h, 8f * u, 16f * u, 0x66000000);
        }
    }

    public static int row(float hover) {
        return Style.modern() ? RenderUtil.lerpColor(0xFF191A1F, 0xFF1F2026, hover) : RenderUtil.lerpColor(0xA6140C1C, 0xBF1E1229, hover);
    }

    public static int listRow(float hover) {
        return Style.modern() ? RenderUtil.lerpColor(0xFF191A1F, 0xFF202127, hover) : RenderUtil.lerpColor(0xBF140C1C, 0xD91E1229, hover);
    }

    public static int hoverWash(float hover) {
        return RenderUtil.withAlpha(0xFFFFFF, (Style.modern() ? 0.045f : 0.05f) * hover);
    }

    public static int navActiveLeft() {
        return Style.modern() ? Theme.accent(0x2E) : Theme.deep(0x66);
    }

    public static int navActiveRight() {
        return Style.modern() ? Theme.accent(0x14) : Theme.deep(0x26);
    }

    public static int quiet(float hover) {
        return Style.modern() ? RenderUtil.lerpColor(0x14FFFFFF, Theme.ACCENT, hover) : RenderUtil.lerpColor(0x26FFFFFF, Theme.ACCENT, hover);
    }

    public static int iconButton(float hover) {
        return Style.modern() ? RenderUtil.lerpColor(0x0FFFFFFF, Theme.accent(0x40), hover) : RenderUtil.lerpColor(0x1AFFFFFF, Theme.accent(0x4D), hover);
    }

    public static int scrollbar() {
        return pick(0x40FFFFFF, 0x2EFFFFFF);
    }

    public static int toggleOff() {
        return pick(0x33FFFFFF, 0x29FFFFFF);
    }

    public static int separator() {
        return pick(0x1AFFFFFF, 0x0FFFFFFF);
    }

    public static int tabPill() {
        return Style.modern() ? Theme.ACCENT : Theme.accent(0xCC);
    }

    public static int glass(float alpha, boolean top) {
        if (Style.modern()) {
            return RenderUtil.withAlpha(top ? 0x16171B : 0x131418, 0.96f * alpha);
        }
        return top ? RenderUtil.withAlpha(0x1A1124, 0.72f * alpha) : RenderUtil.withAlpha(0x0B0713, 0.8f * alpha);
    }

    public static int glassTopRight(float alpha) {
        return Style.modern() ? RenderUtil.withAlpha(0x16171B, 0.96f * alpha) : RenderUtil.withAlpha(0x140A1C, 0.7f * alpha);
    }
}
