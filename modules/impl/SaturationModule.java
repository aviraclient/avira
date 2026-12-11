package avira.modules.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import net.minecraft.util.FoodStats;

public class SaturationModule extends TextModule {

    private final BooleanSetting showHunger = bool("Show hunger", true);

    public SaturationModule() {
        super("Saturation", "Shows your hidden saturation and hunger.", false, 0.01f, 0.33f);
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && !mc.thePlayer.capabilities.isCreativeMode;
    }

    @Override
    protected List<String[]> entries(boolean preview) {
        List<String[]> entries = new ArrayList<String[]>();
        FoodStats food = preview ? null : mc.thePlayer.getFoodStats();
        float saturation = preview ? 5.2f : food.getSaturationLevel();
        entries.add(new String[] { "Saturation", String.format(Locale.ROOT, "%.1f", saturation) });
        if (showHunger.get()) {
            entries.add(new String[] { "Hunger", (preview ? 18 : food.getFoodLevel()) + "/20" });
        }
        return entries;
    }
}
