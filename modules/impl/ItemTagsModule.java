package avira.modules.impl;

import java.util.ArrayList;
import java.util.List;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;

public class ItemTagsModule extends Module {

    private final NumberSetting distance = number("Distance", 4f, 24f, 1f, 10f, " blocks");
    private final BooleanSetting count = bool("Show stack size", true);
    private final BooleanSetting background = bool("Background", true);
    private final NumberSetting size = number("Size", 0.5f, 1.5f, 0.1f, 1f, "x");

    public ItemTagsModule() {
        super("Item Tags", "Shows the name of dropped items near you.", false);
    }

    @Override
    public void onRender3D(float partialTicks) {
        if (mc.theWorld == null || mc.getRenderViewEntity() == null) {
            return;
        }
        Entity viewer = mc.getRenderViewEntity();
        double max = distance.get() * distance.get();
        List<EntityItem> items = new ArrayList<EntityItem>();
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (entity instanceof EntityItem && entity.getDistanceSqToEntity(viewer) <= max) {
                items.add((EntityItem) entity);
            }
        }
        if (items.isEmpty()) {
            return;
        }
        RenderManager rm = mc.getRenderManager();
        FontRenderer font = mc.fontRendererObj;
        mc.entityRenderer.disableLightmap();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        for (EntityItem item : items) {
            ItemStack stack = item.getEntityItem();
            if (stack == null) {
                continue;
            }
            String text = stack.getDisplayName() + (count.get() && stack.stackSize > 1 ? " x" + stack.stackSize : "");
            double x = item.lastTickPosX + (item.posX - item.lastTickPosX) * partialTicks - rm.viewerPosX;
            double y = item.lastTickPosY + (item.posY - item.lastTickPosY) * partialTicks - rm.viewerPosY + 0.65;
            double z = item.lastTickPosZ + (item.posZ - item.lastTickPosZ) * partialTicks - rm.viewerPosZ;
            float k = 0.02f * size.get();
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.rotate(-rm.playerViewY, 0f, 1f, 0f);
            GlStateManager.rotate(rm.playerViewX * (mc.gameSettings.thirdPersonView == 2 ? -1f : 1f), 1f, 0f, 0f);
            GlStateManager.scale(-k, -k, k);
            int width = font.getStringWidth(text) / 2;
            if (background.get()) {
                GlStateManager.disableTexture2D();
                Gui.drawRect(-width - 2, -2, width + 2, 9, 0x55000000);
                GlStateManager.enableTexture2D();
            }
            font.drawString(text, -width, 0, 0xFFFFFFFF);
            GlStateManager.popMatrix();
        }
        GlStateManager.disableBlend();
        mc.entityRenderer.enableLightmap();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.ITEM_TAGS, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
