package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.Minecraft;

public class AutoGGModule extends Module {

    private static final String[] GAME_END = { "1st Killer - ", "1st Place - ", "Winner: ", " - Damage Dealt - ", "Winning Team -",
            "1st - ", "Reward Summary", "WINNER!", "Top Survivors", "Winners - " };
    private static final String GAME_START = "The game starts in 1 second!";
    private static final long COOLDOWN = 10000L;

    private final ModeSetting message = mode("Message", "gg", "GG", "gg wp", "Good game");
    private final NumberSetting delay = number("Delay", 0f, 3f, 0.5f, 1f, " s");
    private final BooleanSetting allChat = bool("Send in all chat", true);
    private final BooleanSetting goodLuck = bool("Say gl when a game starts", false);

    private String pending;
    private long sendAt;
    private long lastSent;

    public AutoGGModule() {
        super("Auto GG", "Says gg for you when a game ends.", false);
    }

    @Override
    public void onChat(String text) {
        long now = Minecraft.getSystemTime();
        if (goodLuck.get() && text.contains(GAME_START)) {
            queue("gl", now);
            return;
        }
        for (String marker : GAME_END) {
            if (text.contains(marker)) {
                queue(message.get(), now);
                return;
            }
        }
    }

    private void queue(String text, long now) {
        if (pending != null || now - lastSent < COOLDOWN) {
            return;
        }
        pending = text;
        sendAt = now + (long) (delay.get() * 1000f);
    }

    @Override
    public void onTick() {
        if (pending == null || Minecraft.getSystemTime() < sendAt) {
            return;
        }
        if (mc.thePlayer != null) {
            mc.thePlayer.sendChatMessage((allChat.get() ? "/achat " : "") + pending);
            lastSent = Minecraft.getSystemTime();
        }
        pending = null;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.AUTO_GG, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
