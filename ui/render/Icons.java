package avira.ui.render;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.util.ResourceLocation;

public final class Icons {

    public static ImageTexture SINGLEPLAYER;
    public static ImageTexture MULTIPLAYER;
    public static ImageTexture SETTINGS;
    public static ImageTexture PROFILES;
    public static ImageTexture QUIT;
    public static ImageTexture CHEVRON;
    public static ImageTexture CHANGELOG;

    public static ImageTexture HOME;
    public static ImageTexture FRIENDS;
    public static ImageTexture CHAT;
    public static ImageTexture PARTY;
    public static ImageTexture COSMETICS;
    public static ImageTexture COSMETICS_LARGE;
    public static ImageTexture MODULES_LARGE;
    public static ImageTexture MENU_SETTINGS;
    public static ImageTexture EDIT_HUD;
    public static ImageTexture SEARCH;
    public static ImageTexture HEART;
    public static ImageTexture HEART_FILLED;
    public static ImageTexture EXPAND;
    public static ImageTexture CLOSE;
    public static ImageTexture BACK;
    public static ImageTexture OPTIONS;
    public static ImageTexture SPRINT;
    public static ImageTexture FULLBRIGHT;
    public static ImageTexture LOW_HEALTH;
    public static ImageTexture ZOOM;
    public static ImageTexture FREELOOK;
    public static ImageTexture SNAPLOOK;
    public static ImageTexture ANIMATIONS;
    public static ImageTexture HIT_COLOR;
    public static ImageTexture HIT_PARTICLES;
    public static ImageTexture HURT_CAM;
    public static ImageTexture TIME;
    public static ImageTexture MUSIC;
    public static ImageTexture LYRICS;
    public static ImageTexture OVERLAYS;
    public static ImageTexture HIT_SOUNDS;
    public static ImageTexture DURABILITY;
    public static ImageTexture AUTO_GG;
    public static ImageTexture MENTIONS;
    public static ImageTexture KILL_EFFECTS;
    public static ImageTexture BETTER_CHAT;
    public static ImageTexture TAB_PING;
    public static ImageTexture BOSS_BAR;
    public static ImageTexture DAMAGE_TINT;
    public static ImageTexture EFFECT_WARNINGS;
    public static ImageTexture FPS_BOOST;
    public static ImageTexture HIDE_PLAYERS;
    public static ImageTexture PARTY_ALERTS;
    public static ImageTexture REFILL;
    public static ImageTexture SCREENSHOT;
    public static ImageTexture TRAILS;
    public static ImageTexture QP_BEDWARS;
    public static ImageTexture QP_SKYWARS;
    public static ImageTexture QP_DUELS;
    public static ImageTexture QP_MURDER;
    public static ImageTexture QP_TNT;
    public static ImageTexture QP_BUILD;
    public static ImageTexture EMOTES;
    public static ImageTexture ANTICHEAT;
    public static ImageTexture GLINT;
    public static ImageTexture ITEM_PHYSICS;
    public static ImageTexture ITEM_POSITION;
    public static ImageTexture HIT_FIX;
    public static ImageTexture MOTION_BLUR;
    public static ImageTexture SMOOTH_HOTBAR;
    public static ImageTexture ITEM_TAGS;
    public static ImageTexture MENU_BLUR;

    private static final Map<String, ImageTexture> NAMED = new HashMap<String, ImageTexture>();
    private static boolean loaded;

    private Icons() {
    }

    public static void load() {
        if (loaded) {
            return;
        }
        SINGLEPLAYER = load("sports_esports");
        MULTIPLAYER = load("public");
        SETTINGS = load("settings");
        PROFILES = load("person");
        QUIT = load("logout");
        CHEVRON = load("chevron_right");
        CHANGELOG = load("history");

        HOME = load("home");
        FRIENDS = load("group");
        CHAT = load("chat");
        PARTY = load("groups");
        COSMETICS = load("checkroom");
        COSMETICS_LARGE = load("checkroom");
        MODULES_LARGE = load("extension");
        MENU_SETTINGS = load("settings");
        EDIT_HUD = load("dashboard_customize");
        SEARCH = load("search");
        HEART = load("favorite_border");
        HEART_FILLED = load("favorite_filled");
        EXPAND = load("expand_more");
        CLOSE = load("close");
        BACK = load("arrow_back");
        OPTIONS = load("tune");
        SPRINT = load("directions_run");
        FULLBRIGHT = load("light_mode");
        LOW_HEALTH = load("heart_broken");
        ZOOM = load("zoom_in");
        FREELOOK = load("360");
        SNAPLOOK = load("cameraswitch");
        ANIMATIONS = load("animation");
        HIT_COLOR = load("format_color_fill");
        HIT_PARTICLES = load("auto_awesome");
        HURT_CAM = load("videocam_off");
        TIME = load("schedule");
        MUSIC = load("music_note_filled");
        LYRICS = load("lyrics");
        OVERLAYS = load("layers");
        HIT_SOUNDS = load("volume_up");
        DURABILITY = load("build");
        AUTO_GG = load("emoji_events");
        MENTIONS = load("notifications_active");
        KILL_EFFECTS = load("bolt");
        BETTER_CHAT = load("forum");
        TAB_PING = load("network_check");
        BOSS_BAR = load("visibility_off");
        DAMAGE_TINT = load("invert_colors");
        EFFECT_WARNINGS = load("hourglass_bottom");
        FPS_BOOST = load("speed");
        HIDE_PLAYERS = load("person_off");
        PARTY_ALERTS = load("group_add");
        REFILL = load("autorenew");
        SCREENSHOT = load("screenshot");
        TRAILS = load("gesture");
        QP_BEDWARS = load("bed");
        QP_SKYWARS = load("cloud");
        QP_DUELS = load("sports_martial_arts");
        QP_MURDER = load("theater_comedy");
        QP_TNT = load("whatshot");
        QP_BUILD = load("construction");
        EMOTES = load("mood");
        ANTICHEAT = load("gpp_maybe");
        GLINT = load("flare");
        ITEM_PHYSICS = load("inventory_2");
        ITEM_POSITION = load("open_with");
        HIT_FIX = load("my_location");
        MOTION_BLUR = load("blur_on");
        SMOOTH_HOTBAR = load("view_week");
        ITEM_TAGS = load("label");
        MENU_BLUR = load("blur_circular");
        loaded = true;
    }

    public static ImageTexture named(String name) {
        if (!NAMED.containsKey(name)) {
            NAMED.put(name, load(name));
        }
        return NAMED.get(name);
    }

    public static void draw(ImageTexture icon, float centerX, float centerY, float size, int color) {
        if (icon != null) {
            icon.draw(centerX - size / 2f, centerY - size / 2f, size, size, color);
        }
    }

    private static ImageTexture load(String name) {
        return ImageTexture.load(new ResourceLocation("aviraclient/icons/" + name + ".png"));
    }
}
