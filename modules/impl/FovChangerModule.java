package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.init.Items;

public class FovChangerModule extends Module {

    private final NumberSetting strength = number("Sprint and speed FOV", 0f, 150f, 5f, 0f, "%");
    private final BooleanSetting keepBow = bool("Keep bow zoom", true);

    public FovChangerModule() {
        super("FOV Changer", "Control how much sprinting and speed effects stretch your FOV.", false);
    }

    public float apply(float vanilla, AbstractClientPlayer player) {
        if (keepBow.get() && player.isUsingItem() && player.getItemInUse() != null && player.getItemInUse().getItem() == Items.bow) {
            return vanilla;
        }
        return 1f + (vanilla - 1f) * strength.get() / 100f;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.named("360"), centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
