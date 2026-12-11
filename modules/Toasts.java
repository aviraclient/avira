package avira.modules;

import avira.ClientSettings;
import avira.ui.Style;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts;
import avira.ui.font.Fonts.Face;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;

public final class Toasts {

    private static String label;
    private static String message;
    private static int color;
    private static long shownAt;
    private static long duration;

    private Toasts() {
    }

    public static void show(String toastLabel, String toastMessage, int toastColor, long toastDuration) {
        label = toastLabel;
        message = toastMessage.length() > 80 ? toastMessage.substring(0, 77) + "..." : toastMessage;
        color = toastColor;
        duration = toastDuration;
        shownAt = Minecraft.getSystemTime();
    }

    public static void render(int width, int height) {
        if (message == null || !ClientSettings.get().popups.get()) {
            return;
        }
        long age = Minecraft.getSystemTime() - shownAt;
        if (age > duration) {
            message = null;
            return;
        }
        float alpha = age < 200L ? age / 200f : age > duration - 500L ? (duration - age) / 500f : 1f;
        float slide = age < 250L ? (1f - age / 250f) * 8f : 0f;
        RenderUtil.setOpacity(alpha);
        draw(label, message, color, width / 2f, height * 0.12f - slide);
        RenderUtil.setOpacity(1f);
    }

    public static void draw(String toastLabel, String toastMessage, int toastColor, float centerX, float centerY) {
        int scaleFactor = RenderUtil.scaleFactor();
        AviraFont labelFont = Fonts.get(Face.SEMIBOLD, 7f, scaleFactor);
        AviraFont textFont = Fonts.get(Face.REGULAR, 7.5f, scaleFactor);
        float labelWidth = labelFont.getWidth(toastLabel, 0.1f);
        float w = labelWidth + textFont.getWidth(toastMessage, 0f) + 26f;
        float h = 18f;
        float x = centerX - w / 2f;
        if (Style.modern()) {
            RenderUtil.shadow(x, centerY - h / 2f + 1.5f, w, h, h / 2f, 6f, 0x40000000);
        }
        RenderUtil.roundedRect(x, centerY - h / 2f, w, h, h / 2f, RenderUtil.withAlpha(Style.modern() ? 0x111216 : 0x140A1E, Style.modern() ? 0.92f : 0.88f));
        RenderUtil.roundedOutline(x, centerY - h / 2f, w, h, h / 2f, 1f / scaleFactor, RenderUtil.withAlpha(toastColor, 0.75f));
        RenderUtil.roundedRect(x + 4f, centerY - 5f, labelWidth + 10f, 10f, 5f, toastColor);
        labelFont.draw(toastLabel, x + 9f, centerY, 0xFFFFFFFF, 0.1f, Align.LEFT);
        textFont.draw(toastMessage, x + labelWidth + 19f, centerY, 0xFFFFFFFF, 0f, Align.LEFT);
    }
}
