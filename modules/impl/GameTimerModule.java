package avira.modules.impl;

import java.util.Locale;
import avira.modules.ServerMessages;
import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import net.minecraft.client.Minecraft;

public class GameTimerModule extends TextModule {

    private final BooleanSetting hideOutsideGames = bool("Hide outside games", true);
    private final BooleanSetting keepAfterEnd = bool("Keep final time after a game", true);

    private long started;
    private long ended;
    private Object world;

    public GameTimerModule() {
        super("Game Timer", "How long the current game has been going.", false, 0.01f, 0.43f);
    }

    @Override
    public void onChat(String text) {
        if (ServerMessages.isChat(text)) {
            return;
        }
        long now = Minecraft.getSystemTime();
        if (ServerMessages.isGameStart(text)) {
            started = text.contains("starts in 1 second") ? now + 1000L : now;
            ended = 0L;
        } else if (started != 0L && ended == 0L && ServerMessages.isGameEnd(text)) {
            ended = now;
        }
    }

    @Override
    public void onTick() {
        if (mc.theWorld != world) {
            world = mc.theWorld;
            if (ended != 0L || started == 0L || Minecraft.getSystemTime() - started > 5000L) {
                started = 0L;
                ended = 0L;
            }
        }
    }

    @Override
    public boolean hasLiveData() {
        if (mc.thePlayer == null) {
            return false;
        }
        boolean running = started != 0L && (ended == 0L || keepAfterEnd.get());
        return running || !hideOutsideGames.get();
    }

    @Override
    protected String label() {
        return "Game";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        if (preview) {
            return "7:42";
        }
        if (started == 0L) {
            return "0:00";
        }
        long end = ended != 0L ? ended : Minecraft.getSystemTime();
        long seconds = Math.max(0L, (end - started) / 1000L);
        return seconds / 60L + ":" + String.format(Locale.ROOT, "%02d", seconds % 60L);
    }
}
