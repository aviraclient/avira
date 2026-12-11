package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.renderer.GlStateManager;

public class ItemPositionModule extends Module {

    private final NumberSetting x = number("Left / right", -1f, 1f, 0.05f, 0f, "");
    private final NumberSetting y = number("Up / down", -1f, 1f, 0.05f, 0f, "");
    private final NumberSetting z = number("Forward / back", -1f, 1f, 0.05f, 0f, "");
    private final NumberSetting size = number("Size", 0.4f, 1.5f, 0.05f, 1f, "x");

    public ItemPositionModule() {
        super("Item Position", "Move and resize the item in your hand.", false);
    }

    public void transform() {
        GlStateManager.translate(x.get() * 0.5f, y.get() * 0.5f, -z.get() * 0.5f);
        float s = size.get();
        GlStateManager.scale(s, s, s);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.ITEM_POSITION, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
