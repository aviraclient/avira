package avira.modules.impl;

import java.util.Locale;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;
import avira.ui.render.WorldText;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityTNTPrimed;

public class TntCountdownModule extends Module {

    private final NumberSetting range = number("Range", 8f, 64f, 4f, 32f, " blocks");
    private final NumberSetting size = number("Text size", 0.6f, 2f, 0.1f, 1f, "x");
    private final BooleanSetting throughWalls = bool("Show through walls", false);

    public TntCountdownModule() {
        super("TNT Countdown", "Shows how long until lit TNT explodes, above the block.", false);
    }

    @Override
    public void onRender3D(float partialTicks) {
        if (mc.theWorld == null || mc.thePlayer == null) {
            return;
        }
        RenderManager rm = mc.getRenderManager();
        double max = range.get() * range.get();
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityTNTPrimed) || entity.getDistanceSqToEntity(mc.thePlayer) > max) {
                continue;
            }
            EntityTNTPrimed tnt = (EntityTNTPrimed) entity;
            float seconds = Math.max(0f, (tnt.fuse - partialTicks) / 20f);
            int color = RenderUtil.lerpColor(0xFFFF4D5E, Theme.GOOD, Math.min(1f, seconds / 4f));
            double x = tnt.lastTickPosX + (tnt.posX - tnt.lastTickPosX) * partialTicks - rm.viewerPosX;
            double y = tnt.lastTickPosY + (tnt.posY - tnt.lastTickPosY) * partialTicks - rm.viewerPosY + 1.4;
            double z = tnt.lastTickPosZ + (tnt.posZ - tnt.lastTickPosZ) * partialTicks - rm.viewerPosZ;
            WorldText.draw(new String[] { String.format(Locale.ROOT, "%.2f", seconds) }, new int[] { color }, x, y, z, size.get(), throughWalls.get());
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.named("hourglass_bottom"), centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
