package avira;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.ui.Theme;
import net.minecraft.client.Minecraft;

public final class ClientSettings {

    private static final ClientSettings INSTANCE = new ClientSettings();

    private final List<Setting> settings = new ArrayList<Setting>();
    public final ModeSetting interfaceStyle = add(new ModeSetting("Interface style", "New", "Legacy"));
    public final NumberSetting windowSize = add(new NumberSetting("Menu size", 60f, 100f, 2f, 76f, "%"));
    public final NumberSetting backgroundDim = add(new NumberSetting("Background dim", 0f, 90f, 5f, 55f, "%"));
    public final BooleanSetting popups = add(new BooleanSetting("Show popups", true));
    public final BooleanSetting sounds = add(new BooleanSetting("Client sounds", true));
    public final BooleanSetting keyHints = add(new BooleanSetting("Show key hints", true));
    public final ModeSetting emoteCamera = add(new ModeSetting("Emote camera", "Front", "Behind", "Don't change"));
    public final ModeSetting moduleView = add(new ModeSetting("Module list view", "Grid", "List"));
    public final BooleanSetting autoProfiles = add(new BooleanSetting("Switch profiles automatically", true));
    public final ModeSetting hudRefresh = add(new ModeSetting("HUD refresh rate", "144 fps", "60 fps", "Every frame"));
    public final NumberSetting hudTextSize = add(new NumberSetting("HUD text size", 100f, 150f, 5f, 100f, "%"));
    public final ModeSetting fullscreenMode = add(new ModeSetting("Fullscreen (F11)", "Borderless", "Exclusive"));
    public final BooleanSetting pauseOnTabOut = add(new BooleanSetting("Pause when tabbed out", true));
    public final BooleanSetting releaseKeys = add(new BooleanSetting("Release keys when tabbed out", true));
    public final NumberSetting tabbedFps = add(new NumberSetting("Tabbed-out FPS (0 = no limit)", 0f, 120f, 5f, 30f, " fps"));
    public final NumberSetting tabbedVolume = add(new NumberSetting("Tabbed-out volume", 0f, 100f, 5f, 100f, "%"));

    private File file;

    private ClientSettings() {
    }

    public static ClientSettings get() {
        return INSTANCE;
    }

    private <T extends Setting> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    public List<Setting> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public void setTheme(Theme.Preset preset) {
        Theme.apply(preset);
        save();
    }

    private File file() {
        if (file == null) {
            file = new File(new File(Minecraft.getMinecraft().mcDataDir, "avira"), "client.json");
        }
        return file;
    }

    public void save() {
        Theme.applyStyle(interfaceStyle.getIndex() == 0);
        JsonObject root = new JsonObject();
        root.addProperty("theme", Theme.preset().name());
        JsonObject values = new JsonObject();
        for (Setting setting : settings) {
            values.add(setting.getName(), setting.save());
        }
        root.add("settings", values);
        file().getParentFile().mkdirs();
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file()), StandardCharsets.UTF_8)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(root, writer);
        } catch (Exception e) {
            System.err.println("Avira: couldn't save " + file() + ": " + e);
        }
    }

    public void load() {
        readFile();
        Theme.applyStyle(interfaceStyle.getIndex() == 0);
    }

    private void readFile() {
        if (!file().isFile()) {
            return;
        }
        try (Reader reader = new InputStreamReader(new FileInputStream(file()), StandardCharsets.UTF_8)) {
            JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
            if (root.has("theme")) {
                for (Theme.Preset preset : Theme.Preset.values()) {
                    if (preset.name().equals(root.get("theme").getAsString())) {
                        Theme.apply(preset);
                    }
                }
            }
            JsonObject values = root.has("settings") ? root.getAsJsonObject("settings") : new JsonObject();
            for (Setting setting : settings) {
                if (values.has(setting.getName())) {
                    setting.load(values.get(setting.getName()));
                }
            }
        } catch (Exception e) {
            System.err.println("Avira: couldn't read " + file() + ", using defaults: " + e);
        }
    }
}
