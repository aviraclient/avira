package avira.modules.impl;

import java.util.Locale;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.ServerMessages;
import avira.modules.Toasts;
import avira.modules.settings.ModeSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

public class LobbyProtectionModule extends Module {

    private static final String[] COMMANDS = { "/l", "/lobby", "/hub", "/leave", "/spawn" };
    private static final long CONFIRM_MS = 3000L;

    private final ModeSetting when = mode("Protect", "During games", "Always");

    private boolean inGame;
    private World world;
    private String pending;
    private long pendingAt;

    public LobbyProtectionModule() {
        super("Lobby Protection", "Asks you to type /l twice so you don't leave a game by accident.", false);
    }

    @Override
    public void onTick() {
        if (mc.theWorld != world) {
            world = mc.theWorld;
            inGame = false;
        }
    }

    @Override
    public void onChat(String text) {
        if (ServerMessages.isGameStart(text)) {
            inGame = true;
        } else if (ServerMessages.isGameEnd(text)) {
            inGame = false;
        }
    }

    public boolean allows(String message) {
        String command = message.trim().toLowerCase(Locale.ROOT);
        int space = command.indexOf(' ');
        if (space > 0) {
            command = command.substring(0, space);
        }
        boolean guarded = false;
        for (String c : COMMANDS) {
            if (c.equals(command)) {
                guarded = true;
            }
        }
        if (!guarded || when.is("During games") && !inGame) {
            return true;
        }
        long now = Minecraft.getSystemTime();
        if (command.equals(pending) && now - pendingAt < CONFIRM_MS) {
            pending = null;
            return true;
        }
        pending = command;
        pendingAt = now;
        Toasts.show("LOBBY PROTECTION", "Type " + command + " again within 3 seconds to leave.", 0xFFFFB347, CONFIRM_MS);
        return false;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.HOME, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
