package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.Minecraft;

public class SmoothChatModule extends Module {

    private static final float LINE = 9f;

    private final NumberSetting speed = number("Slide time", 50f, 400f, 25f, 150f, " ms");

    private long addedAt;

    public SmoothChatModule() {
        super("Smooth Chat", "New chat messages slide in instead of popping up.", false);
    }

    public void lineAdded() {
        addedAt = Minecraft.getSystemTime();
    }

    public float offset() {
        float t = (Minecraft.getSystemTime() - addedAt) / speed.get();
        if (t >= 1f) {
            return 0f;
        }
        float eased = 1f - (1f - t) * (1f - t) * (1f - t);
        return LINE * (1f - eased);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.CHAT, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
