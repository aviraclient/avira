package avira.modules.impl;

import java.util.ArrayList;
import java.util.List;

import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.Setting;
import avira.ui.Theme;
import avira.ui.font.AviraFont.Align;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

public class ArmorStatusModule extends HudModule {

    private static final float PAD = 3f;
    private static final float ITEM = 16f;

    private final ModeSetting layout = mode("Layout", "Vertical", "Horizontal");
    private final ModeSetting durability = mode("Durability", "Number", "Percent", "Hidden");
    private final BooleanSetting colorByDurability = bool("Color by durability", true).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return !durability.is("Hidden");
        }
    });
    private final BooleanSetting showHeld = bool("Show held item", false);

    public ArmorStatusModule() {
        super("Armor Status", "Displays your armor durability and status.", false, 0.92f, 0.6f);
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && !stacks(false).isEmpty();
    }

    @Override
    protected float elementWidth(boolean preview) {
        List<ItemStack> stacks = stacks(preview);
        if (horizontal()) {
            return PAD * 2f + Math.max(1, stacks.size()) * cell(stacks, 1f) - 2f;
        }
        float text = durability.is("Hidden") ? 0f : 4f + widestText(stacks, 1f);
        return PAD * 2f + ITEM + text;
    }

    @Override
    protected float elementHeight(boolean preview) {
        List<ItemStack> stacks = stacks(preview);
        if (horizontal()) {
            return PAD * 2f + ITEM + (durability.is("Hidden") ? 0f : 9f);
        }
        return PAD * 2f + Math.max(1, stacks.size()) * (ITEM + 2f) - 2f;
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        List<ItemStack> stacks = stacks(preview);
        background(x, y, elementWidth(preview) * scale, elementHeight(preview) * scale, scale);
        float cell = cell(stacks, scale);
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            float itemX, itemY;
            if (horizontal()) {
                itemX = x + PAD * scale + i * cell + (cell - 2f * scale - ITEM * scale) / 2f;
                itemY = y + PAD * scale;
            } else {
                itemX = x + PAD * scale;
                itemY = y + (PAD + i * (ITEM + 2f)) * scale;
            }
            item(stack, itemX, itemY, scale);
            String text = text(stack);
            if (text == null) {
                continue;
            }
            if (horizontal()) {
                drawText(text, itemX + ITEM * scale / 2f, itemY + (ITEM + 5f) * scale, color(stack), 6.5f, scale, true, Align.CENTER);
            } else {
                drawText(text, itemX + (ITEM + 4f) * scale, itemY + ITEM * scale / 2f, color(stack), 7.5f, scale, true, Align.LEFT);
            }
        }
    }

    private static void item(ItemStack stack, float x, float y, float scale) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0f);
        GlStateManager.scale(scale, scale, 1f);
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    private boolean horizontal() {
        return layout.is("Horizontal");
    }

    private float cell(List<ItemStack> stacks, float scale) {
        float text = durability.is("Hidden") ? 0f : textWidth("000%", 6.5f, scale, true);
        return Math.max(ITEM * scale, text) + 2f * scale;
    }

    private List<ItemStack> stacks(boolean preview) {
        List<ItemStack> stacks = new ArrayList<ItemStack>();
        if (preview) {
            stacks.add(damaged(new ItemStack(Items.diamond_helmet), 0.1f));
            stacks.add(damaged(new ItemStack(Items.diamond_chestplate), 0.35f));
            stacks.add(damaged(new ItemStack(Items.diamond_leggings), 0.2f));
            stacks.add(damaged(new ItemStack(Items.diamond_boots), 0.75f));
            if (showHeld.get()) {
                stacks.add(damaged(new ItemStack(Items.diamond_sword), 0.05f));
            }
            return stacks;
        }
        if (mc.thePlayer == null) {
            return stacks;
        }
        for (int slot = 3; slot >= 0; slot--) {
            ItemStack stack = mc.thePlayer.inventory.armorItemInSlot(slot);
            if (stack != null) {
                stacks.add(stack);
            }
        }
        if (showHeld.get() && mc.thePlayer.getCurrentEquippedItem() != null) {
            stacks.add(mc.thePlayer.getCurrentEquippedItem());
        }
        return stacks;
    }

    private static ItemStack damaged(ItemStack stack, float worn) {
        stack.setItemDamage((int) (stack.getMaxDamage() * worn));
        return stack;
    }

    private float widestText(List<ItemStack> stacks, float scale) {
        float widest = textWidth("000", 7.5f, scale, true);
        for (ItemStack stack : stacks) {
            String text = text(stack);
            if (text != null) {
                widest = Math.max(widest, textWidth(text, 7.5f, scale, true));
            }
        }
        return widest;
    }

    private String text(ItemStack stack) {
        if (durability.is("Hidden")) {
            return null;
        }
        if (stack.isItemStackDamageable()) {
            int left = stack.getMaxDamage() - stack.getItemDamage();
            return durability.is("Percent") ? Math.round(100f * left / stack.getMaxDamage()) + "%" : String.valueOf(left);
        }
        return stack.stackSize > 1 ? String.valueOf(stack.stackSize) : null;
    }

    private int color(ItemStack stack) {
        if (!colorByDurability.get() || !stack.isItemStackDamageable()) {
            return textColor.get();
        }
        float left = 1f - stack.getItemDamage() / (float) stack.getMaxDamage();
        return left > 0.5f ? Theme.GOOD : left > 0.2f ? Theme.WARN : Theme.BAD;
    }
}
