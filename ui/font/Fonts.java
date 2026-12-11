package avira.ui.font;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

public final class Fonts {

    public enum Face {
        LIGHT("light.ttf", Font.PLAIN, "Segoe UI Light", "Segoe UI Semilight", "Montserrat Light", "Helvetica Neue Light"),
        REGULAR("regular.ttf", Font.PLAIN, "Segoe UI", "Montserrat", "Helvetica Neue", "Arial"),
        SEMIBOLD("semibold.ttf", Font.BOLD, "Segoe UI Semibold", "Montserrat SemiBold", "Helvetica Neue Medium"),
        HANDWRITTEN("handwritten.ttf", Font.BOLD, "Segoe Print", "Ink Free", "Comic Sans MS");

        private final String file;
        private final int fallbackStyle;
        private final String[] families;

        Face(String file, int fallbackStyle, String... families) {
            this.file = file;
            this.fallbackStyle = fallbackStyle;
            this.families = families;
        }
    }

    private static final String[] FALLBACK_FAMILIES = { "Segoe UI", "Helvetica Neue", "Arial" };
    private static final int MIN_PIXEL_SIZE = 9;
    private static final int MAX_CACHED = 160;
    private static final int MAX_SCALE = 8;
    private static final int MAX_PIXELS = 512;

    private static final Map<Face, Font> BASE_FONTS = new EnumMap<Face, Font>(Face.class);
    private static final AviraFont[] CACHE = new AviraFont[Face.values().length * (MAX_SCALE + 1) * MAX_PIXELS];
    private static int cached;
    private static Set<String> installedFamilies;

    private Fonts() {
    }

    public static AviraFont get(Face face, float size, int scaleFactor) {
        int pixelSize = Math.min(MAX_PIXELS - 1, quantize(Math.max(MIN_PIXEL_SIZE, Math.round(size * scaleFactor))));
        int index = (face.ordinal() * (MAX_SCALE + 1) + Math.min(MAX_SCALE, Math.max(0, scaleFactor))) * MAX_PIXELS + pixelSize;
        AviraFont font = CACHE[index];
        if (font == null) {
            if (cached >= MAX_CACHED) {
                clear();
            }
            font = new AviraFont(baseFont(face), pixelSize, scaleFactor);
            CACHE[index] = font;
            cached++;
        }
        return font;
    }

    private static void clear() {
        for (int i = 0; i < CACHE.length; i++) {
            if (CACHE[i] != null) {
                CACHE[i].delete();
                CACHE[i] = null;
            }
        }
        cached = 0;
    }

    private static int quantize(int pixelSize) {
        if (pixelSize > 48) {
            return (pixelSize + 2) / 4 * 4;
        }
        if (pixelSize > 24) {
            return (pixelSize + 1) / 2 * 2;
        }
        return pixelSize;
    }

    private static Font baseFont(Face face) {
        Font font = BASE_FONTS.get(face);
        if (font == null) {
            font = loadBaseFont(face);
            BASE_FONTS.put(face, font);
        }
        return font;
    }

    private static Font loadBaseFont(Face face) {
        ResourceLocation location = new ResourceLocation("avira/fonts/" + face.file);
        try (InputStream in = Minecraft.getMinecraft().getResourceManager().getResource(location).getInputStream()) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (Exception ignored) {
        }
        for (String family : face.families) {
            if (isInstalled(family)) {
                return new Font(family, Font.PLAIN, 1);
            }
        }
        for (String family : FALLBACK_FAMILIES) {
            if (isInstalled(family)) {
                return new Font(family, face.fallbackStyle, 1);
            }
        }
        return new Font(Font.SANS_SERIF, face.fallbackStyle, 1);
    }

    private static boolean isInstalled(String family) {
        if (installedFamilies == null) {
            installedFamilies = new HashSet<String>();
            for (String name : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
                installedFamilies.add(name.toLowerCase(Locale.ROOT));
            }
        }
        return installedFamilies.contains(family.toLowerCase(Locale.ROOT));
    }
}
