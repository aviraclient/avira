package avira.cosmetics;

import avira.AviraClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;

public class CosmeticsLayer implements LayerRenderer<AbstractClientPlayer> {

    private final RenderPlayer renderer;

    public CosmeticsLayer(RenderPlayer renderer) {
        this.renderer = renderer;
    }

    @Override
    public void doRenderLayer(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
            float netHeadYaw, float headPitch, float scale) {
        CosmeticsManager cosmetics = AviraClient.getInstance.getCosmeticsManager;
        if (cosmetics == null || player != Minecraft.getMinecraft().thePlayer || player.isInvisible()) {
            return;
        }
        float light = Math.max(0.35f, Math.min(1f, player.getBrightness(partialTicks) * 1.15f));
        for (Cosmetic.Type type : Cosmetic.Type.values()) {
            Cosmetic cosmetic = cosmetics.getEquipped(type);
            if (cosmetic == null) {
                continue;
            }
            GlStateManager.pushMatrix();
            if (player.isSneaking()) {
                GlStateManager.translate(0f, 0.2f, 0f);
            }
            ModelRenderer part = type.isOnHead() ? renderer.getMainModel().bipedHead : renderer.getMainModel().bipedBody;
            if (type != Cosmetic.Type.AURA) {
                part.postRender(scale);
            }
            GlStateManager.scale(scale, scale, scale);
            Shapes.begin(light);
            cosmetic.render(ageInTicks);
            Shapes.end();
            GlStateManager.popMatrix();
        }
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
