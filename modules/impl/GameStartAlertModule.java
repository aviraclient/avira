package avira.modules.impl;

import org.lwjgl.opengl.Display;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.ServerMessages;
import avira.modules.Sounds;
import avira.modules.Toasts;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;

public class GameStartAlertModule extends Module {

    private final ModeSetting sound = mode("Sound", Sounds.NAMES);
    private final BooleanSetting tabbedOut = bool("Only when tabbed out", true);

    private int pings;
    private int pingDelay;

    public GameStartAlertModule() {
        super("Game Start Alert", "Pings you when your game starts, even while tabbed out.", false);
    }

    @Override
    public void onChat(String text) {
        if (!ServerMessages.isGameStart(text) || tabbedOut.get() && Display.isActive()) {
            return;
        }
        pings = 3;
        pingDelay = 0;
        Toasts.show("GAME STARTED", "Your game has started.", Theme.ACCENT, 4000L);
    }

    @Override
    public void onTick() {
        if (pings <= 0 || --pingDelay > 0) {
            return;
        }
        Sounds.play(sound.get(), 1f, 1.3f - pings * 0.1f);
        pings--;
        pingDelay = 5;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.MENTIONS, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
