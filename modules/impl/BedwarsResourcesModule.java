package avira.modules.impl;

import avira.modules.ItemCounterModule;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public class BedwarsResourcesModule extends ItemCounterModule {

    public BedwarsResourcesModule() {
        super("Bedwars Resources", "Counts the iron, gold, diamonds and emeralds you're carrying.", false, 0.92f, 0.3f);
        count("Iron", new ItemStack(Items.iron_ingot), is(Items.iron_ingot), 48);
        count("Gold", new ItemStack(Items.gold_ingot), is(Items.gold_ingot), 12);
        count("Diamonds", new ItemStack(Items.diamond), is(Items.diamond), 4);
        count("Emeralds", new ItemStack(Items.emerald), is(Items.emerald), 2);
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
