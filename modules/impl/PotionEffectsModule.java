package avira.modules.impl;

import java.util.ArrayList;
import java.util.List;

import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.ui.font.AviraFont.Align;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

public class PotionEffectsModule extends HudModule {

    private static final ResourceLocation INVENTORY = new ResourceLocation("textures/gui/container/inventory.png");
    private static final float ROW = 20f;
    private static final float PAD = 4f;
    private static final float ICON = 18f;

    private final BooleanSetting showIcons = bool("Show icons", true);
    private final BooleanSetting showLevel = bool("Show level", true);
    private final BooleanSetting showDuration = bool("Show duration", true);
    private final BooleanSetting blink = bool("Blink when ending", true);

    public PotionEffectsModule() {
        super("Potion Effects", "Shows your active potion effects and timers.", true, 0.01f, 0.6f);
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && !mc.thePlayer.getActivePotionEffects().isEmpty();
    }

    @Override
    protected float elementWidth(boolean preview) {
        float widest = 0f;
        for (PotionEffect effect : effects(preview)) {
            widest = Math.max(widest, rowWidth(effect, 1f));
        }
        return PAD * 2f + textX(1f) + widest + 2f;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return Math.max(1, effects(preview).size()) * ROW + PAD * 2f - 2f;
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        List<PotionEffect> effects = effects(preview);
        background(x, y, elementWidth(preview) * scale, elementHeight(preview) * scale, scale);
        float rowY = y + PAD * scale;
        for (PotionEffect effect : effects) {
            Potion potion = Potion.potionTypes[effect.getPotionID()];
            float middle = rowY + ICON * scale / 2f;
            float previousOpacity = RenderUtil.getOpacity();
            if (blink.get() && effect.getDuration() < 200 && Minecraft.getSystemTime() / 400L % 2L == 0L) {
                RenderUtil.setOpacity(previousOpacity * 0.35f);
            }
            if (showIcons.get() && potion.hasStatusIcon()) {
                int index = potion.getStatusIconIndex();
                float u = index % 8 * 18f / 256f;
                float v = (198f + index / 8 * 18f) / 256f;
                mc.getTextureManager().bindTexture(INVENTORY);
                RenderUtil.textureRegion(x + PAD * scale, rowY, ICON * scale, ICON * scale, u, v, u + 18f / 256f, v + 18f / 256f, 0xFFFFFFFF);
            }
            String name = name(effect);
            float nameX = x + PAD * scale + textX(scale);
            float end = drawText(name, nameX, middle, textColor.get(), 7.5f, scale, true, Align.LEFT);
            if (showDuration.get()) {
                int timeColor = vanilla() ? RenderUtil.withAlpha(textColor.get(), 0.7f) : accentColor.get();
                drawText(Potion.getDurationString(effect), end + 6f * scale, middle, timeColor, 7f, scale, false, Align.LEFT);
            }
            RenderUtil.setOpacity(previousOpacity);
            rowY += ROW * scale;
        }
    }

    private float textX(float scale) {
        return showIcons.get() ? (ICON + 4f) * scale : 2f * scale;
    }

    private float rowWidth(PotionEffect effect, float scale) {
        float width = textWidth(name(effect), 7.5f, scale, true);
        if (showDuration.get()) {
            width += 6f * scale + textWidth(Potion.getDurationString(effect), 7f, scale, false);
        }
        return width;
    }

    private List<PotionEffect> effects(boolean preview) {
        List<PotionEffect> effects = new ArrayList<PotionEffect>();
        if (preview) {
            effects.add(new PotionEffect(Potion.moveSpeed.id, 37 * 20, 1));
            effects.add(new PotionEffect(Potion.fireResistance.id, 442 * 20, 0));
        } else if (mc.thePlayer != null) {
            effects.addAll(mc.thePlayer.getActivePotionEffects());
        }
        return effects;
    }

    private String name(PotionEffect effect) {
        String name = I18n.format(Potion.potionTypes[effect.getPotionID()].getName());
        if (showLevel.get() && effect.getAmplifier() > 0) {
            name += " " + I18n.format("enchantment.level." + (effect.getAmplifier() + 1));
        }
        return name;
    }
}
