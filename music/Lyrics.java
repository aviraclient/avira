package avira.music;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Lyrics {

    public static final Lyrics NONE = new Lyrics(Collections.<Line>emptyList());

    private static final Pattern STAMP = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)\\]");

    public static final class Line {
        private final long time;
        private final String text;

        Line(long time, String text) {
            this.time = time;
            this.text = text;
        }

        public long getTime() {
            return time;
        }

        public String getText() {
            return text;
        }
    }

    private final List<Line> lines;

    private Lyrics(List<Line> lines) {
        this.lines = lines;
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    public List<Line> getLines() {
        return lines;
    }

    public int indexAt(long position) {
        int low = 0, high = lines.size() - 1, found = -1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            if (lines.get(mid).time <= position) {
                found = mid;
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return found;
    }

    public long endOf(int index, long songDuration) {
        if (index + 1 < lines.size()) {
            return lines.get(index + 1).time;
        }
        return songDuration > lines.get(index).time ? songDuration : lines.get(index).time + 5000L;
    }

    public static Lyrics parse(String lrc) {
        if (lrc == null) {
            return NONE;
        }
        List<Line> lines = new ArrayList<Line>();
        for (String raw : lrc.split("\\r?\\n")) {
            Matcher matcher = STAMP.matcher(raw);
            List<Long> times = new ArrayList<Long>();
            int textStart = 0;
            while (matcher.find() && matcher.start() == textStart) {
                long minutes = Long.parseLong(matcher.group(1));
                double seconds = Double.parseDouble(matcher.group(2));
                times.add(minutes * 60000L + Math.round(seconds * 1000.0));
                textStart = matcher.end();
            }
            if (times.isEmpty()) {
                continue;
            }
            String text = clean(raw.substring(textStart));
            for (long time : times) {
                lines.add(new Line(time, text));
            }
        }
        Collections.sort(lines, new Comparator<Line>() {
            @Override
            public int compare(Line a, Line b) {
                return Long.compare(a.time, b.time);
            }
        });
        return lines.isEmpty() ? NONE : new Lyrics(lines);
    }

    public static String clean(String text) {
        String s = text.replace('\u2019', '\'').replace('\u2018', '\'').replace('\u201C', '"').replace('\u201D', '"')
                .replace('\u2014', '-').replace('\u2013', '-').replace("\u2026", "...");
        s = Normalizer.normalize(s, Normalizer.Form.NFD);
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 32 && c <= 126) {
                out.append(c);
            }
        }
        return out.toString().replaceAll("\\s+", " ").trim();
    }
}
