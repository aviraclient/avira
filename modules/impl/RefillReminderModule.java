package avira.modules.impl;

import java.util.List;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.Sounds;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Items;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

public class RefillReminderModule extends Module {

    private static final int COLOR = Theme.BAD;

    private final NumberSetting remindAt = number("Remind when hotbar has", 0f, 3f, 1f, 0f, " pots");
    private final BooleanSetting soups = bool("Count soups too", true);
    private final BooleanSetting sound = bool("Play a sound", true);

    private int hotbar;
    private int inventory;
    private boolean reminding;

    public RefillReminderModule() {
        super("Refill Reminder", "Tells you to refill your hotbar with pots or soups.", false);
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null) {
            reminding = false;
            return;
        }
        ItemStack[] slots = mc.thePlayer.inventory.mainInventory;
        hotbar = 0;
        inventory = 0;
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] != null && heals(slots[i])) {
                if (i < 9) {
                    hotbar += slots[i].stackSize;
                } else {
                    inventory += slots[i].stackSize;
                }
            }
        }
        boolean remind = hotbar <= remindAt.get() && inventory > 0;
        if (remind && !reminding && sound.get()) {
            Sounds.play("Bass", 0.7f, 1.4f);
        }
        reminding = remind;
    }

    private boolean heals(ItemStack stack) {
        if (soups.get() && stack.getItem() == Items.mushroom_stew) {
            return true;
        }
        if (stack.getItem() != Items.potionitem || !ItemPotion.isSplash(stack.getMetadata())) {
            return false;
        }
        List<PotionEffect> effects = Items.potionitem.getEffects(stack);
        if (effects != null) {
            for (PotionEffect effect : effects) {
                if (effect.getPotionID() == Potion.heal.id) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void onRender2D(int width, int height, float partialTicks) {
        if (!reminding || mc.currentScreen != null) {
            return;
        }
        float beat = 0.6f + 0.4f * (float) Math.abs(Math.sin(Minecraft.getSystemTime() / 220.0));
        Fonts.get(Face.SEMIBOLD, 9f, RenderUtil.scaleFactor()).draw("REFILL", width / 2f, height / 2f + 22f, RenderUtil.withAlpha(COLOR, beat), 0.15f, Align.CENTER);
        Fonts.get(Face.REGULAR, 6.5f, RenderUtil.scaleFactor()).draw(inventory + " left in your inventory", width / 2f, height / 2f + 32f,
                RenderUtil.withAlpha(0xFFFFFF, 0.8f), 0f, Align.CENTER);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.REFILL, centerX, centerY, maxHeight, COLOR);
    }
}
