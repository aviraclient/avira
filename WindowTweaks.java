package avira;

import org.lwjgl.opengl.Display;

import avira.event.EventTarget;
import avira.event.impl.EventClientTick;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.settings.KeyBinding;

public class WindowTweaks {

    private final Minecraft mc = Minecraft.getMinecraft();
    private boolean wasActive = true;
    private boolean volumeLowered;

    public static int framerateLimit(int limit) {
        int cap = Math.round(ClientSettings.get().tabbedFps.get());
        if (cap <= 0 || Display.isActive()) {
            return limit;
        }
        return Math.min(limit, cap);
    }

    @EventTarget
    public void onTick(EventClientTick event) {
        ClientSettings settings = ClientSettings.get();
        mc.gameSettings.pauseOnLostFocus = settings.pauseOnTabOut.get();
        boolean active = Display.isActive();
        if (!active && wasActive && settings.releaseKeys.get()) {
            KeyBinding.unPressAllKeys();
        }
        float tabbed = settings.tabbedVolume.get() / 100f;
        boolean lower = !active && tabbed < 1f;
        if (lower != volumeLowered) {
            float master = mc.gameSettings.getSoundLevel(SoundCategory.MASTER);
            mc.getSoundHandler().setSoundLevel(SoundCategory.MASTER, lower ? master * tabbed : master);
            volumeLowered = lower;
        }
        wasActive = active;
    }
}
