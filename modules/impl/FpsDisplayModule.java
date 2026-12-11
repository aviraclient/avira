package avira.modules.impl;

import avira.modules.TextModule;
import net.minecraft.client.Minecraft;

public class FpsDisplayModule extends TextModule {

    public FpsDisplayModule() {
        super("FPS Display", "Shows your current frames per second.", true, 0.01f, 0.015f);
    }

    @Override
    protected String label() {
        return "FPS";
    }

    @Override
    protected String value(boolean preview) {
        return String.valueOf(preview ? 542 : Minecraft.getDebugFPS());
    }
}
