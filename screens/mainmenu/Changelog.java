package avira.screens.mainmenu;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import avira.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

final class Changelog {

    enum Kind {
        NEW("NEW", 0), IMPROVED("IMPROVED", 0xFFB197FC), FIXED("FIXED", Theme.GOOD);

        final String label;
        final int color;

        Kind(String label, int color) {
            this.label = label;
            this.color = color;
        }

        int color() {
            return this == NEW ? Theme.ACCENT : color;
        }
    }

    static final class Release {
        final String version;
        final String date;
        final List<Entry> entries = new ArrayList<Entry>();

        Release(String version, String date) {
            this.version = version;
            this.date = date;
        }
    }

    static final class Entry {
        final Kind kind;
        final String text;

        Entry(Kind kind, String text) {
            this.kind = kind;
            this.text = text;
        }
    }

    private Changelog() {
    }

    static List<Release> load(ResourceLocation location) {
        List<Release> releases = new ArrayList<Release>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                Minecraft.getMinecraft().getResourceManager().getResource(location).getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                char marker = line.charAt(0);
                Kind kind = marker == '+' ? Kind.NEW : marker == '*' ? Kind.IMPROVED : marker == '-' ? Kind.FIXED : null;
                if (kind != null) {
                    if (releases.isEmpty()) {
                        releases.add(new Release("", ""));
                    }
                    releases.get(releases.size() - 1).entries.add(new Entry(kind, line.substring(1).trim()));
                } else {
                    int bar = line.indexOf('|');
                    String version = bar < 0 ? line : line.substring(0, bar).trim();
                    String date = bar < 0 ? "" : line.substring(bar + 1).trim();
                    releases.add(new Release(version, date));
                }
            }
        } catch (Exception e) {
        }
        return releases;
    }
}
