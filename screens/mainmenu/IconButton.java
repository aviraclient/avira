package avira.screens.mainmenu;

import avira.ui.Theme;
import avira.ui.render.Icon;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;

public class IconButton extends GuiButton {

    private static final int DISC = 0x66100818;
    private static final int DISC_HOVER = 0xB3240E2E;
    private static final int RING = 0x26FFFFFF;
    private static final int ICON = 0xFFE88AD2;

    final Icon icon;
    final float centerX, centerY, diameter;
    final String tooltip;
    float reveal = 1f;

    private float hover;
    private long lastDraw;

    public IconButton(int id, Icon icon, float centerX, float centerY, float diameter, String tooltip) {
        super(id, (int) (centerX - diameter / 2f), (int) (centerY - diameter / 2f), (int) diameter, (int) diameter, "");
        this.icon = icon;
        this.centerX = centerX;
        this.centerY = centerY;
        this.diameter = diameter;
        this.tooltip = tooltip;
    }

    boolean isMouseInside(int mouseX, int mouseY) {
        float dx = mouseX - centerX;
        float dy = mouseY - centerY;
        float radius = diameter / 2f;
        return dx * dx + dy * dy <= radius * radius;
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
        hover += ((hovered ? 1f : 0f) - hover) * Math.min(1f, delta * 14f);

        float previousOpacity = RenderUtil.getOpacity();
        RenderUtil.setOpacity(previousOpacity * reveal);
        float radius = diameter / 2f;
        if (hover > 0.01f) {
            RenderUtil.glow(centerX, centerY, radius * 1.9f, RenderUtil.withAlpha(Theme.ACCENT, 0.3f * hover));
        }
        RenderUtil.circle(centerX, centerY, radius, RenderUtil.lerpColor(DISC, DISC_HOVER, hover));
        RenderUtil.ring(centerX, centerY, radius, 1f, RenderUtil.lerpColor(RING, Theme.ACCENT, hover));
        icon.draw(centerX, centerY, diameter * 0.56f, RenderUtil.lerpColor(ICON, 0xFFFFFFFF, hover), 1.9f);
        RenderUtil.setOpacity(previousOpacity);
    }
}
