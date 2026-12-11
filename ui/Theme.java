package avira.ui;

public final class Theme {

    public enum Preset {
        DEFAULT("Default", 0xFFF25BCF, 0xFFF6A3E0, 0x461A50),
        RED("Red", 0xFFFF4D5E, 0xFFFF9AA4, 0x4A1620),
        ORANGE("Orange", 0xFFFF8A3D, 0xFFFFC093, 0x4A2612),
        YELLOW("Yellow", 0xFFFFC93D, 0xFFFFE39A, 0x4A3A12),
        GREEN("Green", 0xFF3DDC84, 0xFF94EDBA, 0x15402A),
        CYAN("Cyan", 0xFF2FD0E0, 0xFF92E9F0, 0x113E44),
        BLUE("Blue", 0xFF4D8DFF, 0xFF9CC0FF, 0x172A50),
        PURPLE("Purple", 0xFF9B6BFF, 0xFFC6ABFF, 0x2C1A50),
        MONO("Mono", 0xFFE6E6E6, 0xFFFFFFFF, 0x303036),
        RED_GREEN_SAFE("Red-green safe", 0xFF56B4E9, 0xFFA9D8F5, 0x16344A, 0xFF56B4E9, 0xFFF0E442, 0xFFE69F00),
        BLUE_YELLOW_SAFE("Blue-yellow safe", 0xFFE6447F, 0xFFF29BBB, 0x4A1630, 0xFF33D6C8, 0xFFFF9EC7, 0xFFFF3B3B),
        HIGH_CONTRAST("High contrast", 0xFFFFE100, 0xFFFFF59A, 0x3A3300, 0xFF00FF7F, 0xFFFFE100, 0xFFFF3030);

        private final String displayName;
        private final int accent;
        private final int soft;
        private final int deep;
        private final int good;
        private final int warn;
        private final int bad;

        Preset(String displayName, int accent, int soft, int deep) {
            this(displayName, accent, soft, deep, 0xFF5EE39A, 0xFFFFD166, 0xFFFF5C6C);
        }

        Preset(String displayName, int accent, int soft, int deep, int good, int warn, int bad) {
            this.displayName = displayName;
            this.accent = accent;
            this.soft = soft;
            this.deep = deep;
            this.good = good;
            this.warn = warn;
            this.bad = bad;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getAccent() {
            return accent;
        }

        public int getSoft() {
            return soft;
        }
    }

    public static int WHITE = 0xFFF4F5F8;
    public static int TEXT = 0xFFDCDEE4;
    public static int MUTED = 0xFFA0A3AD;
    public static int FAINT = 0xFF6E717B;
    public static int BORDER = 0x17FFFFFF;
    public static final int HUD_PANEL = 0x99100A16;

    public static int ACCENT = Preset.DEFAULT.accent;
    public static int ACCENT_SOFT = Preset.DEFAULT.soft;
    public static int GOOD = Preset.DEFAULT.good;
    public static int WARN = Preset.DEFAULT.warn;
    public static int BAD = Preset.DEFAULT.bad;
    private static int deep = Preset.DEFAULT.deep;
    private static Preset preset = Preset.DEFAULT;

    private Theme() {
    }

    public static void apply(Preset next) {
        preset = next;
        ACCENT = next.accent;
        ACCENT_SOFT = next.soft;
        GOOD = next.good;
        WARN = next.warn;
        BAD = next.bad;
        deep = next.deep;
    }

    public static void applyStyle(boolean modern) {
        WHITE = modern ? 0xFFF4F5F8 : 0xFFF6F1FA;
        TEXT = modern ? 0xFFDCDEE4 : 0xFFE3DAEB;
        MUTED = modern ? 0xFFA0A3AD : 0xFFB3A9BF;
        FAINT = modern ? 0xFF6E717B : 0xFF7D7389;
        BORDER = modern ? 0x17FFFFFF : 0x24FFFFFF;
    }

    public static Preset preset() {
        return preset;
    }

    public static int accent(int alpha) {
        return alpha << 24 | ACCENT & 0xFFFFFF;
    }

    public static int deep(int alpha) {
        return alpha << 24 | deep;
    }
}
