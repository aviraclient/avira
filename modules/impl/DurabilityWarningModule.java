package avira.modules.impl;

import java.util.HashSet;
import java.util.Set;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.Sounds;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;

public class DurabilityWarningModule extends Module {

    private static final int WARNING = 0xFFFFB347;

    private final NumberSetting threshold = number("Warn below", 5f, 50f, 5f, 15f, "%");
    private final BooleanSetting heldItem = bool("Include held item", true);
    private final BooleanSetting sound = bool("Play a sound", true);
    private final BooleanSetting pulse = bool("Pulse", true);
    private final NumberSetting height = number("Height on screen", 10f, 80f, 5f, 28f, "%");

    private final Set<String> warned = new HashSet<String>();

    public DurabilityWarningModule() {
        super("Durability Warning", "Warns you before your armor or weapon breaks.", false);
    }

    private ItemStack worst(float[] fraction) {
        ItemStack worst = null;
        float lowest = threshold.get() / 100f;
        Set<String> low = new HashSet<String>();
        int slots = heldItem.get() ? 5 : 4;
        for (int i = 0; i < slots; i++) {
            ItemStack stack = i < 4 ? mc.thePlayer.inventory.armorInventory[i] : mc.thePlayer.getHeldItem();
            if (stack == null || !stack.isItemStackDamageable() || stack.getMaxDamage() <= 0) {
                continue;
            }
            float left = 1f - stack.getItemDamage() / (float) stack.getMaxDamage();
            if (left <= threshold.get() / 100f) {
                low.add(i + stack.getUnlocalizedName());
                if (left <= lowest) {
                    lowest = left;
                    worst = stack;
                }
            }
        }
        for (String key : low) {
            if (!warned.contains(key) && sound.get()) {
                Sounds.play("Bass", 0.8f, 0.7f);
            }
        }
        warned.retainAll(low);
        warned.addAll(low);
        fraction[0] = lowest;
        return worst;
    }

    @Override
    public void onRender2D(int width, int height, float partialTicks) {
        if (mc.thePlayer == null || mc.currentScreen != null) {
            return;
        }
        float[] fraction = new float[1];
        ItemStack stack = worst(fraction);
        if (stack == null) {
            return;
        }
        float beat = pulse.get() ? 0.7f + 0.3f * (float) Math.sin(Minecraft.getSystemTime() / 160.0) : 1f;
        String text = stack.getDisplayName() + " is about to break! " + Math.round(fraction[0] * 100f) + "%";
        drawWarning(stack, text, width / 2f, height * this.height.get() / 100f, 1f, beat);
    }

    private void drawWarning(ItemStack stack, String text, float centerX, float centerY, float scale, float beat) {
        AviraFont font = Fonts.get(Face.SEMIBOLD, 8f * scale, RenderUtil.scaleFactor());
        float textWidth = font.getWidth(text, 0f);
        float h = 20f * scale;
        float w = textWidth + (stack == null ? 16f : 30f) * scale;
        float x = centerX - w / 2f;
        float y = centerY - h / 2f;
        RenderUtil.roundedRect(x, y, w, h, h / 2f, RenderUtil.withAlpha(0x1A0D06, 0.75f));
        RenderUtil.roundedOutline(x, y, w, h, h / 2f, 1f / RenderUtil.scaleFactor(), RenderUtil.withAlpha(WARNING, 0.9f * beat));
        float textX = x + 8f * scale;
        if (stack != null) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + 6f * scale, centerY - 6f * scale, 0f);
            GlStateManager.scale(0.75f * scale, 0.75f * scale, 1f);
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(stack, 0, 0);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.popMatrix();
            textX = x + 22f * scale;
        }
        font.draw(text, textX, centerY, RenderUtil.lerpColor(0xFFFFFFFF, WARNING, beat), 0f, Align.LEFT);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.DURABILITY, centerX, centerY, maxHeight, WARNING);
    }
}
