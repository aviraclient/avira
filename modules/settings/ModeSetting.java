package avira.modules.settings;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class ModeSetting extends Setting {

    private final List<String> modes;
    private int index;

    public ModeSetting(String name, String... modes) {
        super(name);
        this.modes = Collections.unmodifiableList(Arrays.asList(modes));
    }

    public String get() {
        return modes.get(index);
    }

    public boolean is(String mode) {
        return get().equals(mode);
    }

    public List<String> getModes() {
        return modes;
    }

    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {
        if (index >= 0 && index < modes.size()) {
            this.index = index;
        }
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(get());
    }

    @Override
    public void load(JsonElement element) {
        if (element.isJsonPrimitive()) {
            setIndex(modes.indexOf(element.getAsString()));
        }
    }
}
