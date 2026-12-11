package avira.modules;

import avira.ui.Theme;
import avira.ui.render.ImageTexture;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;

public final class Previews {

    private Previews() {
    }

    public static void icon(ImageTexture icon, float centerX, float centerY, float maxHeight, int barColor) {
        float size = Math.min(maxHeight * 0.6f, 26f * maxHeight / 50f);
        Icons.draw(icon, centerX, centerY - size * 0.15f, size, Theme.WHITE);
        float barWidth = size * 1.4f;
        RenderUtil.roundedRect(centerX - barWidth / 2f, centerY + size * 0.55f, barWidth, size * 0.1f, size * 0.05f, barColor);
    }
}
