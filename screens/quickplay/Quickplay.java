package avira.screens.quickplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import avira.ui.render.ImageTexture;
import avira.ui.render.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public final class Quickplay {

    public static final class Game {
        private final String name;
        private final String command;

        Game(String name, String command) {
            this.name = name;
            this.command = command;
        }

        public String getName() {
            return name;
        }

        public String getCommand() {
            return command;
        }
    }

    public static final class Group {
        private final String name;
        private final String iconName;
        private final List<Game> games = new ArrayList<Game>();

        Group(String name, String iconName) {
            this.name = name;
            this.iconName = iconName;
        }

        Group play(String gameName, String mode) {
            games.add(new Game(gameName, "/play " + mode));
            return this;
        }

        Group command(String gameName, String command) {
            games.add(new Game(gameName, command));
            return this;
        }

        public String getName() {
            return name;
        }

        public ImageTexture getIcon() {
            Icons.load();
            if (iconName.equals("bed")) {
                return Icons.QP_BEDWARS;
            }
            if (iconName.equals("cloud")) {
                return Icons.QP_SKYWARS;
            }
            if (iconName.equals("duels")) {
                return Icons.QP_DUELS;
            }
            if (iconName.equals("murder")) {
                return Icons.QP_MURDER;
            }
            if (iconName.equals("tnt")) {
                return Icons.QP_TNT;
            }
            if (iconName.equals("build")) {
                return Icons.QP_BUILD;
            }
            if (iconName.equals("home")) {
                return Icons.HOME;
            }
            return Icons.SINGLEPLAYER;
        }

        public List<Game> getGames() {
            return Collections.unmodifiableList(games);
        }
    }

    private static final List<Group> GROUPS = new ArrayList<Group>();
    private static Game last;

    static {
        GROUPS.add(new Group("Bed Wars", "bed").play("Solo", "bedwars_eight_one").play("Doubles", "bedwars_eight_two")
                .play("3v3v3v3", "bedwars_four_three").play("4v4v4v4", "bedwars_four_four").play("4v4", "bedwars_two_four"));
        GROUPS.add(new Group("SkyWars", "cloud").play("Solo Normal", "solo_normal").play("Solo Insane", "solo_insane")
                .play("Teams Normal", "teams_normal").play("Teams Insane", "teams_insane"));
        GROUPS.add(new Group("Duels", "duels").play("Classic", "duels_classic_duel").play("Sumo", "duels_sumo_duel")
                .play("Bridge", "duels_bridge_duel").play("UHC", "duels_uhc_duel").play("OP", "duels_op_duel")
                .play("Combo", "duels_combo_duel").play("Bow", "duels_bow_duel").play("NoDebuff", "duels_potion_duel")
                .play("SkyWars", "duels_sw_duel").play("Boxing", "duels_boxing_duel").play("Blitz", "duels_blitz_duel")
                .play("Parkour", "duels_parkour_eight"));
        GROUPS.add(new Group("Murder Mystery", "murder").play("Classic", "murder_classic").play("Double Up", "murder_double_up")
                .play("Assassins", "murder_assassins"));
        GROUPS.add(new Group("TNT Games", "tnt").play("TNT Run", "tnt_tntrun").play("PVP Run", "tnt_pvprun")
                .play("Bow Spleef", "tnt_bowspleef").play("TNT Tag", "tnt_tntag"));
        GROUPS.add(new Group("Build Battle", "build").play("Solo", "build_battle_solo_normal").play("Teams", "build_battle_teams_normal")
                .play("Guess the Build", "build_battle_guess_the_build"));
        GROUPS.add(new Group("More games", "more").play("The Pit", "pit").play("UHC Solo", "uhc_solo").play("Mega Walls", "mw_standard")
                .command("SkyBlock", "/skyblock"));
        GROUPS.add(new Group("Lobbies", "home").command("Main", "/lobby").command("Bed Wars", "/lobby bedwars")
                .command("SkyWars", "/lobby skywars").command("Duels", "/lobby duels").command("Murder Mystery", "/lobby murder")
                .command("Arcade", "/lobby arcade"));
    }

    private Quickplay() {
    }

    public static List<Group> groups() {
        return Collections.unmodifiableList(GROUPS);
    }

    public static Game last() {
        return last;
    }

    public static boolean onHypixel() {
        ServerData server = Minecraft.getMinecraft().getCurrentServerData();
        return server != null && server.serverIP != null && server.serverIP.toLowerCase(Locale.ROOT).contains("hypixel");
    }

    public static void join(Game game) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) {
            return;
        }
        mc.thePlayer.sendChatMessage(game.getCommand());
        if (game.getCommand().startsWith("/play ")) {
            last = game;
        }
    }

    public static String lastLabel() {
        if (last == null) {
            return null;
        }
        for (Group group : GROUPS) {
            if (group.games.contains(last)) {
                return group.name + " " + last.name;
            }
        }
        return last.name;
    }
}
