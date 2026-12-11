package avira.modules.impl;

import java.util.Locale;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.ServerMessages;
import avira.modules.Sounds;
import avira.modules.Toasts;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;

public class PartyAlertsModule extends Module {

    private final BooleanSetting parties = bool("Party invites", true);
    private final BooleanSetting friends = bool("Friend requests", true);
    private final BooleanSetting duels = bool("Duel requests", true);
    private final ModeSetting sound = mode("Sound", Sounds.NAMES);

    public PartyAlertsModule() {
        super("Party Alerts", "Pings you for party, friend and duel invites.", false);
    }

    @Override
    public void onChat(String text) {
        if (ServerMessages.isChat(text)) {
            return;
        }
        String t = text.trim();
        if (parties.get() && t.contains("has invited you to join their party")) {
            alert("PARTY", t);
        } else if (friends.get() && t.startsWith("Friend request from")) {
            alert("FRIEND", t);
        } else if (duels.get() && (t.contains("has invited you to") && t.contains("Duel") || t.contains("sent you a duel request")
                || t.contains("has sent you a") && t.toLowerCase(Locale.ROOT).contains("duel"))) {
            alert("DUEL", t);
        }
    }

    private void alert(String label, String message) {
        Toasts.show(label, message, Theme.ACCENT, 5000L);
        Sounds.play(sound.get(), 0.8f, 1.1f);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.PARTY_ALERTS, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
