package avira.modules.impl;

import java.util.HashSet;
import java.util.Set;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.Sounds;
import avira.modules.Toasts;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.music.Lyrics;
import avira.ui.render.Icons;
import net.minecraft.client.resources.I18n;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

public class EffectWarningsModule extends Module {

    private static final int COLOR = 0xFF6EA8FE;

    private final NumberSetting warnAt = number("Warn at", 3f, 30f, 1f, 5f, " s");
    private final BooleanSetting goodOnly = bool("Only helpful effects", true);
    private final BooleanSetting sound = bool("Play a sound", true);

    private final Set<Integer> warned = new HashSet<Integer>();

    public EffectWarningsModule() {
        super("Effect Warnings", "Warns you before speed, strength and other buffs run out.", false);
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null) {
            warned.clear();
            return;
        }
        Set<Integer> active = new HashSet<Integer>();
        for (PotionEffect effect : mc.thePlayer.getActivePotionEffects()) {
            Potion potion = Potion.potionTypes[effect.getPotionID()];
            if (potion == null || goodOnly.get() && potion.isBadEffect()) {
                continue;
            }
            active.add(effect.getPotionID());
            int seconds = effect.getDuration() / 20;
            if (seconds <= warnAt.get() && seconds > 0 && warned.add(effect.getPotionID())) {
                String name = Lyrics.clean(I18n.format(potion.getName()));
                Toasts.show("EFFECT", name + " runs out in " + seconds + "s", COLOR, 2500L);
                if (sound.get()) {
                    Sounds.play("Pling", 0.6f, 0.8f);
                }
            } else if (seconds > warnAt.get()) {
                warned.remove(effect.getPotionID());
            }
        }
        warned.retainAll(active);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.EFFECT_WARNINGS, centerX, centerY, maxHeight, COLOR);
    }
}
