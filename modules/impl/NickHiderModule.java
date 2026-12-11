package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.TextSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.entity.AbstractClientPlayer;

public class NickHiderModule extends Module {

    private final TextSetting nickname = text("Nickname", "Player", "Name to show instead of yours", 16);
    private final BooleanSetting defaultSkin = bool("Use a default skin", false);

    public NickHiderModule() {
        super("Nick Hider", "Swaps your name everywhere on your screen, great for recording.", false);
    }

    public String apply(String text) {
        String name = mc.getSession() == null ? null : mc.getSession().getUsername();
        if (name == null || name.isEmpty() || nickname.isEmpty() || text.indexOf(name) < 0) {
            return text;
        }
        return text.replace(name, nickname.get());
    }

    public boolean hidesSkin(AbstractClientPlayer player) {
        return defaultSkin.get() && mc.getSession() != null && player.getName().equals(mc.getSession().getUsername());
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.named("person_off"), centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
