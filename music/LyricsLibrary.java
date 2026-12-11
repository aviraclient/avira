package avira.music;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public final class LyricsLibrary {

    public enum Status {
        SEARCHING, FOUND, NOT_FOUND, OFFLINE
    }

    private static final String API = "https://lrclib.net/api/";
    private static final String USER_AGENT = "Avira Client v4.00";
    private static final long RETRY_MS = 60000L;
    private static final LyricsLibrary INSTANCE = new LyricsLibrary();

    private final Map<String, Lyrics> cache = new ConcurrentHashMap<String, Lyrics>();
    private final Map<String, Boolean> loading = new ConcurrentHashMap<String, Boolean>();
    private final Map<String, Long> failures = new ConcurrentHashMap<String, Long>();

    private LyricsLibrary() {
    }

    public static LyricsLibrary get() {
        return INSTANCE;
    }

    public Status status(NowPlaying.Track track) {
        String key = track.key();
        Lyrics lyrics = cache.get(key);
        if (lyrics != null) {
            return lyrics.isEmpty() ? Status.NOT_FOUND : Status.FOUND;
        }
        return failures.containsKey(key) && !loading.containsKey(key) ? Status.OFFLINE : Status.SEARCHING;
    }

    public Lyrics lookup(final NowPlaying.Track track) {
        final String key = track.key();
        Lyrics lyrics = cache.get(key);
        if (lyrics != null) {
            return lyrics;
        }
        Long failed = failures.get(key);
        if (failed != null && System.currentTimeMillis() - failed < RETRY_MS) {
            return Lyrics.NONE;
        }
        if (loading.putIfAbsent(key, Boolean.TRUE) != null) {
            return null;
        }
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                String name = track.getArtist() + " - " + track.getTitle();
                try {
                    Lyrics found = fetch(track);
                    cache.put(key, found);
                    failures.remove(key);
                    System.out.println("[Avira Lyrics] " + (found.isEmpty() ? "no synced lyrics for " + name
                            : found.getLines().size() + " lines for " + name));
                } catch (Exception e) {
                    failures.put(key, System.currentTimeMillis());
                    System.out.println("[Avira Lyrics] couldn't download lyrics for " + name + ": " + e);
                }
                loading.remove(key);
            }
        }, "Avira lyrics");
        thread.setDaemon(true);
        thread.start();
        return null;
    }

    private static Lyrics fetch(NowPlaying.Track track) throws Exception {
        String title = cleanTitle(track.getTitle());
        String artist = cleanArtist(track.getArtist());
        String query = "track_name=" + encode(title) + "&artist_name=" + encode(artist);
        String exact = query;
        if (!track.getAlbum().isEmpty()) {
            exact += "&album_name=" + encode(track.getAlbum());
        }
        if (track.getDuration() > 0L) {
            exact += "&duration=" + Math.round(track.getDuration() / 1000.0);
        }
        String[] attempts = { "get?" + exact, artist.isEmpty() ? null : "search?" + query, "search?q=" + encode((title + " " + artist).trim()) };
        IOException lastError = null;
        boolean answered = false;
        for (String attempt : attempts) {
            if (attempt == null) {
                continue;
            }
            try {
                JsonElement result = request(attempt);
                answered = true;
                Lyrics lyrics = result != null && result.isJsonArray() ? firstSynced(result) : synced(result);
                if (!lyrics.isEmpty()) {
                    return lyrics;
                }
            } catch (IOException e) {
                lastError = e;
            }
        }
        if (!answered && lastError != null) {
            throw lastError;
        }
        return Lyrics.NONE;
    }

    private static Lyrics firstSynced(JsonElement results) {
        if (results != null && results.isJsonArray()) {
            JsonArray array = results.getAsJsonArray();
            for (JsonElement result : array) {
                Lyrics lyrics = synced(result);
                if (!lyrics.isEmpty()) {
                    return lyrics;
                }
            }
        }
        return Lyrics.NONE;
    }

    private static Lyrics synced(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            return Lyrics.NONE;
        }
        JsonObject object = element.getAsJsonObject();
        JsonElement lrc = object.get("syncedLyrics");
        return lrc == null || lrc.isJsonNull() ? Lyrics.NONE : Lyrics.parse(lrc.getAsString());
    }

    private static JsonElement request(String path) throws IOException {
        try {
            return requestJava(path);
        } catch (IOException javaError) {
            try {
                return requestWindows(path);
            } catch (IOException windowsError) {
                throw new IOException("Java: " + javaError + ", Windows: " + windowsError.getMessage());
            }
        }
    }

    private static JsonElement requestJava(String path) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(API + path).openConnection();
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);
        connection.setRequestProperty("User-Agent", USER_AGENT);
        connection.setRequestProperty("Accept", "application/json");
        try {
            int code = connection.getResponseCode();
            if (code != 200) {
                System.out.println("[Avira Lyrics] lrclib answered " + code + " for " + path);
                return null;
            }
            try (InputStream in = connection.getInputStream(); Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return parse(reader);
            }
        } finally {
            connection.disconnect();
        }
    }

    private static JsonElement requestWindows(String path) throws IOException {
        if (!System.getProperty("os.name", "").toLowerCase().contains("windows")) {
            throw new IOException("not on Windows");
        }
        String script = "[Console]::OutputEncoding = [Text.Encoding]::UTF8; "
                + "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; "
                + "try { $r = Invoke-WebRequest -UseBasicParsing -TimeoutSec 10 -UserAgent '" + USER_AGENT + "' -Uri '" + API + path + "'; "
                + "[Console]::Out.Write($r.Content) } catch { "
                + "if ($_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 404) { [Console]::Out.Write('null') } "
                + "else { [Console]::Error.Write($_.Exception.Message); exit 1 } }";
        ProcessBuilder builder = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", script);
        Process process = builder.start();
        process.getOutputStream().close();
        StringBuilder out = new StringBuilder();
        StringBuilder err = new StringBuilder();
        Thread errors = drain(process.getErrorStream(), err);
        Thread output = drain(process.getInputStream(), out);
        try {
            output.join(15000L);
            errors.join(1000L);
            if (output.isAlive()) {
                process.destroy();
                throw new IOException("timed out");
            }
            if (process.waitFor() != 0) {
                throw new IOException(err.toString().trim());
            }
        } catch (InterruptedException e) {
            process.destroy();
            throw new IOException("interrupted");
        }
        String body = out.toString().trim();
        return body.isEmpty() || body.equals("null") ? null : parse(new StringReader(body));
    }

    private static Thread drain(final InputStream stream, final StringBuilder into) {
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                    char[] buffer = new char[4096];
                    int read;
                    while ((read = reader.read(buffer)) > 0) {
                        synchronized (into) {
                            into.append(buffer, 0, read);
                        }
                    }
                } catch (IOException ignored) {
                }
            }
        }, "Avira lyrics download");
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    private static JsonElement parse(Reader reader) throws IOException {
        try {
            return new JsonParser().parse(reader);
        } catch (RuntimeException e) {
            throw new IOException("unreadable answer: " + e.getMessage());
        }
    }

    private static String encode(String text) throws Exception {
        return URLEncoder.encode(text, "UTF-8").replace("+", "%20");
    }

    static String cleanTitle(String title) {
        String s = title.replaceAll("(?i)\\s*[\\(\\[](official|lyric|audio|video|music video|visualizer|hd|4k)[^\\)\\]]*[\\)\\]]", "");
        s = s.replaceAll("(?i)\\s*[\\(\\[](feat\\.?|ft\\.?|with) [^\\)\\]]*[\\)\\]]", "");
        s = s.replaceAll("(?i)\\s+-\\s+(\\d{4} )?remaster(ed)?.*$", "");
        return s.trim();
    }

    static String cleanArtist(String artist) {
        String s = artist.replaceAll("(?i)\\s+-\\s+topic$", "").replaceAll("(?i)VEVO$", "");
        int comma = s.indexOf(", ");
        return (comma > 0 ? s.substring(0, comma) : s).trim();
    }
}
