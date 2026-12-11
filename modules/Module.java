package avira.modules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.KeySetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.modules.settings.TextSetting;
import avira.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;

public abstract class Module {

    protected static final Minecraft mc = Minecraft.getMinecraft();

    private final String name;
    private final String description;
    private final List<Setting> settings = new ArrayList<Setting>();
    private boolean enabled;
    private boolean favorite;
    private Category category = Category.UTILITY;
    private KeySetting toggleKey;

    protected Module(String name, String description, boolean enabledByDefault) {
        this.name = name;
        this.description = description;
        this.enabled = enabledByDefault;
    }

    protected <T extends Setting> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    protected BooleanSetting bool(String settingName, boolean defaultValue) {
        return add(new BooleanSetting(settingName, defaultValue));
    }

    protected ModeSetting mode(String settingName, String... modes) {
        return add(new ModeSetting(settingName, modes));
    }

    protected ColorSetting color(String settingName, int defaultColor) {
        ColorSetting setting = new ColorSetting(settingName, defaultColor);
        return add(defaultColor == Theme.ACCENT ? setting.followTheme() : setting);
    }

    void addToggleKey() {
        if (toggleKey == null) {
            toggleKey = add(new KeySetting("Toggle key"));
        }
    }

    public KeySetting getToggleKey() {
        return toggleKey;
    }

    protected TextSetting text(String settingName, String defaultValue, String placeholder, int maxLength) {
        return add(new TextSetting(settingName, defaultValue, placeholder, maxLength));
    }

    protected NumberSetting number(String settingName, float min, float max, float step, float defaultValue, String suffix) {
        return add(new NumberSetting(settingName, min, max, step, defaultValue, suffix));
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Category getCategory() {
        return category;
    }

    void setCategory(Category category) {
        this.category = category;
    }

    public List<Setting> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        this.enabled = enabled;
        if (enabled) {
            onEnable();
        } else {
            onDisable();
        }
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public boolean isFavorite() {
        return favorite;
    }

    public void setFavorite(boolean favorite) {
        this.favorite = favorite;
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }

    public void onTick() {
    }

    public void onAttack(Entity target) {
    }

    public void onChat(String message) {
    }

    public void onRender2D(int screenWidth, int screenHeight, float partialTicks) {
    }

    public void onRender3D(float partialTicks) {
    }

    public abstract void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight);
}
