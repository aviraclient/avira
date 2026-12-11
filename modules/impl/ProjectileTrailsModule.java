package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.util.EnumParticleTypes;

public class ProjectileTrailsModule extends Module {

    private final ModeSetting particle = mode("Trail", "Flame", "Magic", "Hearts", "Notes", "Clouds");
    private final NumberSetting density = number("Density", 1f, 5f, 1f, 2f, "");

    public ProjectileTrailsModule() {
        super("Projectile Trails", "A particle trail behind your own arrows and rod.", false);
    }

    private EnumParticleTypes type() {
        if (particle.is("Magic")) {
            return EnumParticleTypes.SPELL_WITCH;
        }
        if (particle.is("Hearts")) {
            return EnumParticleTypes.HEART;
        }
        if (particle.is("Notes")) {
            return EnumParticleTypes.NOTE;
        }
        if (particle.is("Clouds")) {
            return EnumParticleTypes.CLOUD;
        }
        return EnumParticleTypes.FLAME;
    }

    @Override
    public void onTick() {
        if (mc.theWorld == null || mc.thePlayer == null) {
            return;
        }
        for (Entity entity : mc.theWorld.loadedEntityList) {
            boolean mine = entity instanceof EntityArrow && ((EntityArrow) entity).shootingEntity == mc.thePlayer
                    || entity instanceof EntityFishHook && ((EntityFishHook) entity).angler == mc.thePlayer;
            if (!mine) {
                continue;
            }
            double speed = entity.motionX * entity.motionX + entity.motionY * entity.motionY + entity.motionZ * entity.motionZ;
            if (speed < 0.01) {
                continue;
            }
            for (int i = 0; i < (int) density.get(); i++) {
                double t = i / density.get();
                mc.theWorld.spawnParticle(type(), entity.posX - entity.motionX * t, entity.posY - entity.motionY * t, entity.posZ - entity.motionZ * t,
                        0.0, 0.0, 0.0);
            }
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.TRAILS, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
