package avira.modules.impl;

import java.util.Locale;

import avira.modules.Sounds;
import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

public class PearlCooldownModule extends TextModule {

    private final NumberSetting cooldown = number("Cooldown", 5f, 20f, 1f, 15f, " s");
    private final BooleanSetting hideWhenReady = bool("Hide when ready", true);
    private final BooleanSetting readySound = bool("Sound when ready", true);

    private int pearls = -1;
    private long thrownAt;
    private boolean announced = true;

    public PearlCooldownModule() {
        super("Pearl Cooldown", "Counts down until you can throw your next pearl.", false, 0.47f, 0.6f);
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null) {
            pearls = -1;
            return;
        }
        int count = 0;
        for (ItemStack stack : mc.thePlayer.inventory.mainInventory) {
            if (stack != null && stack.getItem() == Items.ender_pearl) {
                count += stack.stackSize;
            }
        }
        ItemStack held = mc.thePlayer.getHeldItem();
        boolean holdingPearl = held != null && held.getItem() == Items.ender_pearl || count < pearls && held == null;
        if (pearls >= 0 && count == pearls - 1 && holdingPearl && mc.gameSettings.keyBindUseItem.isKeyDown()) {
            thrownAt = Minecraft.getSystemTime();
            announced = false;
        }
        pearls = count;
        if (!announced && remaining() <= 0L) {
            announced = true;
            if (readySound.get()) {
                Sounds.play("Pling", 0.6f, 1.6f);
            }
        }
    }

    private long remaining() {
        return thrownAt == 0L ? 0L : Math.max(0L, thrownAt + (long) (cooldown.get() * 1000f) - Minecraft.getSystemTime());
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && (remaining() > 0L || !hideWhenReady.get());
    }

    @Override
    protected String label() {
        return "Pearl";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        long left = preview ? 9400L : remaining();
        return left <= 0L ? "Ready" : String.format(Locale.ROOT, "%.1fs", left / 1000f);
    }

    @Override
    protected int valueColor(boolean preview) {
        long left = preview ? 9400L : remaining();
        return left <= 0L ? Theme.GOOD : accentColor.get();
    }
}
