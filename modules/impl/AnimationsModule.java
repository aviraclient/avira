package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;

public class AnimationsModule extends Module {

    private final BooleanSetting blockhit = bool("Blockhit", true);
    private final BooleanSetting eating = bool("Swing while eating", true);
    private final BooleanSetting bow = bool("Swing while drawing a bow", true);
    private final BooleanSetting armorFlash = bool("Red armor when hit", true);

    public AnimationsModule() {
        super("1.7 Animations", "Old block-hitting, swinging and armor animations.", false);
    }

    public boolean swingsWhileUsing(EnumAction action) {
        switch (action) {
        case BLOCK:
            return blockhit.get();
        case EAT:
        case DRINK:
            return eating.get();
        case BOW:
            return bow.get();
        default:
            return false;
        }
    }

    public boolean armorHurtFlash() {
        return armorFlash.get();
    }

    public void usingItemTick() {
        EntityPlayerSP player = mc.thePlayer;
        ItemStack using = player == null ? null : player.getItemInUse();
        if (using == null || !mc.gameSettings.keyBindAttack.isKeyDown() || !swingsWhileUsing(using.getItemUseAction())) {
            return;
        }
        if (!player.isSwingInProgress || player.swingProgressInt >= 3 || player.swingProgressInt < 0) {
            player.swingProgressInt = -1;
            player.isSwingInProgress = true;
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.ANIMATIONS, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
