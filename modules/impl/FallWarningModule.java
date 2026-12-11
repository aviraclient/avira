package avira.modules.impl;

import java.util.Locale;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import avira.ui.Theme;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.potion.Potion;

public class FallWarningModule extends TextModule {

    private final BooleanSetting lethalFlash = bool("Flash when it would kill you", true);

    public FallWarningModule() {
        super("Fall Warning", "Shows how much damage your current fall will do when you land.", false, 0.47f, 0.62f);
    }

    private float damage() {
        if (mc.thePlayer == null || mc.thePlayer.onGround || mc.thePlayer.capabilities.isFlying
                || mc.thePlayer.capabilities.disableDamage || mc.thePlayer.isInWater() || mc.thePlayer.isOnLadder()
                || mc.thePlayer.motionY >= 0.0) {
            return 0f;
        }
        float safe = 3f;
        if (mc.thePlayer.isPotionActive(Potion.jump)) {
            safe += mc.thePlayer.getActivePotionEffect(Potion.jump).getAmplifier() + 1;
        }
        return Math.max(0f, (float) Math.ceil(mc.thePlayer.fallDistance - safe));
    }

    private boolean lethal() {
        return damage() >= mc.thePlayer.getHealth() + mc.thePlayer.getAbsorptionAmount();
    }

    @Override
    public boolean hasLiveData() {
        return damage() > 0f;
    }

    @Override
    protected String label() {
        return "Fall";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        float hearts = (preview ? 6f : damage()) / 2f;
        return String.format(Locale.ROOT, hearts == Math.floor(hearts) ? "-%.0f hearts" : "-%.1f hearts", hearts);
    }

    @Override
    protected int valueColor(boolean preview) {
        if (preview) {
            return Theme.WARN;
        }
        return lethal() ? 0xFFFF3B4E : damage() >= 6f ? Theme.WARN : accentColor.get();
    }

    @Override
    public void onRender2D(int width, int height, float partialTicks) {
        if (!lethalFlash.get() || !hasLiveData() || !lethal()) {
            return;
        }
        float pulse = 0.25f + 0.2f * (float) Math.sin(Minecraft.getSystemTime() / 90.0);
        int solid = RenderUtil.withAlpha(0xFF2B3B, pulse);
        int clear = 0xFF2B3B;
        float depth = Math.min(width, height) * 0.16f;
        RenderUtil.gradientV(0, 0, width, depth, solid, clear);
        RenderUtil.gradientV(0, height - depth, width, height, clear, solid);
    }
}
