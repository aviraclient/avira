package avira.modules.impl;

import avira.ui.Theme;
import avira.modules.Module;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;

public class LowHealthWarningModule extends Module {

    private static final int RED = 0xFF2B3B;

    private final NumberSetting threshold = number("Warn at", 1f, 10f, 0.5f, 4f, " hearts");
    private final NumberSetting intensity = number("Intensity", 10f, 100f, 5f, 60f, "%");
    private final BooleanSetting pulse = bool("Pulse", true);

    public LowHealthWarningModule() {
        super("Low Health Warning", "Glows red around the screen when you're low on health.", false);
    }

    @Override
    public void onRender2D(int width, int height, float partialTicks) {
        if (mc.thePlayer == null || mc.thePlayer.isDead || mc.thePlayer.capabilities.isCreativeMode) {
            return;
        }
        float health = mc.thePlayer.getHealth();
        float limit = threshold.get() * 2f;
        if (health <= 0f || health > limit) {
            return;
        }
        float severity = 1f - health / limit * 0.6f;
        float beat = pulse.get() ? 0.75f + 0.25f * (float) Math.sin(Minecraft.getSystemTime() / 180.0) : 1f;
        int edge = RenderUtil.withAlpha(RED, Math.min(1f, intensity.get() / 100f * severity * beat));
        int clear = RED;
        float depth = Math.min(width, height) * 0.22f;
        RenderUtil.gradientV(0, 0, width, depth, edge, clear & 0xFFFFFF);
        RenderUtil.gradientV(0, height - depth, width, height, clear & 0xFFFFFF, edge);
        RenderUtil.gradientH(0, 0, depth, height, edge, clear & 0xFFFFFF);
        RenderUtil.gradientH(width - depth, 0, width, height, clear & 0xFFFFFF, edge);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        float w = maxWidth, h = maxHeight * 1.15f;
        float x = centerX - w / 2f, y = centerY - h / 2f;
        float beat = 0.75f + 0.25f * (float) Math.sin(Minecraft.getSystemTime() / 180.0);
        int edge = RenderUtil.withAlpha(RED, 0.55f * beat);
        float depth = Math.min(w, h) * 0.35f;
        RenderUtil.gradientV(x, y, x + w, y + depth, edge, RED & 0xFFFFFF);
        RenderUtil.gradientV(x, y + h - depth, x + w, y + h, RED & 0xFFFFFF, edge);
        RenderUtil.gradientH(x, y, x + depth, y + h, edge, RED & 0xFFFFFF);
        RenderUtil.gradientH(x + w - depth, y, x + w, y + h, RED & 0xFFFFFF, edge);
        float size = Math.min(maxHeight * 0.5f, 24f * maxHeight / 50f) * (0.95f + 0.05f * beat);
        Icons.draw(Icons.LOW_HEALTH, centerX, centerY, size, Theme.BAD);
    }
}
