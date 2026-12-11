package avira.modules.impl;

import avira.ui.Theme;
import avira.modules.Combat;
import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.font.AviraFont.Align;
import avira.ui.render.RenderUtil;
import net.minecraft.entity.EntityLivingBase;

public class HitTimingModule extends HudModule {

    private static final float PAD = 5f;
    private static final float WIDTH = 96f;
    private static final float ROW = 13f;

    private final NumberSetting forgetAfter = number("Forget target after", 2f, 15f, 1f, 5f, " s");
    private final BooleanSetting showOwn = bool("Show your own window", true);

    private float partialTicks;

    public HitTimingModule() {
        super("Hit Timing", "Shows when your next hit can deal damage, from the target's red flash.", false, 0.53f, 0.56f);
    }

    @Override
    public void onRender2D(int screenWidth, int screenHeight, float partialTicks) {
        this.partialTicks = partialTicks;
    }

    private EntityLivingBase target() {
        return Combat.target((long) (forgetAfter.get() * 1000f));
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && target() != null;
    }

    private int rows() {
        return showOwn.get() ? 2 : 1;
    }

    @Override
    protected float elementWidth(boolean preview) {
        return WIDTH;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return PAD * 2f + rows() * ROW - 3f;
    }

    private float window(EntityLivingBase entity, float partialTicks) {
        if (entity == null || entity.maxHurtTime <= 0 || entity.hurtTime <= 0) {
            return 0f;
        }
        return Math.max(0f, Math.min(1f, (entity.hurtTime - partialTicks) / entity.maxHurtTime));
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        background(x, y, WIDTH * scale, elementHeight(preview) * scale, scale);
        float targetWindow = preview ? 0.35f : window(target(), partialTicks);
        float ownWindow = preview ? 0f : window(mc.thePlayer, partialTicks);
        float rowY = y + PAD * scale;
        row(x, rowY, scale, "Target", targetWindow);
        if (showOwn.get()) {
            row(x, rowY + ROW * scale, scale, "You", ownWindow);
        }
    }

    private void row(float x, float y, float scale, String name, float window) {
        float mid = y + 4f * scale;
        float left = x + PAD * scale;
        float right = x + (WIDTH - PAD) * scale;
        drawText(name, left, mid, textColor.get(), 7f, scale, false, Align.LEFT);
        boolean ready = window <= 0f;
        drawText(ready ? "READY" : Math.round(window * 10f) + "t", right, mid, ready ? Theme.GOOD : accentColor.get(), 7f, scale, true, Align.RIGHT);
        float barLeft = left + 30f * scale;
        float barRight = right - 26f * scale;
        float h = 3f * scale;
        float barY = mid - h / 2f;
        RenderUtil.roundedRect(barLeft, barY, barRight - barLeft, h, h / 2f, RenderUtil.withAlpha(textColor.get() & 0xFFFFFF, 0.15f));
        if (!ready) {
            RenderUtil.roundedRect(barLeft, barY, Math.max(h, (barRight - barLeft) * window), h, h / 2f, accentColor.get());
        }
    }
}
