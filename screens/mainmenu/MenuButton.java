package avira.screens.mainmenu;

import avira.ui.Theme;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.render.ImageTexture;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;

public class MenuButton extends GuiButton {

    private static final int FILL_TOP = 0xB81A1124;
    private static final int FILL_BOTTOM = 0xC70B0713;
    private static final int FOCUS_RIGHT = 0xC7180C24;
    private static final int SHEEN = 0x1AFFFFFF;
    private static final int BORDER = 0x2BFFFFFF;
    private static final int ICON = 0xFFD861BD;
    private static final int ICON_FOCUSED = 0xFFFF8ADF;
    private static final int LABEL = 0xFFE3DAEB;
    private static final int CHEVRON = 0xFF8F859C;

    private final ImageTexture icon;
    private final float left, top, boxWidth, boxHeight;
    private final float u;

    AviraFont font;
    boolean focused;
    float reveal = 1f;

    private float highlight;
    private long lastDraw;

    public MenuButton(int id, String label, ImageTexture icon, float x, float y, float width, float height, float u) {
        super(id, (int) x, (int) y, (int) width, (int) height, label);
        this.icon = icon;
        this.left = x;
        this.top = y;
        this.boxWidth = width;
        this.boxHeight = height;
        this.u = u;
    }

    boolean isMouseInside(int mouseX, int mouseY) {
        return mouseX >= left && mouseX < left + boxWidth && mouseY >= top && mouseY < top + boxHeight;
    }

    @Override
    public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
        return enabled && visible && reveal > 0.5f && isMouseInside(mouseX, mouseY);
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY) {
        if (!visible || reveal <= 0f) {
            return;
        }
        hovered = isMouseInside(mouseX, mouseY);

        long now = Minecraft.getSystemTime();
        float delta = lastDraw == 0L ? 1f : Math.min(0.1f, (now - lastDraw) / 1000f);
        lastDraw = now;
        highlight += ((focused ? 1f : 0f) - highlight) * Math.min(1f, delta * 14f);
        float t = highlight;

        float previousOpacity = RenderUtil.getOpacity();
        RenderUtil.setOpacity(previousOpacity * reveal);

        float y = top + (1f - reveal) * 12f * u;
        float right = left + boxWidth;
        float middle = y + boxHeight / 2f;
        float radius = 3f * u;

        if (t > 0.01f) {
            for (int i = 1; i <= 4; i++) {
                float spread = i * 1.3f * u;
                int glow = RenderUtil.withAlpha(Theme.ACCENT, 0.12f * t * (5 - i) / 4f);
                RenderUtil.roundedOutline(left - spread, y - spread, boxWidth + spread * 2f, boxHeight + spread * 2f,
                        radius + spread, 1.3f * u, glow);
            }
        }

        int topLeft = RenderUtil.lerpColor(FILL_TOP, Theme.deep(0xD6), t);
        int topRight = RenderUtil.lerpColor(FILL_TOP, FOCUS_RIGHT, t);
        int bottomLeft = RenderUtil.lerpColor(FILL_BOTTOM, Theme.deep(0xD6), t * 0.8f);
        int bottomRight = RenderUtil.lerpColor(FILL_BOTTOM, FOCUS_RIGHT, t * 0.8f);
        RenderUtil.roundedRectGradient(left, y, boxWidth, boxHeight, radius, topLeft, topRight, bottomRight, bottomLeft);
        float hairline = RenderUtil.snap(0.5f * u);
        RenderUtil.gradientH(left + radius, y + hairline, right - radius, y + hairline * 2f, SHEEN, 0x00FFFFFF);
        RenderUtil.roundedOutline(left, y, boxWidth, boxHeight, radius, RenderUtil.snap((0.6f + 0.5f * t) * u),
                RenderUtil.lerpColor(BORDER, Theme.ACCENT, t));

        if (t > 0.01f) {
            float barHeight = boxHeight * 0.46f * t;
            float barWidth = 2.2f * u;
            RenderUtil.roundedRect(left + 5f * u, middle - barHeight / 2f, barWidth, barHeight, barWidth / 2f,
                    RenderUtil.withAlpha(Theme.ACCENT, t));
        }

        float iconX = left + 25.8f * u;
        if (t > 0.01f) {
            RenderUtil.glow(iconX, middle, 15f * u, RenderUtil.withAlpha(Theme.ACCENT, 0.32f * t));
        }
        Icons.draw(icon, iconX, middle, 19f * u, RenderUtil.lerpColor(ICON, ICON_FOCUSED, t));
        if (font != null) {
            font.draw(displayString, left + (49.9f + 2f * t) * u, middle, RenderUtil.lerpColor(LABEL, 0xFFFFFFFF, t),
                    0.01f, Align.LEFT);
        }
        Icons.draw(Icons.CHEVRON, right - (20.1f - 3f * t) * u, middle, 14f * u, RenderUtil.lerpColor(CHEVRON, 0xFFFFFFFF, t));

        RenderUtil.setOpacity(previousOpacity);
    }
}
