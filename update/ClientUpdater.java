package avira.update;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import avira.modules.Toasts;
import avira.ui.Theme;
import net.minecraft.client.Minecraft;

public final class ClientUpdater {

    private static final String DEFAULT_URL = "https://github.com/aviraclient/avira/releases/latest/download/update.json";
    private static final String RELEASES_URL = "https://api.github.com/repos/aviraclient/avira/releases?per_page=30";
    private static final String LIBRARY = "client.avira:avira-client:";
    private static final int TIMEOUT = 15000;

    private ClientUpdater() {
    }

    public static void start(final String currentVersion) {
        if ("avira".equals(System.getProperty("minecraft.launcher.brand"))) {
            return;
        }
        final File jar = ownJar();
        if (jar == null) {
            return;
        }
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    check(currentVersion.replaceFirst("^[vV]", ""), jar);
                } catch (Exception e) {
                    System.err.println("Avira: update check failed: " + e);
                }
            }
        }, "Avira updater");
        thread.setDaemon(true);
        thread.start();
    }

    private static File ownJar() {
        try {
            File file = new File(ClientUpdater.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            File artifact = file.getParentFile() == null ? null : file.getParentFile().getParentFile();
            if (!file.isFile() || !file.getName().endsWith(".jar") || artifact == null || !artifact.getName().equals("avira-client")
                    || !artifact.getParentFile().getName().equals("avira") || !artifact.getParentFile().getParentFile().getName().equals("client")) {
                return null;
            }
            return file;
        } catch (Exception e) {
            return null;
        }
    }

    private static void check(String current, File jar) throws Exception {
        JsonObject manifest = new JsonParser().parse(readText(manifestUrl())).getAsJsonObject();
        if (!manifest.has("client")) {
            return;
        }
        JsonObject client = manifest.getAsJsonObject("client");
        final String version = client.get("version").getAsString();
        if (compare(version, current) <= 0) {
            return;
        }
        File artifact = jar.getParentFile().getParentFile();
        File target = new File(new File(artifact, version), "avira-client-" + version + ".jar");
        String sha1 = client.get("sha1").getAsString();
        if (!target.isFile() || !sha1.equalsIgnoreCase(sha1Of(target))) {
            download(client.get("url").getAsString(), target, sha1, client.get("size").getAsLong());
        }
        File minecraftDir = artifact.getParentFile().getParentFile().getParentFile().getParentFile();
        if (retarget(new File(minecraftDir, "versions"), version) > 0) {
            Minecraft.getMinecraft().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    Toasts.show("AVIRA " + version + " IS READY", "Restart Minecraft to use the new version.", Theme.ACCENT, 8000L);
                }
            });
        }
    }

    private static String manifestUrl() {
        String forced = System.getProperty("avira.updateUrl");
        if (forced != null) {
            return forced;
        }
        try {
            String best = null, bestTag = null;
            for (JsonElement element : new JsonParser().parse(readText(System.getProperty("avira.releasesUrl", RELEASES_URL))).getAsJsonArray()) {
                JsonObject release = element.getAsJsonObject();
                String tag = release.has("tag_name") ? release.get("tag_name").getAsString() : "";
                if (release.get("draft").getAsBoolean() || release.get("prerelease").getAsBoolean() || !tag.matches(".*\\d.*")) {
                    continue;
                }
                for (JsonElement asset : release.getAsJsonArray("assets")) {
                    JsonObject file = asset.getAsJsonObject();
                    if ("update.json".equals(file.get("name").getAsString()) && (bestTag == null || compare(tag, bestTag) > 0)) {
                        bestTag = tag;
                        best = file.get("browser_download_url").getAsString();
                    }
                }
            }
            if (best != null) {
                return best;
            }
        } catch (Exception e) {
            System.err.println("Avira: couldn't list releases: " + e);
        }
        return DEFAULT_URL;
    }

    private static int retarget(File versionsDir, String version) {
        File[] dirs = versionsDir.listFiles();
        if (dirs == null) {
            return 0;
        }
        int changed = 0;
        for (File dir : dirs) {
            File json = new File(dir, dir.getName() + ".json");
            if (!json.isFile()) {
                continue;
            }
            try {
                JsonObject root;
                try (Reader reader = new InputStreamReader(new FileInputStream(json), StandardCharsets.UTF_8)) {
                    root = new JsonParser().parse(reader).getAsJsonObject();
                }
                if (!root.has("libraries")) {
                    continue;
                }
                boolean touched = false;
                JsonArray libraries = root.getAsJsonArray("libraries");
                for (JsonElement element : libraries) {
                    JsonObject library = element.getAsJsonObject();
                    String name = library.has("name") ? library.get("name").getAsString() : "";
                    if (name.startsWith(LIBRARY) && compare(name.substring(LIBRARY.length()), version) < 0) {
                        library.addProperty("name", LIBRARY + version);
                        touched = true;
                    }
                }
                if (touched) {
                    try (Writer writer = new OutputStreamWriter(new FileOutputStream(json), StandardCharsets.UTF_8)) {
                        new GsonBuilder().setPrettyPrinting().create().toJson(root, writer);
                    }
                    changed++;
                }
            } catch (Exception e) {
                System.err.println("Avira: couldn't update " + json + ": " + e);
            }
        }
        return changed;
    }

    private static HttpURLConnection open(String url) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(TIMEOUT);
        connection.setReadTimeout(TIMEOUT);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", "AviraClient-Updater");
        return connection;
    }

    private static String readText(String url) throws Exception {
        HttpURLConnection connection = open(url);
        try (InputStream in = connection.getInputStream()) {
            StringBuilder text = new StringBuilder();
            Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8);
            char[] buffer = new char[4096];
            int read;
            while ((read = reader.read(buffer)) > 0) {
                text.append(buffer, 0, read);
            }
            return text.toString();
        } finally {
            connection.disconnect();
        }
    }

    private static void download(String url, File target, String sha1, long size) throws Exception {
        target.getParentFile().mkdirs();
        File part = new File(target.getPath() + ".part");
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        HttpURLConnection connection = open(url);
        long total = 0L;
        try (InputStream in = connection.getInputStream(); OutputStream out = new FileOutputStream(part)) {
            byte[] buffer = new byte[65536];
            int read;
            while ((read = in.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
                out.write(buffer, 0, read);
                total += read;
            }
        } finally {
            connection.disconnect();
        }
        if ((size > 0L && total != size) || !sha1.equalsIgnoreCase(hex(digest.digest()))) {
            part.delete();
            throw new IllegalStateException("downloaded file failed its checksum");
        }
        if (target.exists() && !target.delete()) {
            part.delete();
            throw new IllegalStateException("couldn't replace " + target);
        }
        if (!part.renameTo(target)) {
            throw new IllegalStateException("couldn't save " + target);
        }
    }

    private static String sha1Of(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        try (InputStream in = new FileInputStream(file)) {
            byte[] buffer = new byte[65536];
            int read;
            while ((read = in.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
        }
        return hex(digest.digest());
    }

    private static String hex(byte[] bytes) {
        StringBuilder text = new StringBuilder();
        for (byte b : bytes) {
            text.append(String.format(Locale.ROOT, "%02x", b & 0xFF));
        }
        return text.toString();
    }

    static int compare(String a, String b) {
        String[] x = a.replaceFirst("^[vV]", "").split("[.-]");
        String[] y = b.replaceFirst("^[vV]", "").split("[.-]");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? parse(x[i]) : 0;
            int q = i < y.length ? parse(y[i]) : 0;
            if (p != q) {
                return p > q ? 1 : -1;
            }
        }
        return 0;
    }

    private static int parse(String part) {
        try {
            return Integer.parseInt(part);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
