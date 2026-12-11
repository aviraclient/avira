package avira.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;

public final class KeyActivation {

    private boolean toggled;

    public boolean isActive(KeyBinding key, boolean toggleMode) {
        if (toggleMode) {
            while (key.isPressed()) {
                toggled = !toggled;
            }
            return toggled;
        }
        toggled = false;
        return Minecraft.getMinecraft().currentScreen == null && GameSettings.isKeyDown(key);
    }

    public void reset() {
        toggled = false;
    }
}
