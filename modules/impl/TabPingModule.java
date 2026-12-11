package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;

public class TabPingModule extends Module {

    private final BooleanSetting colored = bool("Color by ping", true);
    private final BooleanSetting suffix = bool("Show ms", false);

    public TabPingModule() {
        super("Tab Ping", "Shows ping as a number in the player list.", false);
    }

    public static int color(int ping) {
        if (ping < 0) {
            return 0xFFAAAAAA;
        }
        if (ping < 80) {
            return Theme.GOOD;
        }
        if (ping < 150) {
            return 0xFFB8E36C;
        }
        if (ping < 250) {
            return Theme.WARN;
        }
        return ping < 400 ? 0xFFFF9F5C : Theme.BAD;
    }

    public boolean draw(int width, int x, int y, NetworkPlayerInfo info) {
        int ping = info.getResponseTime();
        String text = ping < 0 ? "?" : ping + (suffix.get() ? "ms" : "");
        float scale = 0.75f;
        float textWidth = mc.fontRendererObj.getStringWidth(text) * scale;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + width - 1f - textWidth, y + 1.5f, 0f);
        GlStateManager.scale(scale, scale, 1f);
        mc.fontRendererObj.drawString(text, 0f, 0f, colored.get() ? color(ping) : 0xFFFFFFFF, true);
        GlStateManager.popMatrix();
        GlStateManager.color(1f, 1f, 1f, 1f);
        return true;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.TAB_PING, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
