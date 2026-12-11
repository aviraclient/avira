package avira.modules.impl;

import java.util.Locale;

import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.Widgets;
import avira.ui.font.AviraFont.Align;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public class TargetHudModule extends HudModule {

    private static final float WIDTH = 124f;
    private static final float PAD = 6f;
    private static final float HEAD = 28f;
    private static final float ARMOR_ROW = 12f;

    private final BooleanSetting playersOnly = bool("Players only", true);
    private final BooleanSetting showArmor = bool("Show armor", true);
    private final BooleanSetting showDistance = bool("Show distance", false);
    private final ModeSetting barColor = mode("Health bar", "By health", "Accent");
    private final NumberSetting hideAfter = number("Hide after", 2f, 15f, 1f, 5f, " s");

    private EntityLivingBase target;
    private long lastHit;
    private float shownHealth = -1f;

    public TargetHudModule() {
        super("Target HUD", "Shows the health and armor of the player you're fighting.", false, 0.53f, 0.55f);
    }

    @Override
    public void onAttack(Entity entity) {
        if (entity instanceof EntityLivingBase && (!playersOnly.get() || entity instanceof EntityPlayer)) {
            if (entity != target) {
                shownHealth = -1f;
            }
            target = (EntityLivingBase) entity;
            lastHit = Minecraft.getSystemTime();
        }
    }

    @Override
    public boolean hasLiveData() {
        if (target == null || mc.theWorld == null || target.isDead || target.getHealth() <= 0f) {
            return false;
        }
        return Minecraft.getSystemTime() - lastHit < hideAfter.get() * 1000f;
    }

    @Override
    protected float elementWidth(boolean preview) {
        return WIDTH;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return PAD * 2f + HEAD + (showArmor.get() ? ARMOR_ROW + 2f : 0f);
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        float w = WIDTH * scale;
        background(x, y, w, elementHeight(preview) * scale, scale);

        String name = preview ? "Notch" : target.getName();
        float health = preview ? 14f : target.getHealth();
        float maxHealth = preview ? 20f : target.getMaxHealth();
        float absorption = preview ? 4f : target.getAbsorptionAmount();
        shownHealth = shownHealth < 0f || preview ? health : Widgets.approach(shownHealth, health, 0.05f, 6f);

        float headSize = HEAD * scale;
        float left = x + PAD * scale;
        float top = y + PAD * scale;
        boolean player = preview || target instanceof AbstractClientPlayer;
        if (player) {
            ResourceLocation skin = preview ? DefaultPlayerSkin.getDefaultSkinLegacy() : ((AbstractClientPlayer) target).getLocationSkin();
            mc.getTextureManager().bindTexture(skin);
            RenderUtil.textureRegion(left, top, headSize, headSize, 8f / 64f, 8f / 64f, 16f / 64f, 16f / 64f, 0xFFFFFFFF);
            RenderUtil.textureRegion(left, top, headSize, headSize, 40f / 64f, 8f / 64f, 48f / 64f, 16f / 64f, 0xFFFFFFFF);
        }
        float textX = player ? left + headSize + 6f * scale : left;
        float right = x + w - PAD * scale;

        drawText(name, textX, top + 6f * scale, textColor.get(), 8.5f, scale, true, Align.LEFT);
        String hp = String.format(Locale.ROOT, "%.1f", health) + (absorption > 0f ? " +" + Math.round(absorption) : "") + " HP";
        drawText(hp, right, top + 6f * scale, RenderUtil.withAlpha(textColor.get(), 0.75f), 6.5f, scale, false, Align.RIGHT);

        float barY = top + 15f * scale;
        float barW = right - textX;
        float barH = 4f * scale;
        RenderUtil.roundedRect(textX, barY, barW, barH, barH / 2f, 0x33FFFFFF);
        float fraction = Math.max(0f, Math.min(1f, shownHealth / maxHealth));
        int fill = barColor.is("Accent") ? accentColor.get()
                : RenderUtil.lerpColor(Theme.BAD, fraction > 0.5f ? Theme.GOOD : Theme.WARN, fraction > 0.5f ? (fraction - 0.5f) * 2f : fraction * 2f);
        if (fraction > 0f) {
            RenderUtil.roundedRect(textX, barY, Math.max(barH, barW * fraction), barH, barH / 2f, fill);
        }
        if (absorption > 0f) {
            float extra = Math.min(1f, absorption / maxHealth);
            RenderUtil.roundedRect(textX, barY + barH + 1f * scale, barW * extra, 1.5f * scale, 0.75f * scale, Theme.WARN);
        }

        if (showDistance.get()) {
            double distance = preview ? 3.4 : mc.thePlayer.getDistanceToEntity(target);
            drawText(String.format(Locale.ROOT, "%.1f m away", distance), textX, top + 24f * scale,
                    RenderUtil.withAlpha(textColor.get(), 0.6f), 6f, scale, false, Align.LEFT);
        }
        if (showArmor.get()) {
            float itemY = top + headSize + 2f * scale;
            float itemSize = ARMOR_ROW / 16f;
            for (int slot = 3; slot >= 0; slot--) {
                ItemStack stack = preview ? sampleArmor(slot) : target.getEquipmentInSlot(slot + 1);
                if (stack != null) {
                    drawItem(stack, left + (3 - slot) * (ARMOR_ROW + 2f) * scale, itemY, scale * itemSize);
                }
            }
            ItemStack held = preview ? new ItemStack(Items.diamond_sword) : target.getHeldItem();
            if (held != null) {
                drawItem(held, left + 4f * (ARMOR_ROW + 2f) * scale + 4f * scale, itemY, scale * itemSize);
            }
        }
    }

    private static ItemStack sampleArmor(int slot) {
        switch (slot) {
        case 3:
            return new ItemStack(Items.diamond_helmet);
        case 2:
            return new ItemStack(Items.iron_chestplate);
        case 1:
            return new ItemStack(Items.diamond_leggings);
        default:
            return new ItemStack(Items.iron_boots);
        }
    }
}
