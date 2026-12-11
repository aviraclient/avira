package avira.modules.impl;

import java.util.Locale;

import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.ui.Theme;
import avira.ui.font.AviraFont.Align;
import avira.ui.render.RenderUtil;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;

public class BreakProgressModule extends HudModule {

    private static final float PAD = 5f;
    private static final float WIDTH = 92f;

    private final BooleanSetting showName = bool("Show block name", true);
    private final BooleanSetting showTime = bool("Show time left", true);

    public BreakProgressModule() {
        super("Break Progress", "How far along you are breaking a block, and how long is left.", false, 0.53f, 0.53f);
    }

    private BlockPos pos() {
        if (mc.playerController == null || mc.theWorld == null || mc.thePlayer == null || !mc.playerController.getIsHittingBlock()) {
            return null;
        }
        BlockPos pos = mc.playerController.getCurrentBlock();
        return pos == null || mc.theWorld.getBlockState(pos).getBlock().getMaterial() == Material.air ? null : pos;
    }

    @Override
    public boolean hasLiveData() {
        return pos() != null;
    }

    private float progress(boolean preview) {
        return preview ? 0.62f : Math.max(0f, Math.min(1f, mc.playerController.getBlockDamage()));
    }

    private String name(boolean preview) {
        if (preview) {
            return "End Stone";
        }
        Block block = mc.theWorld.getBlockState(pos()).getBlock();
        ItemStack stack = new ItemStack(block, 1, block.getDamageValue(mc.theWorld, pos()));
        return stack.getItem() == null ? block.getLocalizedName() : stack.getDisplayName();
    }

    private String timeLeft(boolean preview) {
        if (preview) {
            return "0.4s";
        }
        BlockPos pos = pos();
        float perTick = mc.theWorld.getBlockState(pos).getBlock().getPlayerRelativeBlockHardness(mc.thePlayer, mc.theWorld, pos);
        if (perTick <= 0f) {
            return "-";
        }
        float ticks = (1f - progress(false)) / perTick;
        return String.format(Locale.ROOT, "%.1fs", ticks / 20f);
    }

    @Override
    protected float elementWidth(boolean preview) {
        return WIDTH;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return PAD * 2f + (showName.get() ? 10f : 0f) + 4f;
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        background(x, y, WIDTH * scale, elementHeight(preview) * scale, scale);
        float p = progress(preview);
        float left = x + PAD * scale;
        float right = x + (WIDTH - PAD) * scale;
        float barY = y + PAD * scale;
        if (showName.get()) {
            float mid = barY + 3.5f * scale;
            drawText(name(preview), left, mid, textColor.get(), 7f, scale, false, Align.LEFT);
            String tail = Math.round(p * 100f) + "%" + (showTime.get() ? "  " + timeLeft(preview) : "");
            drawText(tail, right, mid, accentColor.get(), 7f, scale, true, Align.RIGHT);
            barY += 10f * scale;
        }
        float h = 4f * scale;
        RenderUtil.roundedRect(left, barY, right - left, h, h / 2f, RenderUtil.withAlpha(textColor.get() & 0xFFFFFF, 0.15f));
        if (p > 0f) {
            int from = RenderUtil.lerpColor(Theme.WARN, accentColor.get(), 0.3f);
            int to = p >= 0.999f ? Theme.GOOD : accentColor.get();
            RenderUtil.roundedRectGradient(left, barY, Math.max(h, (right - left) * p), h, h / 2f, from, to, to, from);
        }
    }
}
