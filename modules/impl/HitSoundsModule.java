package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.Sounds;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

public class HitSoundsModule extends Module {

    private final ModeSetting sound = mode("Sound", Sounds.NAMES);
    private final NumberSetting volume = number("Volume", 10f, 100f, 5f, 60f, "%");
    private final NumberSetting pitch = number("Pitch", 50f, 200f, 5f, 100f, "%");
    private final BooleanSetting onlyLanding = bool("Only hits that land", true);
    private final BooleanSetting playersOnly = bool("Players only", false);

    public HitSoundsModule() {
        super("Hit Sounds", "Plays a sound every time you hit someone.", false);
    }

    @Override
    public void onAttack(Entity target) {
        if (!(target instanceof EntityLivingBase)) {
            return;
        }
        if (playersOnly.get() && !(target instanceof EntityPlayer)) {
            return;
        }
        if (onlyLanding.get() && ((EntityLivingBase) target).hurtTime > 0) {
            return;
        }
        Sounds.play(sound.get(), volume.get() / 100f, pitch.get() / 100f);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.HIT_SOUNDS, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
