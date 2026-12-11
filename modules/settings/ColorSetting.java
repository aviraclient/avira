package avira.modules.settings;

import java.util.Locale;
import java.awt.Color;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import avira.ui.Theme;

public class ColorSetting extends Setting {

    public static final int[] PALETTE = {
        0xFFFFFFFF, 0xFFF25BCF, 0xFFB197FC, 0xFF6EA8FE, 0xFF4FD1E8, Theme.GOOD, Theme.WARN, 0xFFFF9F5A, Theme.BAD, 0xFF9A9AA5,
    };

    private int color;
    private boolean chroma;
    private boolean themed;

    public ColorSetting(String name, int color) {
        super(name);
        this.color = color;
    }

    public ColorSetting followTheme() {
        themed = true;
        return this;
    }

    public int get(float offset) {
        if (chroma) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000f + offset;
            return 0xFF000000 | (Color.HSBtoRGB(hue - (float) Math.floor(hue), 0.6f, 1f) & 0xFFFFFF);
        }
        return themed ? Theme.ACCENT : color;
    }

    public int get() {
        return get(0f);
    }

    public int getBase() {
        return color;
    }

    public void set(int color) {
        this.color = color;
        this.chroma = false;
        this.themed = false;
    }

    public void setHue(float hue) {
        set(0xFF000000 | (Color.HSBtoRGB(hue, 0.62f, 1f) & 0xFFFFFF));
    }

    public float getHue() {
        float[] hsb = Color.RGBtoHSB(color >> 16 & 255, color >> 8 & 255, color & 255, null);
        return hsb[0];
    }

    public boolean isChroma() {
        return chroma;
    }

    public void setChroma(boolean chroma) {
        this.chroma = chroma;
        if (chroma) {
            themed = false;
        }
    }

    public boolean isThemed() {
        return themed && !chroma;
    }

    public void setThemed(boolean themed) {
        this.themed = themed;
        if (themed) {
            chroma = false;
        }
    }

    @Override
    public JsonElement save() {
        JsonObject object = new JsonObject();
        object.addProperty("color", String.format(Locale.ROOT, "#%08X", color));
        object.addProperty("chroma", chroma);
        object.addProperty("theme", themed);
        return object;
    }

    @Override
    public void load(JsonElement element) {
        if (!element.isJsonObject()) {
            return;
        }
        JsonObject object = element.getAsJsonObject();
        try {
            if (object.has("color")) {
                color = (int) Long.parseLong(object.get("color").getAsString().replace("#", ""), 16);
            }
            if (object.has("chroma")) {
                chroma = object.get("chroma").getAsBoolean();
            }
            themed = object.has("theme") ? object.get("theme").getAsBoolean() : themed && color == Theme.ACCENT;
        } catch (NumberFormatException ignored) {
        }
    }
}
