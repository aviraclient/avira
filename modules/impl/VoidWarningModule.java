package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.Sounds;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.ui.Theme;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;

public class VoidWarningModule extends Module {

    private final NumberSetting delay = number("Warn after falling", 0f, 1f, 0.05f, 0.15f, " s");
    private final BooleanSetting sound = bool("Sound", true);
    private final ModeSetting soundName = mode("Sound type", Sounds.NAMES).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return sound.get();
        }
    });

    private long fallingSince;
    private boolean warned;

    public VoidWarningModule() {
        super("Void Warning", "Warns you when there's nothing under you but the void.", false);
    }

    private boolean overVoid() {
        if (mc.thePlayer == null || mc.theWorld == null || mc.thePlayer.onGround || mc.thePlayer.capabilities.isFlying
                || mc.thePlayer.isInWater() || mc.thePlayer.posY < 0.0) {
            return false;
        }
        AxisAlignedBB box = mc.thePlayer.getEntityBoundingBox();
        double[][] corners = { { box.minX, box.minZ }, { box.minX, box.maxZ }, { box.maxX, box.minZ }, { box.maxX, box.maxZ } };
        int top = (int) Math.floor(box.minY);
        for (double[] corner : corners) {
            int x = (int) Math.floor(corner[0]);
            int z = (int) Math.floor(corner[1]);
            if (!mc.theWorld.isBlockLoaded(new BlockPos(x, 0, z))) {
                return false;
            }
            for (int y = top; y >= 0; y--) {
                if (mc.theWorld.getBlockState(new BlockPos(x, y, z)).getBlock().getMaterial() != Material.air) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public void onTick() {
        long now = Minecraft.getSystemTime();
        if (!overVoid()) {
            fallingSince = 0L;
            warned = false;
            return;
        }
        if (fallingSince == 0L) {
            fallingSince = now;
        }
        if (!warned && now - fallingSince >= delay.get() * 1000f) {
            warned = true;
            if (sound.get()) {
                Sounds.play(soundName.get(), 1f, 0.6f);
            }
        }
    }

    @Override
    public void onRender2D(int width, int height, float partialTicks) {
        if (!warned) {
            return;
        }
        float pulse = 0.55f + 0.45f * (float) Math.sin(Minecraft.getSystemTime() / 110.0);
        int red = 0xFF2B3B;
        float depth = Math.min(width, height) * 0.22f;
        RenderUtil.gradientV(0, height - depth, width, height, red, RenderUtil.withAlpha(red, 0.35f * pulse));
        float cx = width / 2f;
        float cy = height * 0.3f;
        int factor = RenderUtil.scaleFactor();
        Fonts.get(Face.SEMIBOLD, 16f, factor).draw("VOID", cx, cy, RenderUtil.withAlpha(0xFFFFFF, 0.6f + 0.4f * pulse), 0.2f, Align.CENTER);
        Fonts.get(Face.REGULAR, 8f, factor).draw("Nothing below you", cx, cy + 12f, RenderUtil.withAlpha(0xFFC0C8, 0.9f), 0f, Align.CENTER);
    }

    @Override
    protected void onDisable() {
        fallingSince = 0L;
        warned = false;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.named("gpp_maybe"), centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
