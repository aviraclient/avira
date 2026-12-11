package avira.modules.impl;

import avira.ui.Theme;
import org.lwjgl.opengl.GL11;

import avira.modules.Module;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.render.RenderUtil;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;

public class HitboxesModule extends Module {

    private final ModeSetting targets = mode("Show for", "Players", "Mobs", "Everything");
    private final BooleanSetting own = bool("Your own in F5", false);
    private final ColorSetting color = color("Color", 0xFFFFFFFF);
    private final ColorSetting targetColor = color("Color when aimed at", Theme.BAD);
    private final NumberSetting opacity = number("Opacity", 10f, 100f, 5f, 80f, "%");
    private final NumberSetting width = number("Line width", 1f, 5f, 0.5f, 1.5f, " px");
    private final BooleanSetting margin = bool("Include hit margin", true);
    private final BooleanSetting eyeLine = bool("Eye height line", false);
    private final BooleanSetting lookLine = bool("Look direction", false);

    public HitboxesModule() {
        super("Hitboxes", "Shows the boxes you can hit players in.", false);
    }

    public boolean shows(Entity entity) {
        if (entity == mc.getRenderViewEntity() && !own.get()) {
            return false;
        }
        if (targets.is("Players")) {
            return entity instanceof EntityPlayer;
        }
        if (targets.is("Mobs")) {
            return entity instanceof EntityLivingBase;
        }
        return true;
    }

    public boolean draw(Entity entity, double x, double y, double z, float partialTicks) {
        if (!shows(entity)) {
            return false;
        }
        GlStateManager.depthMask(false);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GL11.glLineWidth(width.get());

        AxisAlignedBB bounds = entity.getEntityBoundingBox();
        if (margin.get()) {
            double border = entity.getCollisionBorderSize();
            bounds = bounds.expand(border, border, border);
        }
        AxisAlignedBB box = new AxisAlignedBB(bounds.minX - entity.posX + x, bounds.minY - entity.posY + y, bounds.minZ - entity.posZ + z,
                bounds.maxX - entity.posX + x, bounds.maxY - entity.posY + y, bounds.maxZ - entity.posZ + z);
        boolean aimed = mc.objectMouseOver != null && mc.objectMouseOver.entityHit == entity;
        int c = (aimed ? targetColor : color).get();
        int alpha = Math.round(opacity.get() / 100f * 255f);
        RenderGlobal.drawOutlinedBoundingBox(box, c >> 16 & 255, c >> 8 & 255, c & 255, alpha);

        if (eyeLine.get() && entity instanceof EntityLivingBase) {
            double half = entity.width / 2.0;
            double eye = y + entity.getEyeHeight();
            RenderGlobal.drawOutlinedBoundingBox(new AxisAlignedBB(x - half, eye - 0.01, z - half, x + half, eye + 0.01, z + half), 255, 92, 108, alpha);
        }
        if (lookLine.get()) {
            Vec3 look = entity.getLook(partialTicks);
            double eye = y + entity.getEyeHeight();
            Tessellator tessellator = Tessellator.getInstance();
            WorldRenderer wr = tessellator.getWorldRenderer();
            wr.begin(GL11.GL_LINE_STRIP, DefaultVertexFormats.POSITION_COLOR);
            wr.pos(x, eye, z).color(110, 168, 254, alpha).endVertex();
            wr.pos(x + look.xCoord * 2.0, eye + look.yCoord * 2.0, z + look.zCoord * 2.0).color(110, 168, 254, alpha).endVertex();
            tessellator.draw();
        }

        GL11.glLineWidth(1f);
        GlStateManager.enableTexture2D();
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        return true;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        float h = maxHeight * 0.8f;
        float w = h * 0.42f;
        float lineWidth = Math.max(1f, width.get() * RenderUtil.scaleFactor() / 2f);
        int c = RenderUtil.withAlpha(color.get(), Math.max(0.4f, opacity.get() / 100f));
        RenderUtil.roundedRect(centerX - w * 0.32f, centerY - h * 0.42f, w * 0.64f, h * 0.84f, w * 0.1f, 0x2E6EA8FE);
        RenderUtil.polyline(new float[] { centerX - w / 2f, centerY - h / 2f, centerX + w / 2f, centerY - h / 2f, centerX + w / 2f, centerY + h / 2f,
                centerX - w / 2f, centerY + h / 2f }, 8, true, lineWidth, c, true);
        if (eyeLine.get()) {
            RenderUtil.rect(centerX - w / 2f, centerY - h * 0.33f, centerX + w / 2f, centerY - h * 0.33f + 1f, Theme.BAD);
        }
    }
}
