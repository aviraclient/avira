package avira.modules.impl;

import org.lwjgl.opengl.GL11;

import avira.modules.Module;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.ui.Theme;
import avira.ui.render.RenderUtil;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumChatFormatting;

public class NametagsModule extends Module {

    private static final String HEART = String.valueOf((char) 0x2764);

    private final ModeSetting style = mode("Style", "Modern", "Vanilla");
    private final BooleanSetting showOwn = bool("Show your own in F5", true);
    private final ModeSetting health = mode("Health", "Off", "Number", "Bar");
    private final Setting.Condition modern = new Setting.Condition() {
        @Override
        public boolean test() {
            return style.is("Modern");
        }
    };
    private final BooleanSetting shadow = bool("Text shadow", true).visibleWhen(modern);
    private final NumberSetting background = number("Background opacity", 0f, 100f, 5f, 40f, "%").visibleWhen(modern);
    private final BooleanSetting outline = bool("Outline", true).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return style.is("Modern");
        }
    });
    private final ColorSetting outlineColor = color("Outline color", Theme.ACCENT).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return style.is("Modern") && outline.get();
        }
    });
    private final NumberSetting size = number("Size", 0.5f, 2f, 0.1f, 1f, "x").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return style.is("Modern");
        }
    });

    public NametagsModule() {
        super("Nametags", "Cleaner name tags, health, and your own in F5.", false);
    }

    public boolean showOwn() {
        return showOwn.get();
    }

    public boolean custom() {
        return style.is("Modern");
    }

    public String decorate(EntityLivingBase entity, String name) {
        boolean number = health.is("Number") || health.is("Bar") && !custom();
        if (!number || !(entity instanceof EntityPlayer)) {
            return name;
        }
        return name + " " + EnumChatFormatting.RED + (int) Math.ceil(entity.getHealth()) + HEART;
    }

    public boolean draw(Entity entity, String text, double x, double y, double z, int maxDistance, RenderManager renderManager) {
        if (!custom()) {
            return false;
        }
        if (renderManager.livingPlayer != null && entity.getDistanceSqToEntity(renderManager.livingPlayer) > maxDistance * maxDistance) {
            return true;
        }
        FontRenderer font = mc.fontRendererObj;
        boolean sneaking = entity.isSneaking();
        boolean bar = health.is("Bar") && entity instanceof EntityLivingBase && text.contains(entity.getName());
        float scale = 0.016666668f * 1.6f * size.get();
        float width = font.getStringWidth(text);
        float half = width / 2f;
        float opacity = background.get() / 100f * (sneaking ? 0.6f : 1f);

        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + entity.height + 0.5f, (float) z);
        GL11.glNormal3f(0f, 1f, 0f);
        GlStateManager.rotate(-renderManager.playerViewY, 0f, 1f, 0f);
        GlStateManager.rotate(renderManager.playerViewX, 1f, 0f, 0f);
        GlStateManager.scale(-scale, -scale, scale);
        GlStateManager.translate(0f, -(size.get() - 1f) * 6f, 0f);
        GlStateManager.disableLighting();
        GlStateManager.enableDepth();
        GlStateManager.depthMask(false);

        float top = -3f;
        float height = 13f + (bar ? 3f : 0f);
        if (opacity > 0f) {
            RenderUtil.roundedRect(-half - 4f, top, width + 8f, height, 3.5f, RenderUtil.withAlpha(0x0E0914, opacity));
        }
        if (outline.get()) {
            RenderUtil.roundedOutline(-half - 4f, top, width + 8f, height, 3.5f, 0.7f, RenderUtil.withAlpha(outlineColor.get(), sneaking ? 0.35f : 0.8f));
        }
        if (bar) {
            EntityLivingBase living = (EntityLivingBase) entity;
            float fraction = Math.max(0f, Math.min(1f, living.getHealth() / living.getMaxHealth()));
            int fill = RenderUtil.lerpColor(Theme.BAD, fraction > 0.5f ? Theme.GOOD : Theme.WARN, fraction > 0.5f ? (fraction - 0.5f) * 2f : fraction * 2f);
            RenderUtil.roundedRect(-half, 9.5f, width, 1.8f, 0.9f, 0x40FFFFFF);
            RenderUtil.roundedRect(-half, 9.5f, Math.max(1.8f, width * fraction), 1.8f, 0.9f, fill);
        }

        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        font.drawString(text, -half, 0f, sneaking ? 0x90FFFFFF : 0xFFFFFFFF, shadow.get() && !sneaking);

        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
        return true;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        boolean modern = custom();
        String text = health.is("Number") || health.is("Bar") && !modern ? "Notch " + EnumChatFormatting.RED + "20" + HEART : "Notch";
        float k = Math.min(maxHeight / 24f, maxWidth / 70f);
        float w = mc.fontRendererObj.getStringWidth(text) * k;
        boolean bar = health.is("Bar") && modern;
        float h = (13f + (bar ? 3f : 0f)) * k;
        float left = centerX - w / 2f - 4f * k;
        float top = centerY - h / 2f;
        float opacity = modern ? Math.max(0.08f, background.get() / 100f) : 0.25f;
        if (modern) {
            RenderUtil.roundedRect(left, top, w + 8f * k, h, 3.5f * k, RenderUtil.withAlpha(0x0E0914, opacity));
            if (outline.get()) {
                RenderUtil.roundedOutline(left, top, w + 8f * k, h, 3.5f * k, Math.max(1f, 0.7f * k * RenderUtil.scaleFactor() / 2f) / RenderUtil.scaleFactor(),
                        RenderUtil.withAlpha(outlineColor.get(), 0.8f));
            }
            if (bar) {
                RenderUtil.roundedRect(centerX - w / 2f, top + 12.5f * k, w, 1.8f * k, 0.9f * k, 0x40FFFFFF);
                RenderUtil.roundedRect(centerX - w / 2f, top + 12.5f * k, w * 0.7f, 1.8f * k, 0.9f * k, 0xFF8BE36C);
            }
        } else {
            RenderUtil.rect(left + 3f * k, top + 2f * k, left + w + 5f * k, top + 11f * k, RenderUtil.withAlpha(0x000000, opacity));
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(centerX - w / 2f, top + 3f * k, 0f);
        GlStateManager.scale(k, k, 1f);
        mc.fontRendererObj.drawString(text, 0f, 0f, RenderUtil.applyOpacity(0xFFFFFFFF), modern && shadow.get());
        GlStateManager.popMatrix();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }
}
