package avira.music;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class NowPlaying {

    private static final String SCRIPT = "[Console]::OutputEncoding = [Text.Encoding]::UTF8; "
            + "Add-Type -AssemblyName System.Runtime.WindowsRuntime; "
            + "$g = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]; "
            + "function Await($op, [Type]$type) { $t = $g.MakeGenericMethod($type).Invoke($null, @($op)); $t.Wait(-1) | Out-Null; $t.Result }; "
            + "$mt = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]; "
            + "$pt = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime]; "
            + "$m = Await ($mt::RequestAsync()) ($mt); "
            + "while ($true) { $s = $m.GetCurrentSession(); "
            + "if ($s) { $p = Await ($s.TryGetMediaPropertiesAsync()) ($pt); $tl = $s.GetTimelineProperties(); $i = $s.GetPlaybackInfo(); "
            + "[Console]::WriteLine((@(($p.Title -replace '\\s', ' '), ($p.Artist -replace '\\s', ' '), [long]$tl.Position.TotalMilliseconds, "
            + "[long]$tl.EndTime.TotalMilliseconds, $i.PlaybackStatus, $tl.LastUpdatedTime.ToUnixTimeMilliseconds(), ($p.AlbumTitle -replace '\\s', ' ')) -join [char]9)) } "
            + "else { [Console]::WriteLine('none') }; [Console]::Out.Flush(); Start-Sleep -Milliseconds 400 }";
    private static final long RETRY_MS = 30000L;

    public static final class Track {
        private final String title;
        private final String artist;
        private final String album;
        private final long position;
        private final long duration;
        private final boolean playing;
        private final long updatedAt;

        Track(String title, String artist, String album, long position, long duration, boolean playing, long updatedAt) {
            this.title = title;
            this.artist = artist;
            this.album = album;
            this.position = position;
            this.duration = duration;
            this.playing = playing;
            this.updatedAt = updatedAt;
        }

        public String getTitle() {
            return title;
        }

        public String getArtist() {
            return artist;
        }

        public String getAlbum() {
            return album;
        }

        public long getDuration() {
            return duration;
        }

        public boolean isPlaying() {
            return playing;
        }

        public String key() {
            return artist + '\n' + title;
        }

        public long positionAt(long now) {
            if (!playing) {
                return position;
            }
            long elapsed = Math.max(0L, now - updatedAt);
            return duration > 0L ? Math.min(duration, position + elapsed) : position + elapsed;
        }
    }

    private static final NowPlaying INSTANCE = new NowPlaying();

    private Process process;
    private Thread reader;
    private volatile Track track;
    private volatile long failedAt;
    private boolean hooked;
    private String clockKey;
    private long clockPosition;
    private long clockStamp;
    private boolean clockPlaying;
    private String loggedKey;

    private NowPlaying() {
    }

    public static NowPlaying get() {
        return INSTANCE;
    }

    public Track current() {
        return track;
    }

    public synchronized void start() {
        if (process != null || !System.getProperty("os.name", "").toLowerCase().contains("windows")) {
            return;
        }
        if (failedAt != 0L && System.currentTimeMillis() - failedAt < RETRY_MS) {
            return;
        }
        if (!hooked) {
            hooked = true;
            Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
                @Override
                public void run() {
                    stop();
                }
            }, "Avira now-playing shutdown"));
        }
        try {
            ProcessBuilder builder = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", SCRIPT);
            builder.redirectErrorStream(true);
            final Process started = builder.start();
            started.getOutputStream().close();
            process = started;
            reader = new Thread(new Runnable() {
                @Override
                public void run() {
                    read(started);
                }
            }, "Avira now-playing");
            reader.setDaemon(true);
            reader.start();
        } catch (Exception e) {
            failedAt = System.currentTimeMillis();
            process = null;
        }
    }

    public synchronized void stop() {
        if (process != null) {
            process.destroy();
            process = null;
        }
        track = null;
    }

    public synchronized void ensureRunning() {
        if (process == null) {
            start();
        }
    }

    private void read(Process source) {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(source.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                parse(line);
            }
        } catch (Exception ignored) {
        }
        synchronized (this) {
            if (process == source) {
                process = null;
                track = null;
                failedAt = System.currentTimeMillis();
            }
        }
    }

    private void parse(String line) {
        if (line.equals("none")) {
            track = null;
            return;
        }
        String[] parts = line.split("\t", -1);
        if (parts.length < 6) {
            return;
        }
        try {
            String title = parts[0].trim();
            if (title.isEmpty()) {
                track = null;
                return;
            }
            String artist = parts[1].trim();
            long position = Long.parseLong(parts[2].trim());
            long duration = Long.parseLong(parts[3].trim());
            boolean playing = parts[4].trim().equals("Playing");
            long updated = Long.parseLong(parts[5].trim());
            long now = System.currentTimeMillis();
            String key = artist + '\n' + title;
            boolean timed = duration > 0L && updated > 0L;
            if (!key.equals(loggedKey)) {
                loggedKey = key;
                System.out.println("[Avira Lyrics] now playing " + artist + " - " + title + " (position " + position + " ms, length "
                        + duration + " ms, " + parts[4].trim() + (timed ? "" : ", no timeline from the player, timing it locally") + ")");
            }
            if (!timed) {
                if (!key.equals(clockKey)) {
                    clockKey = key;
                    clockPosition = 0L;
                } else if (clockPlaying) {
                    clockPosition += now - clockStamp;
                }
                clockStamp = now;
                clockPlaying = playing;
                position = clockPosition;
                updated = now;
            } else if (updated > now) {
                updated = now;
            }
            track = new Track(title, artist, parts.length > 6 ? parts[6].trim() : "", position, duration, playing, updated);
        } catch (NumberFormatException ignored) {
        }
    }
}
