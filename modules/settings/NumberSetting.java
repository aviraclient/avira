package avira.modules.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumberSetting extends Setting {

    private final float min, max, step;
    private final String suffix;
    private float value;

    public NumberSetting(String name, float min, float max, float step, float value, String suffix) {
        super(name);
        this.min = min;
        this.max = max;
        this.step = step;
        this.suffix = suffix;
        set(value);
    }

    public float get() {
        return value;
    }

    public void set(float value) {
        float snapped = Math.round((value - min) / step) * step + min;
        this.value = Math.max(min, Math.min(max, snapped));
    }

    public float getProgress() {
        return (value - min) / (max - min);
    }

    public void setProgress(float progress) {
        set(min + (max - min) * Math.max(0f, Math.min(1f, progress)));
    }

    public String display() {
        String number = step >= 1f ? String.valueOf(Math.round(value)) : String.format(java.util.Locale.ROOT, "%.1f", value);
        return number + suffix;
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(value);
    }

    @Override
    public void load(JsonElement element) {
        if (element.isJsonPrimitive()) {
            set(element.getAsFloat());
        }
    }
}
