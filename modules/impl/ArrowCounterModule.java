package avira.modules.impl;

import avira.ui.Theme;
import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.ui.font.AviraFont.Align;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

public class ArrowCounterModule extends HudModule {

    private static final float PAD = 3f;
    private static final float ITEM = 16f;
    private static final ItemStack ARROW = new ItemStack(Items.arrow);

    private final BooleanSetting onlyWithBow = bool("Only when holding a bow", false);
    private final BooleanSetting hideWhenEmpty = bool("Hide when you have none", false);

    public ArrowCounterModule() {
        super("Arrow Counter", "Shows how many arrows you have.", false, 0.92f, 0.5f);
    }

    private int count() {
        int total = 0;
        for (ItemStack stack : mc.thePlayer.inventory.mainInventory) {
            if (stack != null && stack.getItem() == Items.arrow) {
                total += stack.stackSize;
            }
        }
        return total;
    }

    @Override
    public boolean hasLiveData() {
        if (mc.thePlayer == null) {
            return false;
        }
        ItemStack held = mc.thePlayer.getCurrentEquippedItem();
        if (onlyWithBow.get() && (held == null || held.getItem() != Items.bow)) {
            return false;
        }
        return !hideWhenEmpty.get() || count() > 0;
    }

    @Override
    protected float elementWidth(boolean preview) {
        return PAD * 2f + ITEM + 4f + textWidth(String.valueOf(preview ? 64 : count()), 9f, 1f, true) + 2f;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return PAD * 2f + ITEM;
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        background(x, y, elementWidth(preview) * scale, elementHeight(preview) * scale, scale);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + PAD * scale, y + PAD * scale, 0f);
        GlStateManager.scale(scale, scale, 1f);
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(ARROW, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        int count = preview ? 64 : count();
        int color = count == 0 ? Theme.BAD : textColor.get();
        drawText(String.valueOf(count), x + (PAD + ITEM + 4f) * scale, y + (PAD + ITEM / 2f) * scale, color, 9f, scale, true, Align.LEFT);
    }
}
