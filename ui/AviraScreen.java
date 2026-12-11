package avira.ui;

import avira.ui.font.AviraFont;
import avira.ui.font.Fonts;
import avira.ui.font.Fonts.Face;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;

public abstract class AviraScreen extends GuiScreen {

    protected float u;
    protected int scaleFactor;
    private long openedAt;
    private long lastFrame;

    @Override
    public void initGui() {
        scaleFactor = new ScaledResolution(mc).getScaleFactor();
        u = Math.min(width / 960f, height / 540f);
        if (openedAt == 0L) {
            openedAt = Minecraft.getSystemTime();
        }
    }

    protected float frameDelta() {
        long now = Minecraft.getSystemTime();
        float delta = lastFrame == 0L ? 1f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        return delta;
    }

    protected float appear(float delay, float duration) {
        float t = (Minecraft.getSystemTime() - openedAt - delay) / duration;
        t = t < 0f ? 0f : t > 1f ? 1f : t;
        float inverse = 1f - t;
        return 1f - inverse * inverse * inverse;
    }

    protected AviraFont font(Face face, float size) {
        return Fonts.get(face, size * u, scaleFactor);
    }

    protected float cx(float ref) {
        return width / 2f + (ref - 480f) * u;
    }

    protected float cy(float ref) {
        return height / 2f + (ref - 270f) * u;
    }

    protected float px() {
        return 1f / scaleFactor;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
