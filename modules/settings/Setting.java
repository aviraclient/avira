package avira.modules.settings;

import com.google.gson.JsonElement;

public abstract class Setting {

    public interface Condition {
        boolean test();
    }

    private final String name;
    private Condition condition;

    protected Setting(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public boolean isVisible() {
        return condition == null || condition.test();
    }

    @SuppressWarnings("unchecked")
    public <T extends Setting> T visibleWhen(Condition condition) {
        this.condition = condition;
        return (T) this;
    }

    public abstract JsonElement save();

    public abstract void load(JsonElement element);
}
