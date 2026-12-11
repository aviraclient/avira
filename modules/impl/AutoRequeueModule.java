package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.ServerMessages;
import avira.modules.settings.NumberSetting;
import avira.screens.quickplay.Quickplay;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.Minecraft;

public class AutoRequeueModule extends Module {

    private static final long COOLDOWN = 15000L;

    private final NumberSetting delay = number("Delay", 1f, 10f, 0.5f, 3f, " s");

    private long requeueAt;
    private long lastQueued;

    public AutoRequeueModule() {
        super("Auto Requeue", "Joins your last Quickplay game again when one ends.", false);
    }

    @Override
    public void onChat(String text) {
        long now = Minecraft.getSystemTime();
        if (requeueAt != 0L || now - lastQueued < COOLDOWN || Quickplay.last() == null || !Quickplay.onHypixel()) {
            return;
        }
        if (!ServerMessages.isChat(text) && ServerMessages.isGameEnd(text)) {
            requeueAt = now + (long) (delay.get() * 1000f);
        }
    }

    @Override
    public void onTick() {
        if (requeueAt == 0L || Minecraft.getSystemTime() < requeueAt) {
            return;
        }
        requeueAt = 0L;
        lastQueued = Minecraft.getSystemTime();
        if (Quickplay.last() != null) {
            Quickplay.join(Quickplay.last());
        }
    }

    @Override
    protected void onDisable() {
        requeueAt = 0L;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.CHANGELOG, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
