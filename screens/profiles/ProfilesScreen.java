package avira.screens.profiles;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import avira.ClientSettings;
import avira.modules.Toasts;
import avira.profiles.ProfileManager;
import avira.profiles.ProfileManager.Profile;
import avira.ui.AviraScreen;
import avira.ui.Skin;
import avira.ui.Theme;
import avira.ui.Widgets;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts.Face;
import avira.ui.render.RenderUtil;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ChatAllowedCharacters;

public class ProfilesScreen extends AviraScreen {

    private static final float WIN_X = 150f, WIN_Y = 70f, WIN_W = 660f, WIN_H = 400f;
    private static final float LIST_X = 166f, LIST_W = 280f, LIST_TOP = 126f, LIST_BOTTOM = 456f;
    private static final float ROW_H = 44f, ROW_GAP = 6f;
    private static final float SIDE_X = 466f, SIDE_W = 328f;
    private static final int NONE = 0, NAME = 1, KEYWORDS = 2;
    private static final int MAX_KEYWORDS = 120;

    private final GuiScreen parent;
    private final ProfileManager profiles = ProfileManager.get();
    private final Map<String, Float> anims = new HashMap<String, Float>();
    private final List<Object[]> buttons = new ArrayList<Object[]>();
    private String selected;
    private int editing = NONE;
    private String buffer = "";
    private boolean confirmDelete;
    private float scroll, scrollTarget;
    private float delta;

    public ProfilesScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        if (selected == null || profiles.find(selected) == null) {
            selected = profiles.active();
        }
    }

    @Override
    public void onGuiClosed() {
        commit();
        Keyboard.enableRepeatEvents(false);
        profiles.saveActive();
    }

    private float X(float ref) {
        return cx(ref);
    }

    private float Y(float ref) {
        return cy(ref);
    }

    private boolean over(int mouseX, int mouseY, float x, float y, float w, float h) {
        return mouseX >= X(x) && mouseX < X(x + w) && mouseY >= Y(y) && mouseY < Y(y + h);
    }

    private float anim(String key, boolean on) {
        Float value = anims.get(key);
        float current = value == null ? 0f : value;
        current = Widgets.approach(current, on ? 1f : 0f, delta, 14f);
        anims.put(key, current);
        return current;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        delta = frameDelta();
        float in = appear(0f, 250f);
        RenderUtil.setOpacity(in);
        RenderUtil.rect(0, 0, width, height, RenderUtil.withAlpha(Skin.dim(), 0.6f));
        float x = X(WIN_X), y = Y(WIN_Y), w = WIN_W * u, h = WIN_H * u;
        Skin.window(x, y, w, h, u, px());

        font(Face.SEMIBOLD, 13f).draw("Profiles", X(WIN_X + 18f), Y(WIN_Y + 22f), Theme.WHITE, 0f, Align.LEFT);
        font(Face.REGULAR, 7f).draw("Each profile keeps its own modules, settings and HUD layout.", X(WIN_X + 18f), Y(WIN_Y + 36f), Theme.MUTED, 0f, Align.LEFT);

        buttons.clear();
        button(WIN_X + WIN_W - 186f, WIN_Y + 16f, 96f, 22f, "New profile", true, true, 0);
        button(WIN_X + WIN_W - 84f, WIN_Y + 16f, 66f, 22f, "Done", true, false, 1);
        drawList(mouseX, mouseY);
        drawDetails(mouseX, mouseY);
        for (Object[] b : buttons) {
            drawButton(b, mouseX, mouseY);
        }
        RenderUtil.setOpacity(1f);
    }

    private void drawList(int mouseX, int mouseY) {
        List<Profile> list = profiles.list();
        float content = list.size() * (ROW_H + ROW_GAP) - ROW_GAP;
        float maxScroll = Math.max(0f, content - (LIST_BOTTOM - LIST_TOP));
        scrollTarget = Math.max(0f, Math.min(maxScroll, scrollTarget));
        scroll += (scrollTarget - scroll) * Math.min(1f, delta * 14f);
        String active = profiles.active();
        String base = profiles.base();
        RenderUtil.scissor(X(LIST_X - 4f), Y(LIST_TOP - 4f), (LIST_W + 8f) * u, (LIST_BOTTOM - LIST_TOP + 8f) * u);
        for (int i = 0; i < list.size(); i++) {
            Profile profile = list.get(i);
            float rowY = LIST_TOP + i * (ROW_H + ROW_GAP) - scroll;
            if (rowY + ROW_H < LIST_TOP - 4f || rowY > LIST_BOTTOM + 4f) {
                continue;
            }
            boolean isSelected = profile.getName().equals(selected);
            boolean isActive = profile.getName().equals(active);
            float hover = anim("row." + profile.getName(), overList(mouseX, mouseY) && over(mouseX, mouseY, LIST_X, rowY, LIST_W, ROW_H));
            int fill = isSelected ? Theme.deep(0x80) : RenderUtil.lerpColor(0x14FFFFFF, 0x24FFFFFF, hover);
            RenderUtil.roundedRect(X(LIST_X), Y(rowY), LIST_W * u, ROW_H * u, 6f * u, fill);
            RenderUtil.roundedOutline(X(LIST_X), Y(rowY), LIST_W * u, ROW_H * u, 6f * u, px(),
                    isSelected ? Theme.accent(0xB3) : RenderUtil.lerpColor(Theme.BORDER, 0x40FFFFFF, hover));

            float avatarX = X(LIST_X + 22f), avatarY = Y(rowY + ROW_H / 2f);
            RenderUtil.circle(avatarX, avatarY, 12f * u, isActive ? Theme.accent(0xE6) : 0x26FFFFFF);
            String initial = profile.getName().substring(0, 1).toUpperCase(Locale.ROOT);
            font(Face.SEMIBOLD, 9f).draw(initial, avatarX, avatarY, isActive ? 0xFF160910 : Theme.WHITE, 0f, Align.CENTER);

            font(Face.SEMIBOLD, 9f).draw(profile.getName(), X(LIST_X + 42f), Y(rowY + 16f), Theme.WHITE, 0f, Align.LEFT);
            int count = profiles.enabledCount(profile.getName());
            String auto = profile.getMatch().isEmpty() ? "loaded by hand" : "auto: " + profile.getMatch();
            String line = count + (count == 1 ? " module" : " modules") + "  -  " + auto;
            font(Face.REGULAR, 6.8f).draw(trim(line, Face.REGULAR, 6.8f, LIST_W - 104f), X(LIST_X + 42f), Y(rowY + 30f), Theme.MUTED, 0f, Align.LEFT);

            if (isActive) {
                chip("ACTIVE", LIST_X + LIST_W - 10f, rowY + ROW_H / 2f, Theme.accent(0x40), Theme.ACCENT_SOFT);
            } else if (profile.getName().equals(base)) {
                chip("USUAL", LIST_X + LIST_W - 10f, rowY + ROW_H / 2f, 0x1FFFFFFF, Theme.MUTED);
            }
        }
        RenderUtil.endScissor();
    }

    private void chip(String text, float rightRef, float centerRef, int fill, int color) {
        AviraFont chip = font(Face.SEMIBOLD, 5.5f);
        float w = chip.getWidth(text, 0.14f) + 10f * u;
        float x = X(rightRef) - w;
        RenderUtil.roundedRect(x, Y(centerRef) - 6f * u, w, 12f * u, 6f * u, fill);
        chip.draw(text, x + w / 2f, Y(centerRef), color, 0.14f, Align.CENTER);
    }

    private boolean overList(int mouseX, int mouseY) {
        return over(mouseX, mouseY, LIST_X, LIST_TOP, LIST_W, LIST_BOTTOM - LIST_TOP);
    }

    private void drawDetails(int mouseX, int mouseY) {
        Profile profile = profiles.find(selected);
        if (profile == null) {
            return;
        }
        boolean isDefault = ProfileManager.DEFAULT.equals(profile.getName());
        boolean isActive = profile.getName().equals(profiles.active());
        boolean isBase = profile.getName().equals(profiles.base());
        float y = LIST_TOP;

        label("NAME", y);
        field(NAME, profile.getName(), !isDefault, y + 8f, mouseX, mouseY);
        if (isDefault) {
            font(Face.REGULAR, 6.5f).draw("Default can't be renamed or deleted.", X(SIDE_X), Y(y + 39f), Theme.FAINT, 0f, Align.LEFT);
        }

        y += 58f;
        label("AUTO-SWITCH KEYWORDS", y);
        field(KEYWORDS, profile.getMatch(), true, y + 8f, mouseX, mouseY);
        AviraFont small = font(Face.REGULAR, 6.5f);
        List<String> hint = wrap("Separate with commas. When the server address or the game's scoreboard title contains one, this profile loads by itself. Leave it empty to only load it by hand.",
                small, SIDE_W * u);
        for (int i = 0; i < hint.size(); i++) {
            small.draw(hint.get(i), X(SIDE_X), Y(y + 40f + i * 9f), Theme.FAINT, 0f, Align.LEFT);
        }

        y += 52f + hint.size() * 9f + 8f;
        String status = isActive ? "Loaded right now" : isBase ? "Your usual profile" : "Not loaded";
        info("MODULES ON", String.valueOf(profiles.enabledCount(profile.getName())), SIDE_X, y);
        info("STATUS", status, SIDE_X + 110f, y);

        y += 34f;
        String load = isActive && isBase ? "Loaded" : isActive ? "Keep this profile" : "Load profile";
        button(SIDE_X, y, SIDE_W, 24f, load, !(isActive && isBase), true, 2);
        float half = (SIDE_W - 8f) / 2f;
        button(SIDE_X, y + 30f, half, 22f, "Duplicate", true, false, 3);
        button(SIDE_X + half + 8f, y + 30f, half, 22f, confirmDelete ? "Click again to delete" : "Delete", !isDefault, false, 4);

        float autoY = LIST_BOTTOM - 30f;
        RenderUtil.roundedRect(X(SIDE_X), Y(autoY), SIDE_W * u, 30f * u, 6f * u, 0x14FFFFFF);
        font(Face.SEMIBOLD, 7.5f).draw("Switch profiles automatically", X(SIDE_X + 10f), Y(autoY + 11f), Theme.WHITE, 0f, Align.LEFT);
        font(Face.REGULAR, 6.3f).draw("Off: profiles only change when you load one.", X(SIDE_X + 10f), Y(autoY + 21f), Theme.MUTED, 0f, Align.LEFT);
        float on = anim("auto", ClientSettings.get().autoProfiles.get());
        Widgets.toggle(X(SIDE_X + SIDE_W - 34f), Y(autoY + 8.5f), 24f * u, 13f * u, on);
    }

    private void label(String text, float refY) {
        font(Face.SEMIBOLD, 6f).draw(text, X(SIDE_X), Y(refY), Theme.FAINT, 0.14f, Align.LEFT);
    }

    private void info(String label, String value, float refX, float refY) {
        font(Face.SEMIBOLD, 6f).draw(label, X(refX), Y(refY), Theme.FAINT, 0.14f, Align.LEFT);
        font(Face.REGULAR, 8.5f).draw(value, X(refX), Y(refY + 12f), Theme.WHITE, 0f, Align.LEFT);
    }

    private void field(int which, String value, boolean enabled, float refY, int mouseX, int mouseY) {
        boolean focused = editing == which;
        float hover = anim("field." + which, enabled && over(mouseX, mouseY, SIDE_X, refY, SIDE_W, 22f));
        RenderUtil.roundedRect(X(SIDE_X), Y(refY), SIDE_W * u, 22f * u, 5f * u, enabled ? Skin.control() : Skin.pick(0x400A0610, 0x66191A1F));
        RenderUtil.roundedOutline(X(SIDE_X), Y(refY), SIDE_W * u, 22f * u, 5f * u, px(),
                focused ? Theme.ACCENT : RenderUtil.lerpColor(Theme.BORDER, 0x40FFFFFF, hover));
        String shown = focused ? buffer : value;
        AviraFont input = font(Face.REGULAR, 7.5f);
        RenderUtil.scissor(X(SIDE_X + 4f), Y(refY), (SIDE_W - 8f) * u, 22f * u);
        if (shown.isEmpty() && !focused) {
            input.draw(which == KEYWORDS ? "e.g. hypixel, bed wars" : "", X(SIDE_X + 8f), Y(refY + 11f), Theme.FAINT, 0f, Align.LEFT);
        } else {
            float room = (SIDE_W - 20f) * u;
            float shift = Math.max(0f, input.getWidth(shown, 0f) - room);
            float end = input.draw(shown, X(SIDE_X + 8f) - shift, Y(refY + 11f), enabled ? Theme.WHITE : Theme.MUTED, 0f, Align.LEFT);
            if (focused && System.currentTimeMillis() / 500L % 2L == 0L) {
                RenderUtil.rect(end + 1f * u, Y(refY + 6f), end + 1f * u + px(), Y(refY + 16f), Theme.ACCENT_SOFT);
            }
        }
        RenderUtil.endScissor();
    }

    private String trim(String text, Face face, float size, float refWidth) {
        AviraFont f = font(face, size);
        float room = refWidth * u;
        if (f.getWidth(text, 0f) <= room) {
            return text;
        }
        while (text.length() > 1 && f.getWidth(text + "...", 0f) > room) {
            text = text.substring(0, text.length() - 1);
        }
        return text + "...";
    }

    private static List<String> wrap(String text, AviraFont font, float maxWidth) {
        List<String> lines = new ArrayList<String>();
        String line = "";
        for (String word : text.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && font.getWidth(candidate, 0f) > maxWidth) {
                lines.add(line);
                line = word;
            } else {
                line = candidate;
            }
        }
        if (!line.isEmpty()) {
            lines.add(line);
        }
        return lines;
    }

    private void button(float x, float y, float w, float h, String label, boolean enabled, boolean primary, int action) {
        buttons.add(new Object[] { x, y, w, h, label, enabled, primary, action });
    }

    private void drawButton(Object[] b, int mouseX, int mouseY) {
        float x = (Float) b[0], y = (Float) b[1], w = (Float) b[2], h = (Float) b[3];
        String label = (String) b[4];
        boolean enabled = (Boolean) b[5], primary = (Boolean) b[6];
        float hover = anim("btn." + b[7], enabled && over(mouseX, mouseY, x, y, w, h));
        int fill = !enabled ? 0x14FFFFFF : primary ? RenderUtil.lerpColor(Theme.accent(0xCC), Theme.ACCENT_SOFT, hover)
                : label.startsWith("Click again") ? RenderUtil.lerpColor(0x66FF3B4E, 0xAAFF3B4E, hover)
                : RenderUtil.lerpColor(0x1FFFFFFF, Theme.accent(0x66), hover);
        RenderUtil.roundedRect(X(x), Y(y), w * u, h * u, 5f * u, fill);
        int text = !enabled ? Theme.FAINT : primary ? 0xFF160910 : Theme.WHITE;
        font(Face.SEMIBOLD, 7f).draw(label, X(x + w / 2f), Y(y + h / 2f), text, 0.04f, Align.CENTER);
    }

    private float detailFieldY(int which) {
        return which == NAME ? LIST_TOP + 8f : LIST_TOP + 66f;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton != 0) {
            return;
        }
        for (Object[] b : buttons) {
            if ((Boolean) b[5] && over(mouseX, mouseY, (Float) b[0], (Float) b[1], (Float) b[2], (Float) b[3])) {
                int action = (Integer) b[7];
                if (action != 4) {
                    commit();
                }
                run(action);
                return;
            }
        }
        Profile profile = profiles.find(selected);
        if (profile != null) {
            boolean isDefault = ProfileManager.DEFAULT.equals(profile.getName());
            if (!isDefault && over(mouseX, mouseY, SIDE_X, detailFieldY(NAME), SIDE_W, 22f)) {
                startEditing(NAME, profile.getName());
                return;
            }
            if (over(mouseX, mouseY, SIDE_X, detailFieldY(KEYWORDS), SIDE_W, 22f)) {
                startEditing(KEYWORDS, profile.getMatch());
                return;
            }
        }
        commit();
        confirmDelete = false;
        if (over(mouseX, mouseY, SIDE_X, LIST_BOTTOM - 30f, SIDE_W, 30f)) {
            ClientSettings.get().autoProfiles.toggle();
            ClientSettings.get().save();
            return;
        }
        if (overList(mouseX, mouseY)) {
            List<Profile> list = profiles.list();
            for (int i = 0; i < list.size(); i++) {
                float rowY = LIST_TOP + i * (ROW_H + ROW_GAP) - scroll;
                if (over(mouseX, mouseY, LIST_X, rowY, LIST_W, ROW_H)) {
                    selected = list.get(i).getName();
                    return;
                }
            }
        }
    }

    private void startEditing(int which, String value) {
        if (editing == which) {
            return;
        }
        commit();
        editing = which;
        buffer = value;
    }

    private void commit() {
        if (editing == NONE) {
            return;
        }
        int which = editing;
        editing = NONE;
        if (which == NAME) {
            String wanted = buffer.trim();
            if (wanted.equals(selected) || wanted.isEmpty()) {
                return;
            }
            if (profiles.rename(selected, wanted)) {
                selected = wanted;
            } else {
                Toasts.show("COULDN'T RENAME", "Another profile is already called " + wanted + ".", Theme.WARN, 2600L);
            }
        } else {
            profiles.setMatch(selected, buffer);
        }
    }

    private void run(int action) {
        if (action != 4) {
            confirmDelete = false;
        }
        switch (action) {
            case 0:
                selected = profiles.create();
                scrollTarget = Float.MAX_VALUE;
                Toasts.show("PROFILE CREATED", selected + " starts as a copy of your current modules.", Theme.ACCENT, 2200L);
                break;
            case 1:
                mc.displayGuiScreen(parent);
                break;
            case 2:
                profiles.load(selected);
                break;
            case 3:
                String copy = profiles.duplicate(selected);
                if (copy != null) {
                    selected = copy;
                    scrollTarget = Float.MAX_VALUE;
                }
                break;
            case 4:
                if (confirmDelete) {
                    String gone = selected;
                    profiles.delete(gone);
                    selected = profiles.active();
                    confirmDelete = false;
                    Toasts.show("PROFILE DELETED", gone + " is gone.", 0xFF9A9AA5, 2200L);
                } else {
                    confirmDelete = true;
                }
                break;
            default:
                break;
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scrollTarget += wheel > 0 ? -50f : 50f;
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (editing != NONE) {
            int limit = editing == NAME ? ProfileManager.MAX_NAME : MAX_KEYWORDS;
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                commit();
            } else if (keyCode == Keyboard.KEY_ESCAPE) {
                editing = NONE;
            } else if (keyCode == Keyboard.KEY_BACK) {
                buffer = buffer.isEmpty() ? buffer : buffer.substring(0, buffer.length() - 1);
            } else if (GuiScreen.isKeyComboCtrlV(keyCode)) {
                buffer = clip(buffer + ChatAllowedCharacters.filterAllowedCharacters(GuiScreen.getClipboardString()), limit);
            } else if (ChatAllowedCharacters.isAllowedCharacter(typedChar)) {
                buffer = clip(buffer + typedChar, limit);
            }
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        }
    }

    private static String clip(String text, int limit) {
        return text.length() > limit ? text.substring(0, limit) : text;
    }
}
