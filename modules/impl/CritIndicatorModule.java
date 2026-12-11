package avira.modules.impl;

import avira.ui.Theme;
import avira.modules.Module;
import avira.modules.Sounds;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts;
import avira.ui.font.Fonts.Face;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;

public class CritIndicatorModule extends Module {

    private static final long SHOW = 650L;

    private final ColorSetting color = color("Color", Theme.WARN);
    private final BooleanSetting sound = bool("Play a sound", false);

    private long critAt;

    public CritIndicatorModule() {
        super("Crit Indicator", "Shows CRIT! when your hit is a critical.", false);
    }

    private boolean critical() {
        return mc.thePlayer.fallDistance > 0f && !mc.thePlayer.onGround && !mc.thePlayer.isOnLadder() && !mc.thePlayer.isInWater()
                && !mc.thePlayer.isPotionActive(Potion.blindness) && mc.thePlayer.ridingEntity == null;
    }

    @Override
    public void onAttack(Entity target) {
        if (mc.thePlayer == null || !(target instanceof EntityLivingBase) || !critical()) {
            return;
        }
        critAt = Minecraft.getSystemTime();
        if (sound.get()) {
            Sounds.play("Click", 0.6f, 1.6f);
        }
    }

    @Override
    public void onRender2D(int width, int height, float partialTicks) {
        long age = Minecraft.getSystemTime() - critAt;
        if (critAt == 0L || age > SHOW || mc.currentScreen != null) {
            return;
        }
        float t = age / (float) SHOW;
        float pop = t < 0.2f ? 0.7f + t / 0.2f * 0.5f : 1.2f - (t - 0.2f) * 0.25f;
        float alpha = t < 0.6f ? 1f : 1f - (t - 0.6f) / 0.4f;
        draw(width / 2f, height / 2f - 16f - t * 6f, pop, alpha);
    }

    private void draw(float x, float y, float size, float alpha) {
        Fonts.get(Face.SEMIBOLD, 9f * size, RenderUtil.scaleFactor()).draw("CRIT!", x, y, RenderUtil.withAlpha(color.get(), alpha), 0.06f, Align.CENTER);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Fonts.get(Face.SEMIBOLD, maxHeight * 0.32f, RenderUtil.scaleFactor()).draw("CRIT!", centerX, centerY, color.get(), 0.06f, Align.CENTER);
    }
}
