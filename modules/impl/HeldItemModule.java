package avira.modules.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.music.Lyrics;
import avira.ui.Theme;
import avira.ui.font.AviraFont.Align;
import avira.ui.render.RenderUtil;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

public class HeldItemModule extends HudModule {

    private static final float PAD = 5f;
    private static final float ICON = 16f;
    private static final float LINE = 9f;

    private final BooleanSetting showDurability = bool("Show durability", true);
    private final BooleanSetting showEnchants = bool("Show enchantments", true);
    private final BooleanSetting durabilityBar = bool("Durability bar", true);

    public HeldItemModule() {
        super("Held Item", "Name, durability and enchants of what you're holding.", false, 0.38f, 0.82f);
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && mc.thePlayer.getHeldItem() != null;
    }

    private ItemStack stack(boolean preview) {
        return preview ? new ItemStack(Items.diamond_sword) : mc.thePlayer.getHeldItem();
    }

    private List<String> lines(boolean preview) {
        ItemStack stack = stack(preview);
        List<String> lines = new ArrayList<String>();
        lines.add(preview ? "Diamond Sword" : Lyrics.clean(EnumChatFormatting.getTextWithoutFormattingCodes(stack.getDisplayName())));
        if (showDurability.get() && stack.isItemStackDamageable()) {
            int left = preview ? 1388 : stack.getMaxDamage() - stack.getItemDamage();
            lines.add(left + " / " + stack.getMaxDamage());
        }
        if (showEnchants.get()) {
            String enchants = preview ? "Sharpness III, Unbreaking II" : enchantments(stack);
            if (!enchants.isEmpty()) {
                lines.add(enchants);
            }
        }
        return lines;
    }

    private static String enchantments(ItemStack stack) {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<Integer, Integer> entry : EnchantmentHelper.getEnchantments(stack).entrySet()) {
            Enchantment enchantment = Enchantment.getEnchantmentById(entry.getKey());
            if (enchantment == null) {
                continue;
            }
            if (out.length() > 0) {
                out.append(", ");
            }
            out.append(Lyrics.clean(enchantment.getTranslatedName(entry.getValue())));
        }
        return out.toString();
    }

    @Override
    protected float elementWidth(boolean preview) {
        float widest = 0f;
        List<String> lines = lines(preview);
        for (int i = 0; i < lines.size(); i++) {
            widest = Math.max(widest, textWidth(lines.get(i), i == 0 ? 7.5f : 6.5f, 1f, i == 0));
        }
        return PAD * 2f + ICON + 5f + widest;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return PAD * 2f + Math.max(ICON, lines(preview).size() * LINE) + (bar(preview) ? 3f : 0f);
    }

    private boolean bar(boolean preview) {
        return durabilityBar.get() && stack(preview).isItemStackDamageable();
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        float w = elementWidth(preview) * scale;
        float h = elementHeight(preview) * scale;
        background(x, y, w, h, scale);
        ItemStack stack = stack(preview);
        List<String> lines = lines(preview);
        float contentHeight = Math.max(ICON, lines.size() * LINE);
        drawItem(stack, x + PAD * scale, y + (PAD + (contentHeight - ICON) / 2f) * scale, scale);
        float textX = x + (PAD + ICON + 5f) * scale;
        float lineY = y + (PAD + (contentHeight - lines.size() * LINE) / 2f + LINE / 2f) * scale;
        for (int i = 0; i < lines.size(); i++) {
            int color = i == 0 ? textColor.get() : RenderUtil.withAlpha(textColor.get(), 0.65f);
            drawText(lines.get(i), textX, lineY, color, i == 0 ? 7.5f : 6.5f, scale, i == 0, Align.LEFT);
            lineY += LINE * scale;
        }
        if (bar(preview)) {
            float fraction = preview ? 0.89f : 1f - stack.getItemDamage() / (float) stack.getMaxDamage();
            int fill = RenderUtil.lerpColor(Theme.BAD, fraction > 0.5f ? Theme.GOOD : Theme.WARN, fraction > 0.5f ? (fraction - 0.5f) * 2f : fraction * 2f);
            float barY = y + h - (PAD + 1.5f) * scale;
            RenderUtil.roundedRect(x + PAD * scale, barY, w - PAD * 2f * scale, 1.5f * scale, 0.75f * scale, 0x33FFFFFF);
            RenderUtil.roundedRect(x + PAD * scale, barY, Math.max(1.5f * scale, (w - PAD * 2f * scale) * fraction), 1.5f * scale, 0.75f * scale, fill);
        }
    }
}
