package avira.modules.impl;

import avira.modules.Combat;
import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.ModeSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;

public class HotbarLockModule extends Module {

    private final ModeSetting when = mode("Block scrolling", "In fights", "Always");

    public HotbarLockModule() {
        super("Hotbar Lock", "Stops the scroll wheel from switching your slot by accident mid-fight.", false);
    }

    public boolean blocksScroll() {
        return mc.currentScreen == null && (when.is("Always") || Combat.target(4000L) != null);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.named("view_week"), centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
