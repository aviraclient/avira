package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public class UhcOverlayModule extends Module {

    private final NumberSetting goldSize = number("Gold size", 1f, 5f, 0.25f, 2.5f, "x");
    private final NumberSetting appleSize = number("Apple and head size", 1f, 5f, 0.25f, 2.5f, "x");
    private final BooleanSetting ores = bool("Gold ore too", true);

    public UhcOverlayModule() {
        super("UHC Overlay", "Makes dropped gold, golden apples and heads bigger so you spot them.", false);
    }

    public float scale(ItemStack stack) {
        if (stack == null) {
            return 1f;
        }
        Item item = stack.getItem();
        if (item == Items.gold_ingot || item == Items.gold_nugget || (ores.get() && item == Item.getItemFromBlock(Blocks.gold_ore))) {
            return goldSize.get();
        }
        if (item == Items.golden_apple || item == Items.skull || item == Items.apple) {
            return appleSize.get();
        }
        return 1f;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.named("military_tech"), centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
