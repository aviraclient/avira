package avira.screens.modern;

import java.awt.Color;
import java.util.List;

import org.lwjgl.input.Keyboard;

import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.KeySetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.modules.settings.TextSetting;
import avira.ui.Theme;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts.Face;
import avira.ui.render.RenderUtil;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ChatAllowedCharacters;

final class SettingsPanel {

    static final class Action {
        final String label;
        final String hint;
        final String button;
        final Runnable run;

        Action(String label, String hint, String button, Runnable run) {
            this.label = label;
            this.hint = hint;
            this.button = button;
            this.run = run;
        }
    }

    private static final float PAD = 14f;
    private static final float SWATCH = 15f, SWATCH_GAP = 5f;

    private final ModernMenu m;
    private final String id;
    private NumberSetting dragNumber;
    private float dragLeft, dragWidth;
    private ColorSetting dragHue;
    private float hueLeft, hueWidth;
    private KeySetting listening;
    private TextSetting editing;
    private boolean changed;

    SettingsPanel(ModernMenu m, String id) {
        this.m = m;
        this.id = id;
    }

    boolean busy() {
        return listening != null || editing != null;
    }

    boolean dragging() {
        return dragNumber != null || dragHue != null;
    }

    boolean takeChanged() {
        boolean was = changed;
        changed = false;
        return was;
    }

    void reset() {
        dragNumber = null;
        dragHue = null;
        listening = null;
        editing = null;
    }

    private boolean modeInline(ModeSetting mode, float w) {
        return labelWidth(mode.getName()) + segmentsWidth(mode) + PAD * 2f + 16f <= w;
    }

    private float labelWidth(String text) {
        return m.f(Face.REGULAR, 8.5f).getWidth(text, 0f) / m.u();
    }

    private float segmentWidth(String text) {
        return Math.max(44f, m.f(Face.SEMIBOLD, 7.4f).getWidth(text, 0.02f) / m.u() + 18f);
    }

    private float segmentsWidth(ModeSetting mode) {
        float total = 4f;
        for (String option : mode.getModes()) {
            total += segmentWidth(option);
        }
        return total;
    }

    private float rowHeight(Setting setting, float w) {
        if (setting instanceof ModeSetting) {
            return modeInline((ModeSetting) setting, w) ? 38f : 62f;
        }
        if (setting instanceof NumberSetting) {
            return 52f;
        }
        if (setting instanceof ColorSetting) {
            return 82f;
        }
        return 38f;
    }

    float height(List<Setting> settings, List<Action> actions, float w) {
        float h = 0f;
        for (Setting setting : settings) {
            if (setting.isVisible()) {
                h += rowHeight(setting, w);
            }
        }
        if (actions != null) {
            for (Action action : actions) {
                h += action.hint == null ? 38f : 46f;
            }
        }
        return h;
    }

    float draw(List<Setting> settings, List<Action> actions, float x, float y, float w, int mouseX, int mouseY) {
        float total = height(settings, actions, w);
        if (total <= 0f) {
            return y;
        }
        m.card(x, y, w, total, 14f, ModernMenu.SURFACE);
        float rowY = y;
        boolean first = true;
        for (Setting setting : settings) {
            if (!setting.isVisible()) {
                continue;
            }
            float h = rowHeight(setting, w);
            if (!first) {
                divider(x, rowY, w);
            }
            first = false;
            drawRow(setting, x, rowY, w, h, mouseX, mouseY);
            rowY += h;
        }
        if (actions != null) {
            for (int i = 0; i < actions.size(); i++) {
                Action action = actions.get(i);
                float h = action.hint == null ? 38f : 46f;
                if (!first) {
                    divider(x, rowY, w);
                }
                first = false;
                label(action.label, action.hint, x, rowY, h);
                float bw = Math.max(64f, m.f(Face.SEMIBOLD, 7.8f).getWidth(action.button, 0.03f) / m.u() + 24f);
                m.button(id + ".action." + i, x + w - PAD - bw, rowY + h / 2f - 12f, bw, 24f, action.button, false, true, mouseX, mouseY);
                rowY += h;
            }
        }
        return rowY;
    }

    private void divider(float x, float y, float w) {
        RenderUtil.rect(m.X(x + PAD), m.Y(y), m.X(x + w - PAD), m.Y(y) + m.hair(), ModernMenu.LINE);
    }

    private void label(String text, String hint, float x, float y, float h) {
        AviraFont font = m.f(Face.REGULAR, 8.5f);
        if (hint == null) {
            font.draw(text, m.X(x + PAD), m.Y(y + h / 2f), ModernMenu.TEXT, 0f, Align.LEFT);
        } else {
            font.draw(text, m.X(x + PAD), m.Y(y + h / 2f - 6f), ModernMenu.TEXT, 0f, Align.LEFT);
            m.f(Face.REGULAR, 6.8f).draw(hint, m.X(x + PAD), m.Y(y + h / 2f + 7f), ModernMenu.TEXT3, 0f, Align.LEFT);
        }
    }

    private void drawRow(Setting setting, float x, float y, float w, float h, int mouseX, int mouseY) {
        String key = id + "." + setting.getName();
        float hover = m.anim("row." + key, m.over(mouseX, mouseY, x, y, w, h));
        if (hover > 0.01f) {
            RenderUtil.rect(m.X(x + 1f), m.Y(y + 1f), m.X(x + w - 1f), m.Y(y + h - 1f), RenderUtil.withAlpha(0xFFFFFF, 0.018f * hover));
        }
        if (setting instanceof BooleanSetting) {
            label(setting.getName(), null, x, y, h);
            m.toggle(x + w - PAD - 30f, y + h / 2f - 8.5f, 30f, 17f, m.anim("switch." + key, ((BooleanSetting) setting).get()));
        } else if (setting instanceof ModeSetting) {
            ModeSetting mode = (ModeSetting) setting;
            boolean inline = modeInline(mode, w);
            if (inline) {
                label(mode.getName(), null, x, y, h);
                segments(mode, x + w - PAD - segmentsWidth(mode), y + h / 2f - 12f, segmentsWidth(mode), key, mouseX, mouseY);
            } else {
                m.f(Face.REGULAR, 8.5f).draw(mode.getName(), m.X(x + PAD), m.Y(y + 17f), ModernMenu.TEXT, 0f, Align.LEFT);
                segments(mode, x + PAD, y + 30f, w - PAD * 2f, key, mouseX, mouseY);
            }
        } else if (setting instanceof NumberSetting) {
            NumberSetting number = (NumberSetting) setting;
            m.f(Face.REGULAR, 8.5f).draw(number.getName(), m.X(x + PAD), m.Y(y + 17f), ModernMenu.TEXT, 0f, Align.LEFT);
            AviraFont value = m.f(Face.SEMIBOLD, 7.6f);
            String text = number.display();
            float vw = value.getWidth(text, 0.02f) / m.u() + 14f;
            RenderUtil.roundedRect(m.X(x + w - PAD - vw), m.Y(y + 10f), vw * m.u(), 14f * m.u(), 7f * m.u(), ModernMenu.WELL);
            value.draw(text, m.X(x + w - PAD - vw / 2f), m.Y(y + 17f), Theme.ACCENT_SOFT, 0.02f, Align.CENTER);
            float trackX = x + PAD + 6f, trackW = w - PAD * 2f - 12f, trackY = y + 37f;
            float progress = m.anim2("slider." + key, number.getProgress());
            RenderUtil.roundedRect(m.X(trackX), m.Y(trackY - 2f), trackW * m.u(), 4f * m.u(), 2f * m.u(), 0xFF2A2B31);
            RenderUtil.roundedRect(m.X(trackX), m.Y(trackY - 2f), trackW * progress * m.u(), 4f * m.u(), 2f * m.u(), Theme.ACCENT);
            float knobX = m.X(trackX + trackW * progress);
            boolean active = dragNumber == number;
            float grow = m.anim("knob." + key, active || m.over(mouseX, mouseY, trackX - 6f, trackY - 8f, trackW + 12f, 16f));
            RenderUtil.circle(knobX, m.Y(trackY) + 0.6f * m.u(), (6.6f + grow) * m.u(), 0x50000000);
            RenderUtil.circle(knobX, m.Y(trackY), (6f + grow) * m.u(), 0xFFFFFFFF);
            RenderUtil.circle(knobX, m.Y(trackY), 2.2f * m.u(), Theme.ACCENT);
        } else if (setting instanceof ColorSetting) {
            drawColor((ColorSetting) setting, x, y, w, key, mouseX, mouseY);
        } else if (setting instanceof KeySetting) {
            KeySetting bind = (KeySetting) setting;
            boolean on = listening == bind;
            String hint = on ? "Press a key or mouse button. Backspace clears." : null;
            label(bind.getName(), hint, x, y, h);
            String text = on ? "Listening..." : bind.isBound() ? bind.display() : "None";
            float bw = Math.max(70f, m.f(Face.SEMIBOLD, 7.6f).getWidth(text, 0.03f) / m.u() + 22f);
            float bx = x + w - PAD - bw;
            float press = m.anim("keybtn." + key, on || m.over(mouseX, mouseY, bx, y + h / 2f - 11f, bw, 22f));
            RenderUtil.roundedRect(m.X(bx), m.Y(y + h / 2f - 11f), bw * m.u(), 22f * m.u(), 7f * m.u(),
                    on ? Theme.accent(0x40) : RenderUtil.lerpColor(ModernMenu.WELL, 0xFF202127, press));
            RenderUtil.roundedOutline(m.X(bx), m.Y(y + h / 2f - 11f), bw * m.u(), 22f * m.u(), 7f * m.u(), m.hair(),
                    on ? Theme.ACCENT : ModernMenu.LINE2);
            m.f(Face.SEMIBOLD, 7.6f).draw(text, m.X(bx + bw / 2f), m.Y(y + h / 2f), bind.isBound() || on ? ModernMenu.TEXT : ModernMenu.TEXT3, 0.03f, Align.CENTER);
        } else if (setting instanceof TextSetting) {
            TextSetting text = (TextSetting) setting;
            boolean on = editing == text;
            label(text.getName(), null, x, y, h);
            float fw = Math.min(190f, w * 0.48f), fx = x + w - PAD - fw;
            RenderUtil.roundedRect(m.X(fx), m.Y(y + h / 2f - 11f), fw * m.u(), 22f * m.u(), 7f * m.u(), ModernMenu.WELL);
            RenderUtil.roundedOutline(m.X(fx), m.Y(y + h / 2f - 11f), fw * m.u(), 22f * m.u(), 7f * m.u(), m.hair(), on ? Theme.ACCENT : ModernMenu.LINE2);
            boolean empty = text.get().isEmpty();
            AviraFont font = m.f(Face.REGULAR, 7.6f);
            String shown = empty && !on ? text.getPlaceholder() : text.get();
            float room = (fw - 16f) * m.u();
            while (!shown.isEmpty() && font.getWidth(shown, 0f) > room) {
                shown = shown.substring(1);
            }
            boolean caret = on && System.currentTimeMillis() / 500L % 2L == 0L;
            font.draw(shown + (caret ? "|" : ""), m.X(fx + 8f), m.Y(y + h / 2f), empty && !on ? ModernMenu.TEXT3 : ModernMenu.TEXT, 0f, Align.LEFT);
        }
    }

    private void segments(ModeSetting mode, float x, float y, float w, String key, int mouseX, int mouseY) {
        RenderUtil.roundedRect(m.X(x), m.Y(y), w * m.u(), 24f * m.u(), 12f * m.u(), ModernMenu.WELL);
        RenderUtil.roundedOutline(m.X(x), m.Y(y), w * m.u(), 24f * m.u(), 12f * m.u(), m.hair(), ModernMenu.LINE);
        List<String> modes = mode.getModes();
        float natural = segmentsWidth(mode);
        float stretch = (w - 4f) / (natural - 4f);
        float[] starts = new float[modes.size()];
        float[] widths = new float[modes.size()];
        float cursor = x + 2f;
        for (int i = 0; i < modes.size(); i++) {
            starts[i] = cursor;
            widths[i] = segmentWidth(modes.get(i)) * stretch;
            cursor += widths[i];
        }
        float index = m.anim2("seg." + key, mode.getIndex());
        int lower = Math.max(0, Math.min(modes.size() - 1, (int) Math.floor(index)));
        int upper = Math.min(modes.size() - 1, lower + 1);
        float t = index - lower;
        float pillX = starts[lower] + (starts[upper] - starts[lower]) * t;
        float pillW = widths[lower] + (widths[upper] - widths[lower]) * t;
        RenderUtil.roundedRect(m.X(pillX), m.Y(y + 2f), pillW * m.u(), 20f * m.u(), 10f * m.u(), Theme.ACCENT);
        AviraFont font = m.f(Face.SEMIBOLD, 7.4f);
        for (int i = 0; i < modes.size(); i++) {
            boolean on = i == mode.getIndex();
            float hover = m.anim("segh." + key + i, !on && m.over(mouseX, mouseY, starts[i], y, widths[i], 24f));
            font.draw(modes.get(i), m.X(starts[i] + widths[i] / 2f), m.Y(y + 12f), on ? 0xFF140A12 : RenderUtil.lerpColor(ModernMenu.TEXT2, ModernMenu.TEXT, hover), 0.02f, Align.CENTER);
        }
    }

    private int segmentAt(ModeSetting mode, float x, float y, float w, int mouseX, int mouseY) {
        List<String> modes = mode.getModes();
        float natural = segmentsWidth(mode);
        float stretch = (w - 4f) / (natural - 4f);
        float cursor = x + 2f;
        for (int i = 0; i < modes.size(); i++) {
            float sw = segmentWidth(modes.get(i)) * stretch;
            if (m.over(mouseX, mouseY, cursor, y, sw, 24f)) {
                return i;
            }
            cursor += sw;
        }
        return -1;
    }

    private void drawColor(ColorSetting color, float x, float y, float w, String key, int mouseX, int mouseY) {
        m.f(Face.REGULAR, 8.5f).draw(color.getName(), m.X(x + PAD), m.Y(y + 17f), ModernMenu.TEXT, 0f, Align.LEFT);
        RenderUtil.circle(m.X(x + w - PAD - 7f), m.Y(y + 17f), 7f * m.u(), color.get());
        RenderUtil.ring(m.X(x + w - PAD - 7f), m.Y(y + 17f), 7f * m.u(), 1f, 0x40FFFFFF);
        float sy = y + 40f;
        for (int i = 0; i < ColorSetting.PALETTE.length; i++) {
            float cx = x + PAD + SWATCH / 2f + i * (SWATCH + SWATCH_GAP);
            boolean picked = !color.isChroma() && !color.isThemed() && color.getBase() == ColorSetting.PALETTE[i];
            float hover = m.anim("sw." + key + i, m.over(mouseX, mouseY, cx - SWATCH / 2f, sy - SWATCH / 2f, SWATCH, SWATCH));
            if (picked) {
                RenderUtil.ring(m.X(cx), m.Y(sy), (SWATCH / 2f + 2.5f) * m.u(), 1.6f, 0xFFFFFFFF);
            }
            RenderUtil.circle(m.X(cx), m.Y(sy), (SWATCH / 2f + hover) * m.u(), ColorSetting.PALETTE[i]);
        }
        float chipsX = x + PAD + ColorSetting.PALETTE.length * (SWATCH + SWATCH_GAP) + 4f;
        colorChip("THEME", chipsX, sy - 9f, 50f, color.isThemed(), Theme.ACCENT, Theme.ACCENT_SOFT, key + ".theme", mouseX, mouseY);
        int a = color.isChroma() ? color.get(0f) : 0xFFFF5C6C;
        int b = color.isChroma() ? color.get(0.5f) : 0xFF6EA8FE;
        colorChip("CHROMA", chipsX + 56f, sy - 9f, 56f, color.isChroma(), a, b, key + ".chroma", mouseX, mouseY);
        float hueX = x + PAD, hueW = w - PAD * 2f, hueY = y + 63f;
        int segments = 24;
        for (int i = 0; i < segments; i++) {
            int left = 0xFF000000 | (Color.HSBtoRGB(i / (float) segments, 0.62f, 1f) & 0xFFFFFF);
            int right = 0xFF000000 | (Color.HSBtoRGB((i + 1) / (float) segments, 0.62f, 1f) & 0xFFFFFF);
            RenderUtil.gradientH(m.X(hueX + hueW * i / segments), m.Y(hueY), m.X(hueX + hueW * (i + 1) / segments), m.Y(hueY + 8f), left, right);
        }
        if (!color.isChroma() && !color.isThemed()) {
            float knob = m.X(hueX) + hueW * m.u() * color.getHue();
            RenderUtil.circle(knob, m.Y(hueY + 4f), 6f * m.u(), 0xFFFFFFFF);
            RenderUtil.circle(knob, m.Y(hueY + 4f), 4f * m.u(), color.get());
        }
    }

    private void colorChip(String text, float x, float y, float w, boolean on, int left, int right, String key, int mouseX, int mouseY) {
        float hover = m.anim("chip." + key, m.over(mouseX, mouseY, x, y, w, 18f));
        RenderUtil.roundedRectGradient(m.X(x), m.Y(y), w * m.u(), 18f * m.u(), 9f * m.u(), left, right, right, left);
        if (on) {
            RenderUtil.roundedOutline(m.X(x - 2f), m.Y(y - 2f), (w + 4f) * m.u(), 22f * m.u(), 11f * m.u(), 1.6f * m.hair(), 0xFFFFFFFF);
        }
        m.f(Face.SEMIBOLD, 6.2f).draw(text, m.X(x + w / 2f), m.Y(y + 9f), RenderUtil.lerpColor(0xFF140A12, 0xFF000000, hover), 0.1f, Align.CENTER);
    }

    boolean click(List<Setting> settings, List<Action> actions, float x, float y, float w, int mouseX, int mouseY) {
        editing = null;
        float rowY = y;
        for (Setting setting : settings) {
            if (!setting.isVisible()) {
                continue;
            }
            float h = rowHeight(setting, w);
            if (m.over(mouseX, mouseY, x, rowY, w, h)) {
                handle(setting, x, rowY, w, h, mouseX, mouseY);
                return true;
            }
            rowY += h;
        }
        if (actions != null) {
            for (Action action : actions) {
                float h = action.hint == null ? 38f : 46f;
                if (m.over(mouseX, mouseY, x, rowY, w, h)) {
                    m.click();
                    action.run.run();
                    return true;
                }
                rowY += h;
            }
        }
        return false;
    }

    private void handle(Setting setting, float x, float y, float w, float h, int mouseX, int mouseY) {
        if (setting instanceof BooleanSetting) {
            ((BooleanSetting) setting).toggle();
            m.click();
            changed = true;
        } else if (setting instanceof ModeSetting) {
            ModeSetting mode = (ModeSetting) setting;
            int index = modeInline(mode, w) ? segmentAt(mode, x + w - PAD - segmentsWidth(mode), y + h / 2f - 12f, segmentsWidth(mode), mouseX, mouseY)
                    : segmentAt(mode, x + PAD, y + 30f, w - PAD * 2f, mouseX, mouseY);
            if (index >= 0 && index != mode.getIndex()) {
                mode.setIndex(index);
                m.click();
                changed = true;
            }
        } else if (setting instanceof NumberSetting) {
            float trackX = x + PAD + 6f, trackW = w - PAD * 2f - 12f;
            if (m.over(mouseX, mouseY, trackX - 8f, y + 24f, trackW + 16f, 26f)) {
                dragNumber = (NumberSetting) setting;
                dragLeft = m.X(trackX);
                dragWidth = trackW * m.u();
                dragNumber.setProgress((mouseX - dragLeft) / dragWidth);
                changed = true;
            }
        } else if (setting instanceof ColorSetting) {
            ColorSetting color = (ColorSetting) setting;
            float sy = y + 40f;
            for (int i = 0; i < ColorSetting.PALETTE.length; i++) {
                float cx = x + PAD + SWATCH / 2f + i * (SWATCH + SWATCH_GAP);
                if (m.over(mouseX, mouseY, cx - SWATCH / 2f - 2f, sy - SWATCH / 2f - 2f, SWATCH + 4f, SWATCH + 4f)) {
                    color.set(ColorSetting.PALETTE[i]);
                    m.click();
                    changed = true;
                    return;
                }
            }
            float chipsX = x + PAD + ColorSetting.PALETTE.length * (SWATCH + SWATCH_GAP) + 4f;
            if (m.over(mouseX, mouseY, chipsX, sy - 9f, 50f, 18f)) {
                color.setThemed(!color.isThemed());
                m.click();
                changed = true;
                return;
            }
            if (m.over(mouseX, mouseY, chipsX + 56f, sy - 9f, 56f, 18f)) {
                color.setChroma(!color.isChroma());
                m.click();
                changed = true;
                return;
            }
            float hueX = x + PAD, hueW = w - PAD * 2f, hueY = y + 63f;
            if (m.over(mouseX, mouseY, hueX - 4f, hueY - 6f, hueW + 8f, 20f)) {
                dragHue = color;
                hueLeft = m.X(hueX);
                hueWidth = hueW * m.u();
                color.setHue(Math.max(0f, Math.min(1f, (mouseX - hueLeft) / hueWidth)));
                changed = true;
            }
        } else if (setting instanceof KeySetting) {
            KeySetting bind = (KeySetting) setting;
            listening = listening == bind ? null : bind;
            m.click();
        } else if (setting instanceof TextSetting) {
            editing = (TextSetting) setting;
            m.click();
        }
    }

    boolean mousePressed(int button) {
        if (listening != null && button >= 2) {
            listening.set(button - 100);
            listening = null;
            changed = true;
            return true;
        }
        if (listening != null && button == 1) {
            listening = null;
            return true;
        }
        return false;
    }

    void drag(int mouseX) {
        if (dragNumber != null) {
            dragNumber.setProgress((mouseX - dragLeft) / dragWidth);
            changed = true;
        }
        if (dragHue != null) {
            dragHue.setHue(Math.max(0f, Math.min(1f, (mouseX - hueLeft) / hueWidth)));
            changed = true;
        }
    }

    void release() {
        dragNumber = null;
        dragHue = null;
    }

    boolean key(char typedChar, int keyCode) {
        if (listening != null) {
            if (keyCode == Keyboard.KEY_BACK || keyCode == Keyboard.KEY_DELETE) {
                listening.set(0);
            } else if (keyCode != Keyboard.KEY_ESCAPE && keyCode != Keyboard.KEY_NONE) {
                listening.set(keyCode);
            }
            listening = null;
            changed = true;
            return true;
        }
        if (editing != null) {
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER || keyCode == Keyboard.KEY_ESCAPE) {
                editing = null;
            } else if (keyCode == Keyboard.KEY_BACK) {
                String value = editing.get();
                editing.set(value.isEmpty() ? value : value.substring(0, value.length() - 1));
            } else if (GuiScreen.isKeyComboCtrlV(keyCode)) {
                editing.set(editing.get() + ChatAllowedCharacters.filterAllowedCharacters(GuiScreen.getClipboardString()));
            } else if (ChatAllowedCharacters.isAllowedCharacter(typedChar)) {
                editing.set(editing.get() + typedChar);
            }
            changed = true;
            return true;
        }
        return false;
    }
}
