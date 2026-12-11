package avira.modules.impl;

import java.util.List;

import avira.modules.ItemCounterModule;
import net.minecraft.init.Items;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

public class PotCounterModule extends ItemCounterModule {

    private static final int SPLASH_HEALING = 16421;
    private static final int SPEED = 8226;

    public PotCounterModule() {
        super("Pot Counter", "Counts health pots and soups for NoDebuff and soup PvP.", false, 0.92f, 0.6f);
        count("Health pots", new ItemStack(Items.potionitem, 1, SPLASH_HEALING), new Matcher() {
            @Override
            public boolean matches(ItemStack stack) {
                return stack.getItem() == Items.potionitem && ItemPotion.isSplash(stack.getMetadata()) && has(stack, Potion.heal);
            }
        }, 28);
        count("Speed pots", new ItemStack(Items.potionitem, 1, SPEED), new Matcher() {
            @Override
            public boolean matches(ItemStack stack) {
                return stack.getItem() == Items.potionitem && has(stack, Potion.moveSpeed);
            }
        }, 2);
        count("Soups", new ItemStack(Items.mushroom_stew), new Matcher() {
            @Override
            public boolean matches(ItemStack stack) {
                return stack.getItem() == Items.mushroom_stew;
            }
        }, 0);
    }

    private static boolean has(ItemStack stack, Potion potion) {
        List<PotionEffect> effects = Items.potionitem.getEffects(stack);
        if (effects != null) {
            for (PotionEffect effect : effects) {
                if (effect.getPotionID() == potion.id) {
                    return true;
                }
            }
        }
        return false;
    }
}
