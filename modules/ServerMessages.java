package avira.modules;

import java.util.Locale;

public final class ServerMessages {

    private static final String[] GAME_START = { "The game starts in 1 second!", "Protect your bed and destroy the enemy beds.",
            "The match has started!", "Match started!", "The game has started!", "The fight has begun!", "Duel started!", "Fight!" };
    private static final String[] GAME_END = { "1st Killer - ", "1st Place - ", "Winner: ", " - Damage Dealt - ", "Winning Team -",
            "1st - ", "Reward Summary", "WINNER!", "Top Survivors", "Winners - ", "Match ended", "won the match", "won the duel" };
    private static final String[] SERVER_LABELS = { "winner", "loser", "1st", "2nd", "3rd", "winning", "killer", "kills", "map", "mode",
            "team", "elo", "opponent", "duration", "your ", "reward", "tokens", "coins", "experience" };

    private ServerMessages() {
    }

    public static boolean isGameStart(String text) {
        String trimmed = text.trim();
        for (String marker : GAME_START) {
            if (trimmed.equals(marker) || marker.length() > 8 && trimmed.contains(marker)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isGameEnd(String text) {
        for (String marker : GAME_END) {
            if (text.contains(marker)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isWinnerLine(String text) {
        return text.toLowerCase(Locale.ROOT).contains("winner") || text.contains("won the match") || text.contains("won the duel");
    }

    public static boolean isChat(String text) {
        int colon = text.indexOf(": ");
        if (colon <= 0 || colon >= 48) {
            return false;
        }
        String speaker = text.substring(0, colon).trim().toLowerCase(Locale.ROOT);
        for (String label : SERVER_LABELS) {
            if (speaker.startsWith(label)) {
                return false;
            }
        }
        return true;
    }
}
