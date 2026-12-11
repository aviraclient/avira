package avira.modules.impl;

import org.lwjgl.input.Keyboard;

import avira.modules.Cps;
import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.Setting;
import avira.ui.font.AviraFont.Align;
import avira.ui.render.RenderUtil;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;

public class KeystrokesModule extends HudModule {

    private static final float KEY = 22f;
    private static final float GAP = 2f;
    private static final float SPACE = 12f;
    private static final float WIDTH = KEY * 3f + GAP * 2f;

    private final ColorSetting pressedColor = color("Pressed key color", 0xFFF25BCF);
    private final BooleanSetting showMouse = bool("Show mouse buttons", true);
    private final BooleanSetting showCps = bool("Show CPS", true).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return showMouse.get();
        }
    });
    private final BooleanSetting showSpace = bool("Show space bar", false);

    public KeystrokesModule() {
        super("Keystrokes", "Displays your movement and click keys on screen.", true, 0.01f, 0.225f);
    }

    @Override
    protected float elementWidth(boolean preview) {
        return WIDTH;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return KEY * 2f + GAP + (showMouse.get() ? GAP + KEY : 0f) + (showSpace.get() ? GAP + SPACE : 0f);
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        GameSettings keys = mc.gameSettings;
        float key = KEY * scale;
        float gap = GAP * scale;

        key(x + key + gap, y, key, key, scale, label(keys.keyBindForward), preview || keys.keyBindForward.isKeyDown());
        float row = y + key + gap;
        key(x, row, key, key, scale, label(keys.keyBindLeft), !preview && keys.keyBindLeft.isKeyDown());
        key(x + key + gap, row, key, key, scale, label(keys.keyBindBack), !preview && keys.keyBindBack.isKeyDown());
        key(x + (key + gap) * 2f, row, key, key, scale, label(keys.keyBindRight), !preview && keys.keyBindRight.isKeyDown());
        row += key + gap;

        if (showMouse.get()) {
            float half = (WIDTH * scale - gap) / 2f;
            mouse(x, row, half, key, scale, "LMB", preview ? 12 : Cps.left(), !preview && keys.keyBindAttack.isKeyDown());
            mouse(x + half + gap, row, half, key, scale, "RMB", preview ? 8 : Cps.right(), !preview && keys.keyBindUseItem.isKeyDown());
            row += key + gap;
        }
        if (showSpace.get()) {
            float h = SPACE * scale;
            boolean down = !preview && keys.keyBindJump.isKeyDown();
            box(x, row, WIDTH * scale, h, scale, down);
            int color = down ? pressedText() : textColor.get();
            RenderUtil.rect(x + WIDTH * scale * 0.3f, row + h / 2f - 0.5f * scale, x + WIDTH * scale * 0.7f, row + h / 2f + 0.5f * scale, color);
        }
    }

    private void key(float x, float y, float w, float h, float scale, String label, boolean down) {
        box(x, y, w, h, scale, down);
        drawText(label, x + w / 2f, y + h / 2f, down ? pressedText() : textColor.get(), 8f, scale, true, Align.CENTER);
    }

    private void mouse(float x, float y, float w, float h, float scale, String label, int cps, boolean down) {
        box(x, y, w, h, scale, down);
        int color = down ? pressedText() : textColor.get();
        if (showCps.get()) {
            drawText(label, x + w / 2f, y + h * 0.36f, color, 7.5f, scale, true, Align.CENTER);
            drawText(cps + " CPS", x + w / 2f, y + h * 0.72f, RenderUtil.withAlpha(color, 0.75f), 5f, scale, false, Align.CENTER);
        } else {
            drawText(label, x + w / 2f, y + h / 2f, color, 7.5f, scale, true, Align.CENTER);
        }
    }

    private void box(float x, float y, float w, float h, float scale, boolean down) {
        if (!down) {
            background(x, y, w, h, scale);
            return;
        }
        int fill = RenderUtil.withAlpha(pressedColor.get(), 0.85f);
        if (vanilla()) {
            RenderUtil.rect(x, y, x + w, y + h, fill);
        } else {
            RenderUtil.roundedRect(x, y, w, h, 3f * scale, fill);
            RenderUtil.roundedOutline(x, y, w, h, 3f * scale, 1f / RenderUtil.scaleFactor(), 0x66FFFFFF);
        }
    }

    private int pressedText() {
        int c = pressedColor.get();
        float luminance = (0.299f * (c >> 16 & 255) + 0.587f * (c >> 8 & 255) + 0.114f * (c & 255)) / 255f;
        return luminance > 0.7f ? 0xFF111111 : 0xFFFFFFFF;
    }

    private static String label(KeyBinding binding) {
        int code = binding.getKeyCode();
        String name = code < 0 ? "M" + (code + 101) : Keyboard.getKeyName(code);
        if (name == null) {
            return "?";
        }
        return name.length() > 3 ? name.substring(0, 3) : name;
    }
}
