package avira.modules;

public enum Category {

    HUD("HUD"), PVP("PvP"), BEDWARS("Bedwars"), SERVERS("Servers"), VISUAL("Visual"), UTILITY("Utility");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
