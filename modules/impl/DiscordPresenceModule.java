package avira.modules.impl;

import java.util.Locale;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import avira.AviraClient;
import avira.discord.DiscordIpc;
import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.profiles.ProfileManager;
import avira.ui.render.Icons;

public class DiscordPresenceModule extends Module {

    public static final String APPLICATION_ID = "1565621444791242942";
    private static final long UPDATE_EVERY = 15000L;
    private static final long RETRY_EVERY = 30000L;

    private final BooleanSetting showServer = bool("Show the server", true);
    private final BooleanSetting showGame = bool("Show the game mode", true);

    private volatile boolean running;
    private Thread worker;
    private long sessionStart;
    private Object lastWorld;

    public DiscordPresenceModule() {
        super("Discord Presence", "Shows what you're playing on your Discord profile.", true);
    }

    @Override
    protected void onEnable() {
        start();
    }

    @Override
    protected void onDisable() {
        running = false;
        if (worker != null) {
            worker.interrupt();
        }
    }

    @Override
    public void onTick() {
        if (worker == null || !worker.isAlive()) {
            start();
        }
        if (mc.theWorld != lastWorld) {
            lastWorld = mc.theWorld;
            sessionStart = System.currentTimeMillis() / 1000L;
        }
    }

    private void start() {
        if (APPLICATION_ID.isEmpty() || !System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) {
            return;
        }
        if (worker != null && worker.isAlive()) {
            return;
        }
        running = true;
        sessionStart = System.currentTimeMillis() / 1000L;
        worker = new Thread(new Runnable() {
            @Override
            public void run() {
                loop();
            }
        }, "Avira Discord");
        worker.setDaemon(true);
        worker.start();
    }

    private void loop() {
        DiscordIpc ipc = new DiscordIpc(APPLICATION_ID);
        String last = null;
        long lastSent = 0L;
        while (running) {
            try {
                if (!ipc.connected() && !ipc.connect()) {
                    Thread.sleep(RETRY_EVERY);
                    continue;
                }
                JsonObject activity = activity();
                String key = activity.toString();
                long now = System.currentTimeMillis();
                if (!key.equals(last) || now - lastSent > 60000L) {
                    ipc.setActivity(activity);
                    last = key;
                    lastSent = now;
                }
                Thread.sleep(UPDATE_EVERY);
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                ipc.close();
                last = null;
            }
        }
        try {
            if (ipc.connected()) {
                ipc.setActivity(null);
            }
        } catch (Exception ignored) {
        }
        ipc.close();
    }

    private JsonObject activity() {
        String details;
        String state = null;
        if (mc.theWorld == null) {
            details = "In the menus";
        } else if (mc.isSingleplayer()) {
            details = "Playing singleplayer";
        } else {
            String game = showGame.get() ? titleCase(ProfileManager.get().gameTitle()) : "";
            details = game.isEmpty() ? "Playing multiplayer" : "Playing " + game;
            if (showServer.get() && mc.getCurrentServerData() != null) {
                state = "on " + serverName(mc.getCurrentServerData().serverIP);
            }
        }
        JsonObject activity = new JsonObject();
        activity.addProperty("details", details);
        if (state != null) {
            activity.addProperty("state", state);
        }
        JsonObject timestamps = new JsonObject();
        timestamps.addProperty("start", sessionStart);
        activity.add("timestamps", timestamps);
        JsonObject assets = new JsonObject();
        assets.addProperty("large_image", "avira");
        assets.addProperty("large_text", AviraClient.getInstance.getName + " " + AviraClient.getInstance.getVersion);
        activity.add("assets", assets);
        JsonArray buttons = new JsonArray();
        JsonObject button = new JsonObject();
        button.addProperty("label", "Get Avira");
        button.addProperty("url", "https://aviraclient.net");
        buttons.add(button);
        activity.add("buttons", buttons);
        return activity;
    }

    static String serverName(String address) {
        String host = address.toLowerCase(Locale.ROOT).replaceAll(":\\d+$", "");
        if (host.contains("hypixel")) {
            return "Hypixel";
        }
        if (host.contains("minemen")) {
            return "Minemen Club";
        }
        if (host.contains("pvp.land")) {
            return "PvP Land";
        }
        String[] parts = host.split("\\.");
        if (parts.length >= 2) {
            host = parts[parts.length - 2] + "." + parts[parts.length - 1];
        }
        return host;
    }

    static String titleCase(String text) {
        StringBuilder out = new StringBuilder();
        for (String word : text.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
            if (word.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.named("forum"), centerX, centerY, maxHeight, 0xFF5865F2);
    }
}
