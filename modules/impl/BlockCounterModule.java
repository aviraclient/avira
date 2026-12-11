package avira.modules.impl;

import avira.ui.Theme;
import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.font.AviraFont.Align;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

public class BlockCounterModule extends HudModule {

    private static final float PAD = 3f;
    private static final float ITEM = 16f;
    private static final ItemStack SAMPLE = new ItemStack(Blocks.wool, 1, 6);

    private final BooleanSetting hotbarOnly = bool("Hotbar only", true);
    private final NumberSetting warnBelow = number("Warn below", 0f, 64f, 4f, 16f, " blocks");
    private final BooleanSetting onlyWhenHolding = bool("Only when holding blocks", false);

    public BlockCounterModule() {
        super("Block Counter", "Shows how many blocks you have left for bridging.", false, 0.47f, 0.62f);
    }

    private static boolean isBlock(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemBlock;
    }

    private int count() {
        int total = 0;
        ItemStack[] inventory = mc.thePlayer.inventory.mainInventory;
        int end = hotbarOnly.get() ? 9 : inventory.length;
        for (int i = 0; i < end; i++) {
            if (isBlock(inventory[i])) {
                total += inventory[i].stackSize;
            }
        }
        return total;
    }

    private ItemStack icon() {
        ItemStack held = mc.thePlayer.getCurrentEquippedItem();
        if (isBlock(held)) {
            return held;
        }
        for (int i = 0; i < 9; i++) {
            if (isBlock(mc.thePlayer.inventory.mainInventory[i])) {
                return mc.thePlayer.inventory.mainInventory[i];
            }
        }
        return null;
    }

    @Override
    public boolean hasLiveData() {
        if (mc.thePlayer == null) {
            return false;
        }
        return !onlyWhenHolding.get() || isBlock(mc.thePlayer.getCurrentEquippedItem());
    }

    @Override
    protected float elementWidth(boolean preview) {
        return PAD * 2f + ITEM + 4f + textWidth("000", 9f, 1f, true) + 2f;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return PAD * 2f + ITEM;
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        background(x, y, elementWidth(preview) * scale, elementHeight(preview) * scale, scale);
        ItemStack icon = preview ? SAMPLE : icon();
        if (icon != null) {
            drawItem(icon, x + PAD * scale, y + PAD * scale, scale);
        }
        int count = preview ? 96 : count();
        int color = count < warnBelow.get() ? Theme.BAD : textColor.get();
        drawText(String.valueOf(count), x + (PAD + ITEM + 4f) * scale, y + (PAD + ITEM / 2f) * scale, color, 9f, scale, true, Align.LEFT);
    }
}
