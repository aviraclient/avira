package avira.screens.menu;

import java.io.IOException;

import avira.ui.AviraScreen;
import avira.ui.Theme;
import avira.ui.Widgets;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts.Face;
import avira.ui.render.ImageTexture;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;
import net.minecraft.client.gui.GuiScreen;

public class ComingSoonScreen extends AviraScreen {

    private final GuiScreen parent;
    private final String title;
    private final ImageTexture icon;
    private float backHover;

    public ComingSoonScreen(GuiScreen parent, String title, ImageTexture icon) {
        this.parent = parent;
        this.title = title;
        this.icon = icon;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        float delta = frameDelta();
        float in = appear(0f, 350f);
        RenderUtil.setOpacity(in);
        RenderUtil.rect(0, 0, width, height, 0xA607040C);
        RenderUtil.glow(width / 2f, height / 2f, 280f * u, 0x8C07040C);

        float cardWidth = 250f * u;
        float cardHeight = 200f * u;
        float x = cx(480f) - cardWidth / 2f;
        float y = cy(270f) - cardHeight / 2f + (1f - in) * 10f * u;
        Widgets.glass(x, y, cardWidth, cardHeight, 12f * u, 1f);

        float iconY = y + 52f * u;
        float breathe = 0.9f + 0.1f * (float) Math.sin(System.currentTimeMillis() / 700.0);
        RenderUtil.glow(cx(480f), iconY, 46f * u * breathe, Theme.accent(0x66));
        RenderUtil.circle(cx(480f), iconY, 25f * u, 0xCC1A0E24);
        RenderUtil.ring(cx(480f), iconY, 25f * u, Math.max(1f, 0.8f * u * scaleFactor), Theme.accent(0x80));
        Icons.draw(icon, cx(480f), iconY, 30f * u, Theme.ACCENT_SOFT);

        font(Face.SEMIBOLD, 14f).draw(title, cx(480f), y + 98f * u, Theme.WHITE, 0.02f, Align.CENTER);
        float chipWidth = font(Face.SEMIBOLD, 6f).getWidth("COMING SOON", 0.16f) + 14f * u;
        float chipY = y + 113f * u;
        RenderUtil.roundedRect(cx(480f) - chipWidth / 2f, chipY, chipWidth, 12f * u, 6f * u, Theme.accent(0x33));
        RenderUtil.roundedOutline(cx(480f) - chipWidth / 2f, chipY, chipWidth, 12f * u, 6f * u, px(), Theme.accent(0x80));
        font(Face.SEMIBOLD, 6f).draw("COMING SOON", cx(480f), chipY + 6f * u, Theme.ACCENT_SOFT, 0.16f, Align.CENTER);
        font(Face.REGULAR, 7.5f).draw("We're still working on this. Check back soon!", cx(480f), y + 141f * u, Theme.MUTED, 0f, Align.CENTER);

        backHover = Widgets.approach(backHover, overBack(mouseX, mouseY) ? 1f : 0f, delta, 14f);
        float bx = cx(480f) - 40f * u;
        float by = y + 160f * u;
        RenderUtil.roundedRect(bx, by, 80f * u, 22f * u, 6f * u, RenderUtil.lerpColor(0x26FFFFFF, Theme.ACCENT, backHover));
        Icons.draw(Icons.BACK, bx + 18f * u, by + 11f * u, 11f * u, Theme.WHITE);
        font(Face.SEMIBOLD, 8f).draw("Back", bx + 46f * u, by + 11f * u, Theme.WHITE, 0.02f, Align.CENTER);
        RenderUtil.setOpacity(1f);
    }

    private boolean overBack(int mouseX, int mouseY) {
        float y = cy(270f) - 100f * u;
        return Widgets.inside(mouseX, mouseY, cx(480f) - 40f * u, y + 160f * u, 80f * u, 22f * u);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0 && overBack(mouseX, mouseY)) {
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1) {
            mc.displayGuiScreen(parent);
        }
    }
}
