package avira.modules.impl;

import java.util.List;

import avira.modules.ItemCounterModule;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

public class PvpItemsModule extends ItemCounterModule {

    private static final int SPLASH_HEALING = 16421;

    public PvpItemsModule() {
        super("PvP Items", "Counts golden apples, pearls, healing potions, fireballs and TNT.", false, 0.92f, 0.42f);
        count("Golden apples", new ItemStack(Items.golden_apple), is(Items.golden_apple), 6);
        count("Ender pearls", new ItemStack(Items.ender_pearl), is(Items.ender_pearl), 3);
        count("Healing potions", new ItemStack(Items.potionitem, 1, SPLASH_HEALING), new Matcher() {
            @Override
            public boolean matches(ItemStack stack) {
                return stack.getItem() == Items.potionitem && heals(stack);
            }
        }, 8);
        count("Fireballs", new ItemStack(Items.fire_charge), is(Items.fire_charge), 2);
        count("TNT", new ItemStack(Blocks.tnt), is(Item.getItemFromBlock(Blocks.tnt)), 1);
    }

    private static boolean heals(ItemStack stack) {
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

    private static Matcher is(final Item item) {
        return new Matcher() {
            @Override
            public boolean matches(ItemStack stack) {
                return stack.getItem() == item;
            }
        };
    }
}
