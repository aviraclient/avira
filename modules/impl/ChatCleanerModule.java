package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;

public class ChatCleanerModule extends Module {

    private final BooleanSetting lobbyJoins = bool("Hide lobby join messages", true);
    private final BooleanSetting mysteryBoxes = bool("Hide mystery box and ticket spam", true);
    private final BooleanSetting watchdog = bool("Hide Watchdog announcements", true);
    private final BooleanSetting ads = bool("Hide store and rank adverts", true);
    private final BooleanSetting separators = bool("Hide separator lines", false);
    private final BooleanSetting blankLines = bool("Hide blank lines", false);

    private long watchdogUntil;

    public ChatCleanerModule() {
        super("Chat Cleaner", "Hides Hypixel lobby spam and announcements.", false);
    }

    public boolean hides(String text) {
        String t = text.trim();
        if (blankLines.get() && t.isEmpty()) {
            return true;
        }
        if (separators.get() && !t.isEmpty() && t.replace("-", "").replace("=", "").replace("\u25AC", "").trim().isEmpty()) {
            return true;
        }
        if (lobbyJoins.get() && (t.endsWith("joined the lobby!") || t.endsWith("the lobby! <<<") || t.contains(" slid into the lobby!")
                || t.contains(" spooked into the lobby!") || t.contains(" jumped into the lobby!"))) {
            return true;
        }
        if (mysteryBoxes.get() && (t.contains("Mystery Box") || t.contains("found a") && t.contains("Mystery") || t.startsWith("[Ticket Machine]"))) {
            return true;
        }
        if (watchdog.get()) {
            long now = System.currentTimeMillis();
            if (t.startsWith("[WATCHDOG ANNOUNCEMENT]")) {
                watchdogUntil = now + 1000L;
                return true;
            }
            if (now < watchdogUntil && (t.startsWith("Watchdog has banned") || t.startsWith("Staff have banned") || t.startsWith("Blacklisted modifications"))) {
                return true;
            }
        }
        return ads.get() && (t.contains("store.hypixel.net") || t.contains("Visit the Store") || t.contains("Upgrade to") && t.contains("RANK"));
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.CHAT, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
