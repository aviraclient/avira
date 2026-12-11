package avira.modules.settings;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class KeySetting extends Setting {

    private int key;
    private boolean wasDown;

    public KeySetting(String name) {
        super(name);
    }

    public int get() {
        return key;
    }

    public void set(int key) {
        this.key = key;
        this.wasDown = true;
    }

    public boolean isBound() {
        return key != 0;
    }

    public boolean isDown() {
        if (key > 0) {
            return Keyboard.isKeyDown(key);
        }
        return key < 0 && Mouse.isButtonDown(key + 100);
    }

    public boolean pressed() {
        boolean down = isBound() && isDown();
        boolean fresh = down && !wasDown;
        wasDown = down;
        return fresh;
    }

    public String display() {
        if (key > 0) {
            String name = Keyboard.getKeyName(key);
            return name == null ? "Key " + key : name;
        }
        if (key < 0) {
            return "Mouse " + (key + 101);
        }
        return "None";
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(key);
    }

    @Override
    public void load(JsonElement element) {
        try {
            key = element.getAsInt();
            wasDown = true;
        } catch (RuntimeException ignored) {
        }
    }
}
