package avira.modules.impl;

import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.ui.render.RenderUtil;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

public class InventoryHudModule extends HudModule {

    private static final float SLOT = 18f;
    private static final float PAD = 3f;

    private final BooleanSetting showHotbar = bool("Include hotbar", false);
    private final BooleanSetting slotBackgrounds = bool("Slot backgrounds", true);
    private final BooleanSetting hideWhenEmpty = bool("Hide when empty", true);

    public InventoryHudModule() {
        super("Inventory HUD", "Shows your inventory on screen.", false, 0.36f, 0.62f);
    }

    private int rows() {
        return showHotbar.get() ? 4 : 3;
    }

    @Override
    public boolean hasLiveData() {
        if (mc.thePlayer == null) {
            return false;
        }
        if (!hideWhenEmpty.get()) {
            return true;
        }
        for (int i = showHotbar.get() ? 0 : 9; i < 36; i++) {
            if (mc.thePlayer.inventory.mainInventory[i] != null) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected float elementWidth(boolean preview) {
        return PAD * 2f + SLOT * 9f;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return PAD * 2f + SLOT * rows() + (showHotbar.get() ? 2f : 0f);
    }

    private ItemStack slot(int index, boolean preview) {
        if (!preview) {
            return mc.thePlayer.inventory.mainInventory[index];
        }
        switch (index % 7) {
        case 0:
            return new ItemStack(Items.iron_ingot, 24, 0);
        case 2:
            return new ItemStack(Items.golden_apple, 3, 0);
        case 4:
            return new ItemStack(Items.arrow, 32, 0);
        default:
            return null;
        }
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        background(x, y, elementWidth(preview) * scale, elementHeight(preview) * scale, scale);
        int rows = rows();
        for (int row = 0; row < rows; row++) {
            int base = row < 3 ? 9 + row * 9 : 0;
            float rowY = y + (PAD + row * SLOT + (row == 3 ? 2f : 0f)) * scale;
            for (int column = 0; column < 9; column++) {
                float slotX = x + (PAD + column * SLOT) * scale;
                if (slotBackgrounds.get()) {
                    RenderUtil.roundedRect(slotX + 0.5f * scale, rowY + 0.5f * scale, (SLOT - 1f) * scale, (SLOT - 1f) * scale, 2f * scale, 0x22FFFFFF);
                }
                ItemStack stack = slot(base + column, preview);
                if (stack == null) {
                    continue;
                }
                GlStateManager.pushMatrix();
                GlStateManager.translate(slotX + 1f * scale, rowY + 1f * scale, 0f);
                GlStateManager.scale(scale, scale, 1f);
                RenderHelper.enableGUIStandardItemLighting();
                mc.getRenderItem().renderItemAndEffectIntoGUI(stack, 0, 0);
                mc.getRenderItem().renderItemOverlayIntoGUI(mc.fontRendererObj, stack, 0, 0, null);
                RenderHelper.disableStandardItemLighting();
                GlStateManager.popMatrix();
            }
        }
        GlStateManager.color(1f, 1f, 1f, 1f);
    }
}
