package avira.modules.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class TextSetting extends Setting {

    private final String placeholder;
    private final int maxLength;
    private String value;

    public TextSetting(String name, String defaultValue, String placeholder, int maxLength) {
        super(name);
        this.value = defaultValue;
        this.placeholder = placeholder;
        this.maxLength = maxLength;
    }

    public String get() {
        return value;
    }

    public void set(String value) {
        this.value = value.length() > maxLength ? value.substring(0, maxLength) : value;
    }

    public boolean isEmpty() {
        return value.trim().isEmpty();
    }

    public String getPlaceholder() {
        return placeholder;
    }

    public int getMaxLength() {
        return maxLength;
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(value);
    }

    @Override
    public void load(JsonElement element) {
        try {
            set(element.getAsString());
        } catch (RuntimeException ignored) {
        }
    }
}
