package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.Entity;

public class HidePlayersModule extends Module {

    private final ModeSetting which = mode("Hide", "Everyone", "Nearby only");
    private final NumberSetting radius = number("Radius", 1f, 16f, 1f, 4f, " blocks").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return which.is("Nearby only");
        }
    });

    public HidePlayersModule() {
        super("Hide Players", "Hides other players, handy in crowded lobbies.", false);
    }

    public boolean hides(Entity entity) {
        if (!(entity instanceof EntityOtherPlayerMP) || mc.thePlayer == null) {
            return false;
        }
        return which.is("Everyone") || entity.getDistanceSqToEntity(mc.thePlayer) <= radius.get() * radius.get();
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.HIDE_PLAYERS, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
