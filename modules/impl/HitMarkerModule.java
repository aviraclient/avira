package avira.modules.impl;

import avira.ui.Theme;
import avira.modules.Module;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

public class HitMarkerModule extends Module {

    private static final int CONFIRM_TICKS = 4;

    private final ColorSetting color = color("Color", 0xFFFFFFFF);
    private final ColorSetting killColor = color("Kill color", Theme.BAD);
    private final NumberSetting size = number("Size", 3f, 12f, 1f, 6f, " px");
    private final NumberSetting duration = number("Duration", 0.1f, 1f, 0.05f, 0.35f, "s");
    private final BooleanSetting confirmed = bool("Only confirmed hits", true);

    private EntityLivingBase pending;
    private int pendingTicks;
    private long shownAt;
    private boolean kill;

    public HitMarkerModule() {
        super("Hit Marker", "Flashes an X on your crosshair when a hit lands.", false);
    }

    @Override
    public void onAttack(Entity target) {
        if (!(target instanceof EntityLivingBase)) {
            return;
        }
        if (confirmed.get()) {
            pending = (EntityLivingBase) target;
            pendingTicks = 0;
        } else {
            show(false);
        }
    }

    @Override
    public void onTick() {
        if (pending == null) {
            return;
        }
        if (pending.hurtTime > 0 && pending.hurtTime >= pending.maxHurtTime - 2) {
            show(pending.getHealth() <= 0f || pending.isDead);
            pending = null;
        } else if (++pendingTicks > CONFIRM_TICKS) {
            pending = null;
        }
    }

    private void show(boolean killed) {
        shownAt = Minecraft.getSystemTime();
        kill = killed;
    }

    @Override
    public void onRender2D(int width, int height, float partialTicks) {
        if (mc.currentScreen != null || mc.gameSettings.thirdPersonView != 0) {
            return;
        }
        float t = (Minecraft.getSystemTime() - shownAt) / (duration.get() * 1000f);
        if (t >= 1f || shownAt == 0L) {
            return;
        }
        float pop = t < 0.15f ? 1.25f - t / 0.15f * 0.25f : 1f;
        float alpha = t < 0.5f ? 1f : 1f - (t - 0.5f) / 0.5f;
        drawMarker(width / 2f, height / 2f, size.get() * pop, RenderUtil.withAlpha((kill ? killColor.get() : color.get()) & 0xFFFFFF, alpha), 1.5f);
    }

    private static void drawMarker(float cx, float cy, float length, int color, float width) {
        float gap = 2.5f;
        float[][] arms = { { -1f, -1f }, { 1f, -1f }, { -1f, 1f }, { 1f, 1f } };
        for (float[] arm : arms) {
            float[] line = { cx + arm[0] * gap, cy + arm[1] * gap, cx + arm[0] * (gap + length), cy + arm[1] * (gap + length) };
            RenderUtil.polyline(line, line.length, false, width * RenderUtil.scaleFactor(), color, false);
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        float t = (Minecraft.getSystemTime() % 900L) / 900f;
        float alpha = t < 0.5f ? 1f : 1f - (t - 0.5f) / 0.5f;
        RenderUtil.rect(centerX - 0.5f, centerY - 4f, centerX + 0.5f, centerY + 4f, 0x88FFFFFF);
        RenderUtil.rect(centerX - 4f, centerY - 0.5f, centerX + 4f, centerY + 0.5f, 0x88FFFFFF);
        drawMarker(centerX, centerY, maxHeight * 0.22f, RenderUtil.withAlpha(color.get() & 0xFFFFFF, alpha), 2f);
    }
}
