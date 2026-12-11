package avira.modules.impl;

import java.util.Collections;
import java.util.List;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.ui.Theme;
import avira.ui.font.AviraFont.Align;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;
import net.minecraft.client.settings.KeyBinding;

public class ToggleSprintModule extends HudModule {

    private static final float PAD = 6f;
    private static final float HEIGHT = 16f;

    private final BooleanSetting showStatus = bool("Show status on HUD", true);
    private final BooleanSetting toggleSneak = bool("Toggle sneak", false);

    private boolean sneakToggled;
    private boolean sneakKeyWasDown;

    public ToggleSprintModule() {
        super("Toggle Sprint", "Keeps you sprinting, and can toggle sneak too.", false, 0.01f, 0.93f);
    }

    @Override
    public void onTick() {
        int sprint = mc.gameSettings.keyBindSprint.getKeyCode();
        if (mc.thePlayer != null && sprint != 0) {
            KeyBinding.setKeyBindState(sprint, mc.gameSettings.keyBindForward.isKeyDown());
        }
        updateSneak();
    }

    private void updateSneak() {
        int sneak = mc.gameSettings.keyBindSneak.getKeyCode();
        if (!toggleSneak.get() || sneak == 0 || mc.thePlayer == null) {
            if (sneakToggled && sneak != 0) {
                KeyBinding.setKeyBindState(sneak, false);
            }
            sneakToggled = false;
            return;
        }
        boolean down = sneak < 0 ? Mouse.isButtonDown(sneak + 100) : Keyboard.isKeyDown(sneak);
        if (down && !sneakKeyWasDown && mc.currentScreen == null) {
            sneakToggled = !sneakToggled;
        }
        sneakKeyWasDown = down;
        if (mc.currentScreen == null) {
            KeyBinding.setKeyBindState(sneak, sneakToggled);
        }
    }

    @Override
    protected void onDisable() {
        int sprint = mc.gameSettings.keyBindSprint.getKeyCode();
        if (sprint != 0) {
            KeyBinding.setKeyBindState(sprint, false);
        }
        int sneak = mc.gameSettings.keyBindSneak.getKeyCode();
        if (sneakToggled && sneak != 0) {
            KeyBinding.setKeyBindState(sneak, false);
        }
        sneakToggled = false;
    }

    @Override
    public boolean hasLiveData() {
        return showStatus.get() && mc.thePlayer != null;
    }

    private String status(boolean preview) {
        if (!preview && sneakToggled) {
            return "Sneaking (Toggled)";
        }
        boolean sprinting = preview || mc.thePlayer.isSprinting();
        return sprinting ? "Sprinting (Toggled)" : "Sprint (Toggled)";
    }

    @Override
    protected List<String> vanillaLines(boolean preview) {
        return Collections.singletonList(bracket(status(preview)));
    }

    @Override
    protected float elementWidth(boolean preview) {
        return PAD * 2f + 8f + textWidth(status(preview), 7.5f, 1f, false);
    }

    @Override
    protected float elementHeight(boolean preview) {
        return HEIGHT;
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        float middle = y + HEIGHT * scale / 2f;
        background(x, y, elementWidth(preview) * scale, HEIGHT * scale, scale);
        RenderUtil.circle(x + (PAD + 2f) * scale, middle, 2f * scale, accentColor.get());
        drawText(status(preview), x + (PAD + 8f) * scale, middle, textColor.get(), 7.5f, scale, false, Align.LEFT);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        float size = Math.min(maxHeight * 0.6f, 26f * maxHeight / 50f);
        Icons.draw(Icons.SPRINT, centerX, centerY - size * 0.15f, size, Theme.WHITE);
        float barWidth = size * 1.4f;
        RenderUtil.roundedRect(centerX - barWidth / 2f, centerY + size * 0.55f, barWidth, size * 0.1f, size * 0.05f, accentColor.get());
    }
}
