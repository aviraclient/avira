package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.ui.render.Icons;

public class GlintColorModule extends Module {

    private static final float ARMOR_DIM = 0.76f;

    private final ColorSetting color = color("Glint color", 0xFF8040CC);
    private final BooleanSetting armor = bool("Armor glint", true);

    public GlintColorModule() {
        super("Glint Color", "Recolors the enchant shimmer on items and armor.", false);
    }

    public int itemColor() {
        return 0xFF000000 | color.get() & 0xFFFFFF;
    }

    public float[] armorColor(float red, float green, float blue) {
        if (!armor.get()) {
            return new float[] { red, green, blue };
        }
        int c = color.get();
        return new float[] { (c >> 16 & 255) / 255f * ARMOR_DIM, (c >> 8 & 255) / 255f * ARMOR_DIM, (c & 255) / 255f * ARMOR_DIM };
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.GLINT, centerX, centerY, maxHeight, itemColor());
    }
}
