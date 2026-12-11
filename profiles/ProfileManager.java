package avira.profiles;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import avira.AviraClient;
import avira.ClientSettings;
import avira.event.EventTarget;
import avira.event.impl.EventClientTick;
import avira.modules.Module;
import avira.modules.ModuleManager;
import avira.modules.Toasts;
import avira.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.util.EnumChatFormatting;

public final class ProfileManager {

    public static final String DEFAULT = "Default";
    public static final int MAX_NAME = 20;
    private static final int PRESETS_VERSION = 1;
    private static final int CHECK_EVERY = 40;
    private static final ProfileManager INSTANCE = new ProfileManager();

    private static final List<String> COMMON = Arrays.asList("FPS Display", "CPS Display", "Keystrokes", "Armor Status", "Hit Fix",
            "Toggle Sprint", "Zoom", "Freelook", "Tab Ping", "Discord Presence", "Direction HUD");
    private static final List<String> BASIC = Arrays.asList("Coordinates", "Potion Effects", "Smooth Hotbar", "Smooth Chat");
    private static final List<String> BEDWARS = Arrays.asList("Bed Alerts", "Bedwars Resources", "Bedwars Stats", "Block Counter",
            "Team Upgrades", "TNT Countdown", "Void Warning", "Game Start Alert", "Game Timer", "Auto GG", "Chat Cleaner",
            "Hide Boss Bar", "Lobby Protection", "Hotbar Lock", "Fall Warning");

    public static final class Profile {
        String name;
        String match;

        Profile(String name, String match) {
            this.name = name;
            this.match = match;
        }

        public String getName() {
            return name;
        }

        public String getMatch() {
            return match;
        }
    }

    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<Profile> profiles = new ArrayList<Profile>();
    private final Map<String, Integer> counts = new HashMap<String, Integer>();
    private String active = DEFAULT;
    private String base = DEFAULT;
    private boolean loaded;
    private int ticks;
    private String lastContext = "";

    private ProfileManager() {
    }

    public static ProfileManager get() {
        return INSTANCE;
    }

    private File dir() {
        return new File(new File(mc.mcDataDir, "avira"), "profiles");
    }

    private File index() {
        return new File(dir(), "index.json");
    }

    private File fileFor(String name) {
        return new File(dir(), name.replaceAll("[^A-Za-z0-9 _-]", "_") + ".json");
    }

    private ModuleManager modules() {
        return AviraClient.getInstance.getModuleManager;
    }

    public void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        int presets = 0;
        if (index().isFile()) {
            try (Reader reader = new InputStreamReader(new FileInputStream(index()), StandardCharsets.UTF_8)) {
                JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
                for (JsonElement element : root.getAsJsonArray("profiles")) {
                    JsonObject p = element.getAsJsonObject();
                    profiles.add(new Profile(p.get("name").getAsString(), p.has("match") ? p.get("match").getAsString() : ""));
                }
                if (root.has("active")) {
                    active = root.get("active").getAsString();
                }
                if (root.has("base")) {
                    base = root.get("base").getAsString();
                }
                if (root.has("presets")) {
                    presets = root.get("presets").getAsInt();
                }
            } catch (Exception e) {
                System.err.println("Avira: couldn't read " + index() + ": " + e);
            }
        }
        if (find(DEFAULT) == null) {
            profiles.add(0, new Profile(DEFAULT, ""));
        }
        if (find(active) == null) {
            active = DEFAULT;
        }
        if (find(base) == null) {
            base = DEFAULT;
        }
        if (presets < PRESETS_VERSION) {
            addPreset("Basic", "", BASIC);
            addPreset("Bedwars", "bed wars, bedwars", BEDWARS);
        }
        writeSnapshot(active);
        saveIndex();
    }

    private void addPreset(String name, String match, List<String> extra) {
        if (find(name) != null) {
            return;
        }
        Set<String> on = new HashSet<String>(COMMON);
        on.addAll(extra);
        JsonObject snapshot = modules().snapshot();
        for (Entry<String, JsonElement> entry : snapshot.entrySet()) {
            entry.getValue().getAsJsonObject().addProperty("enabled", on.contains(entry.getKey()));
        }
        profiles.add(new Profile(name, match));
        write(fileFor(name), snapshot);
        counts.remove(name);
    }

    public List<Profile> list() {
        ensureLoaded();
        return Collections.unmodifiableList(profiles);
    }

    public String active() {
        ensureLoaded();
        return active;
    }

    public String base() {
        ensureLoaded();
        return base;
    }

    public Profile find(String name) {
        for (Profile profile : profiles) {
            if (profile.name.equalsIgnoreCase(name)) {
                return profile;
            }
        }
        return null;
    }

    public int enabledCount(String name) {
        ensureLoaded();
        if (name.equals(active)) {
            int n = 0;
            for (Module module : modules().getModules()) {
                if (module.isEnabled()) {
                    n++;
                }
            }
            return n;
        }
        Integer cached = counts.get(name);
        if (cached != null) {
            return cached;
        }
        int n = 0;
        JsonObject snapshot = readSnapshot(name);
        if (snapshot != null) {
            for (Entry<String, JsonElement> entry : snapshot.entrySet()) {
                JsonObject module = entry.getValue().getAsJsonObject();
                if (module.has("enabled") && module.get("enabled").getAsBoolean()) {
                    n++;
                }
            }
        }
        counts.put(name, n);
        return n;
    }

    public void load(String name) {
        ensureLoaded();
        Profile target = find(name);
        if (target == null) {
            return;
        }
        base = target.name;
        lastContext = context();
        if (target.name.equals(active)) {
            saveIndex();
            return;
        }
        switchTo(target.name, "Loaded by hand");
    }

    private void switchTo(String name, String reason) {
        Profile target = find(name);
        if (target == null || target.name.equals(active)) {
            return;
        }
        writeSnapshot(active);
        active = target.name;
        JsonObject snapshot = readSnapshot(active);
        if (snapshot != null) {
            modules().apply(snapshot);
        }
        modules().save();
        saveIndex();
        Toasts.show("PROFILE: " + active.toUpperCase(Locale.ROOT), reason, Theme.ACCENT, 2200L);
    }

    private String freeName(String stem) {
        String name = stem;
        int n = 2;
        while (find(name) != null) {
            name = stem + " " + n++;
        }
        return name;
    }

    public String create() {
        ensureLoaded();
        writeSnapshot(active);
        String name = freeName("Profile " + profiles.size());
        profiles.add(new Profile(name, ""));
        write(fileFor(name), modules().snapshot());
        saveIndex();
        return name;
    }

    public String duplicate(String source) {
        ensureLoaded();
        Profile from = find(source);
        if (from == null) {
            return null;
        }
        if (from.name.equals(active)) {
            writeSnapshot(active);
        }
        String stem = from.name + " copy";
        String name = freeName(stem.length() > MAX_NAME ? stem.substring(0, MAX_NAME) : stem);
        JsonObject snapshot = readSnapshot(from.name);
        profiles.add(new Profile(name, ""));
        write(fileFor(name), snapshot == null ? modules().snapshot() : snapshot);
        saveIndex();
        return name;
    }

    public boolean rename(String from, String to) {
        ensureLoaded();
        Profile profile = find(from);
        String clean = to.trim();
        if (profile == null || DEFAULT.equals(profile.name) || clean.isEmpty() || clean.length() > MAX_NAME) {
            return false;
        }
        Profile clash = find(clean);
        if (clash != null && clash != profile) {
            return false;
        }
        File old = fileFor(profile.name);
        File target = fileFor(clean);
        if (!old.equals(target)) {
            target.delete();
            old.renameTo(target);
        }
        if (profile.name.equals(active)) {
            active = clean;
        }
        if (profile.name.equals(base)) {
            base = clean;
        }
        counts.remove(profile.name);
        profile.name = clean;
        saveIndex();
        return true;
    }

    public void setMatch(String name, String match) {
        ensureLoaded();
        Profile profile = find(name);
        if (profile != null && !profile.match.equals(match.trim())) {
            profile.match = match.trim();
            lastContext = "";
            saveIndex();
        }
    }

    public void delete(String name) {
        ensureLoaded();
        Profile gone = find(name);
        if (gone == null || DEFAULT.equals(gone.name)) {
            return;
        }
        if (gone.name.equals(base)) {
            base = DEFAULT;
        }
        if (gone.name.equals(active)) {
            switchTo(DEFAULT, gone.name + " was deleted.");
        }
        profiles.remove(gone);
        fileFor(gone.name).delete();
        counts.remove(gone.name);
        saveIndex();
    }

    public void saveActive() {
        ensureLoaded();
        writeSnapshot(active);
        saveIndex();
    }

    @EventTarget
    public void onTick(EventClientTick event) {
        ensureLoaded();
        if (++ticks < CHECK_EVERY) {
            return;
        }
        ticks = 0;
        if (!ClientSettings.get().autoProfiles.get() || mc.theWorld == null || mc.thePlayer == null) {
            lastContext = "";
            return;
        }
        String context = context();
        if (context.isEmpty() || context.equals(lastContext)) {
            return;
        }
        lastContext = context;
        for (Profile profile : profiles) {
            if (matches(profile, context)) {
                switchTo(profile.name, "Switched automatically for " + describe());
                return;
            }
        }
        switchTo(base, "Back to your usual profile");
    }

    private static boolean matches(Profile profile, String context) {
        for (String keyword : profile.match.toLowerCase(Locale.ROOT).split(",")) {
            String k = keyword.trim();
            if (!k.isEmpty() && context.contains(k)) {
                return true;
            }
        }
        return false;
    }

    private String server() {
        if (mc.isSingleplayer()) {
            return "singleplayer";
        }
        return mc.getCurrentServerData() == null ? "" : mc.getCurrentServerData().serverIP.toLowerCase(Locale.ROOT);
    }

    public String gameTitle() {
        if (mc.theWorld == null) {
            return "";
        }
        ScoreObjective objective = mc.theWorld.getScoreboard().getObjectiveInDisplaySlot(1);
        if (objective == null) {
            return "";
        }
        String title = EnumChatFormatting.getTextWithoutFormattingCodes(objective.getDisplayName());
        return title == null ? "" : title.trim();
    }

    private String context() {
        if (mc.theWorld == null) {
            return "";
        }
        return (server() + " " + gameTitle()).toLowerCase(Locale.ROOT).trim();
    }

    private String describe() {
        String game = gameTitle();
        String server = server();
        return game.isEmpty() ? server : game + " on " + server;
    }

    private void writeSnapshot(String name) {
        write(fileFor(name), modules().snapshot());
        counts.remove(name);
    }

    private JsonObject readSnapshot(String name) {
        File file = fileFor(name);
        if (!file.isFile()) {
            return null;
        }
        try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            return new JsonParser().parse(reader).getAsJsonObject();
        } catch (Exception e) {
            System.err.println("Avira: couldn't read " + file + ": " + e);
            return null;
        }
    }

    private void saveIndex() {
        JsonObject root = new JsonObject();
        root.addProperty("active", active);
        root.addProperty("base", base);
        root.addProperty("presets", PRESETS_VERSION);
        JsonArray array = new JsonArray();
        for (Profile profile : profiles) {
            JsonObject p = new JsonObject();
            p.addProperty("name", profile.name);
            p.addProperty("match", profile.match);
            array.add(p);
        }
        root.add("profiles", array);
        write(index(), root);
    }

    private static void write(File file, JsonElement json) {
        file.getParentFile().mkdirs();
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(json, writer);
        } catch (Exception e) {
            System.err.println("Avira: couldn't save " + file + ": " + e);
        }
    }
}
