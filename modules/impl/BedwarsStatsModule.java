package avira.modules.impl;

import java.util.ArrayList;
import java.util.List;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;

public class BedwarsStatsModule extends TextModule {

    private static final String GAME_START = "Protect your bed and destroy the enemy beds.";
    private static final String FINAL_KILL = " FINAL KILL!";

    private final BooleanSetting showDeaths = bool("Show deaths", true);
    private final BooleanSetting hideOutsideGame = bool("Hide until a game starts", false);

    private int kills, finalKills, beds, deaths;
    private boolean inGame;

    public BedwarsStatsModule() {
        super("Bedwars Stats", "Your kills, finals and beds this game.", false, 0.01f, 0.6f);
    }

    @Override
    public void onChat(String message) {
        String me = mc.thePlayer == null ? null : mc.thePlayer.getName();
        if (me == null) {
            return;
        }
        String text = message.trim();
        if (text.equals(GAME_START)) {
            kills = finalKills = beds = deaths = 0;
            inGame = true;
            return;
        }
        if (text.startsWith("BED DESTRUCTION")) {
            if (text.endsWith(" " + me + "!")) {
                beds++;
            }
            return;
        }
        if (text.contains(":")) {
            return;
        }
        boolean isFinal = text.endsWith(FINAL_KILL);
        String body = isFinal ? text.substring(0, text.length() - FINAL_KILL.length()) : text;
        if (!body.endsWith(".")) {
            return;
        }
        if (body.startsWith(me + " ")) {
            deaths++;
        } else if (body.endsWith(" " + me + ".")) {
            if (isFinal) {
                finalKills++;
            } else {
                kills++;
            }
        }
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && (inGame || !hideOutsideGame.get());
    }

    @Override
    protected List<String[]> entries(boolean preview) {
        List<String[]> entries = new ArrayList<String[]>();
        entries.add(new String[] { "Kills", String.valueOf(preview ? 4 : kills) });
        entries.add(new String[] { "Finals", String.valueOf(preview ? 2 : finalKills) });
        entries.add(new String[] { "Beds", String.valueOf(preview ? 1 : beds) });
        if (showDeaths.get()) {
            entries.add(new String[] { "Deaths", String.valueOf(preview ? 1 : deaths) });
        }
        return entries;
    }
}
