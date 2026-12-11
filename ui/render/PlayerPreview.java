package avira.ui.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLivingBase;

public final class PlayerPreview {

    private PlayerPreview() {
    }

    public static void draw(float x, float y, float scale, float yaw, EntityLivingBase entity) {
        GlStateManager.enableColorMaterial();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 50.0F);
        GlStateManager.scale(-scale, scale, scale);
        GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
        float bodyYaw = entity.renderYawOffset;
        float prevBodyYaw = entity.prevRenderYawOffset;
        float rotationYaw = entity.rotationYaw;
        float pitch = entity.rotationPitch;
        float prevHeadYaw = entity.prevRotationYawHead;
        float headYaw = entity.rotationYawHead;
        GlStateManager.rotate(135.0F, 0.0F, 1.0F, 0.0F);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.rotate(-135.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-8.0F, 1.0F, 0.0F, 0.0F);
        entity.renderYawOffset = yaw;
        entity.prevRenderYawOffset = yaw;
        entity.rotationYaw = yaw;
        entity.rotationPitch = 0.0F;
        entity.rotationYawHead = yaw;
        entity.prevRotationYawHead = yaw;
        RenderManager renderManager = Minecraft.getMinecraft().getRenderManager();
        renderManager.setPlayerViewY(180.0F);
        renderManager.setRenderShadow(false);
        renderManager.renderEntityWithPosYaw(entity, 0.0D, 0.0D, 0.0D, 0.0F, 1.0F);
        renderManager.setRenderShadow(true);
        entity.renderYawOffset = bodyYaw;
        entity.prevRenderYawOffset = prevBodyYaw;
        entity.rotationYaw = rotationYaw;
        entity.rotationPitch = pitch;
        entity.prevRotationYawHead = prevHeadYaw;
        entity.rotationYawHead = headYaw;
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.enableTexture2D();
    }
}
