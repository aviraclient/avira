package avira.cosmetics;

public abstract class Cosmetic {

    public enum Type {
        HAT("Hats", true), WINGS("Wings", false), HALO("Halos", true), EARS("Ears", true), BANDANA("Bandanas", true), AURA("Auras", false);

        private final String displayName;
        private final boolean onHead;

        Type(String displayName, boolean onHead) {
            this.displayName = displayName;
            this.onHead = onHead;
        }

        public String getDisplayName() {
            return displayName;
        }

        public boolean isOnHead() {
            return onHead;
        }
    }

    private final String id;
    private final String name;
    private final Type type;

    protected Cosmetic(String id, String name, Type type) {
        this.id = id;
        this.name = name;
        this.type = type;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Type getType() {
        return type;
    }

    public abstract void render(float age);

    public abstract float previewCenterY();

    public abstract float previewSize();
}
