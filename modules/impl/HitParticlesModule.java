package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumParticleTypes;

public class HitParticlesModule extends Module {

    private final BooleanSetting sharpness = bool("Always sharpness particles", true);
    private final BooleanSetting critical = bool("Always critical particles", false);
    private final NumberSetting multiplier = number("Multiplier", 1f, 5f, 1f, 1f, "x");

    public HitParticlesModule() {
        super("Hit Particles", "More particles when you hit someone.", false);
    }

    @Override
    public void onAttack(Entity target) {
        if (!(target instanceof EntityLivingBase) || mc.effectRenderer == null) {
            return;
        }
        for (int i = 0; i < (int) multiplier.get(); i++) {
            if (sharpness.get()) {
                mc.effectRenderer.emitParticleAtEntity(target, EnumParticleTypes.CRIT_MAGIC);
            }
            if (critical.get()) {
                mc.effectRenderer.emitParticleAtEntity(target, EnumParticleTypes.CRIT);
            }
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.HIT_PARTICLES, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
