package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.KeySetting;
import avira.modules.settings.TextSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.Minecraft;

public class AutoTextModule extends Module {

    private static final int SLOTS = 5;
    private static final long COOLDOWN = 1500L;

    private final KeySetting[] keys = new KeySetting[SLOTS];
    private final TextSetting[] messages = new TextSetting[SLOTS];
    private long lastSent;

    public AutoTextModule() {
        super("Auto Text", "Send a chat message or command with one key, like /l or gg.", false);
        String[] examples = { "gg", "/l", "/requeue", "/p list", "" };
        for (int i = 0; i < SLOTS; i++) {
            keys[i] = add(new KeySetting("Hotkey " + (i + 1)));
            messages[i] = text("Message " + (i + 1), examples[i], "Message or /command", 100);
        }
    }

    @Override
    public void onTick() {
        boolean inGame = mc.currentScreen == null && mc.thePlayer != null;
        for (int i = 0; i < SLOTS; i++) {
            if (!keys[i].pressed() || !inGame || messages[i].isEmpty()) {
                continue;
            }
            long now = Minecraft.getSystemTime();
            if (now - lastSent < COOLDOWN) {
                continue;
            }
            lastSent = now;
            mc.thePlayer.sendChatMessage(messages[i].get().trim());
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.named("forum"), centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
