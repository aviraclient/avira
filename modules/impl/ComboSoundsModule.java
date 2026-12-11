package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.Sounds;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

public class ComboSoundsModule extends Module {

    private static final int CONFIRM_TICKS = 4;
    private static final long RESET_MS = 2500L;

    private final ModeSetting sound = mode("Sound", Sounds.NAMES);
    private final NumberSetting volume = number("Volume", 10f, 100f, 5f, 70f, "%");
    private final NumberSetting step = number("Pitch step", 0.02f, 0.2f, 0.02f, 0.08f, "");

    private EntityLivingBase pending;
    private int pendingTicks;
    private int combo;
    private long lastHit;

    public ComboSoundsModule() {
        super("Combo Sounds", "Each hit in a combo plays a higher note.", false);
    }

    @Override
    public void onAttack(Entity target) {
        if (target instanceof EntityLivingBase) {
            pending = (EntityLivingBase) target;
            pendingTicks = 0;
        }
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null) {
            combo = 0;
            pending = null;
            return;
        }
        long now = Minecraft.getSystemTime();
        if (mc.thePlayer.hurtTime > 0 && mc.thePlayer.hurtTime >= mc.thePlayer.maxHurtTime - 1 || now - lastHit > RESET_MS) {
            combo = 0;
        }
        if (pending == null) {
            return;
        }
        if (pending.hurtTime > 0 && pending.hurtTime >= pending.maxHurtTime - 2) {
            combo++;
            lastHit = now;
            Sounds.play(sound.get(), volume.get() / 100f, Math.min(2f, 0.7f + combo * step.get()));
            pending = null;
        } else if (++pendingTicks > CONFIRM_TICKS) {
            pending = null;
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.HIT_SOUNDS, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
