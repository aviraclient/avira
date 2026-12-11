package avira.screens.emotes;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import avira.ClientSettings;
import avira.emotes.Emote;
import avira.emotes.EmoteManager;
import avira.emotes.Emotes;
import avira.ui.AviraScreen;
import avira.ui.Skin;
import avira.ui.Theme;
import avira.ui.Widgets;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;

public class EmoteWheelScreen extends AviraScreen {

    private static final float CENTER_X = 480f, CENTER_Y = 262f;
    private static final float OUTER = 148f, INNER = 54f, GAP = 1.4f;
    private static final int SLOTS = EmoteManager.WHEEL_SLOTS;
    private static final int STEPS = 14;
    private static final long TAP_MS = 220L;
    private static int page;

    private final Map<String, Float> anims = new HashMap<String, Float>();
    private final long openedAt = Minecraft.getSystemTime();
    private float delta;
    private boolean holding = true;
    private int hovered = -1;
    private boolean centerHovered;

    @Override
    public void initGui() {
        super.initGui();
        Icons.load();
    }

    private static int pageCount() {
        return 1 + (Emotes.all().size() + SLOTS - 1) / SLOTS;
    }

    private static List<Emote> pageEmotes() {
        if (page == 0) {
            return EmoteManager.getWheel();
        }
        List<Emote> all = Emotes.all();
        int from = (page - 1) * SLOTS;
        return new ArrayList<Emote>(all.subList(Math.min(from, all.size()), Math.min(from + SLOTS, all.size())));
    }

    private boolean keyHeld() {
        int code = mc.gameSettings.keyBindEmotes.getKeyCode();
        if (code > 0) {
            return Keyboard.isKeyDown(code);
        }
        return code < 0 && Mouse.isButtonDown(code + 100);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        delta = frameDelta();
        List<Emote> emotes = pageEmotes();
        updateHover(mouseX, mouseY, emotes);
        if (holding && !keyHeld()) {
            holding = false;
            if (hovered >= 0) {
                choose(emotes.get(hovered));
                return;
            }
            if (Minecraft.getSystemTime() - openedAt > TAP_MS) {
                mc.displayGuiScreen(null);
                return;
            }
        }

        float in = appear(0f, 180f);
        RenderUtil.setOpacity(in);
        RenderUtil.rect(0, 0, width, height, RenderUtil.withAlpha(Skin.dim(), Math.min(0.5f, ClientSettings.get().backgroundDim.get() / 100f)));
        float scale = 0.86f + 0.14f * in;
        float cx = cx(CENTER_X), cy = cy(CENTER_Y);
        float outer = OUTER * u * scale, inner = INNER * u * scale;
        RenderUtil.glow(cx, cy, outer * 1.35f, 0x8807040C);
        if (Skin.glows()) {
            RenderUtil.glow(cx, cy, outer * 1.1f, Theme.accent(0x26));
        }

        for (int i = 0; i < SLOTS; i++) {
            Emote emote = i < emotes.size() ? emotes.get(i) : null;
            drawSlot(i, emote, cx, cy, inner, outer);
        }
        RenderUtil.ring(cx, cy, outer + px(), 1f, Theme.BORDER);
        RenderUtil.ring(cx, cy, inner - px(), 1f, Theme.BORDER);
        drawCenter(emotes, cx, cy, inner);
        drawPager(cx, cy + outer + 18f * u);
        if (ClientSettings.get().keyHints.get()) {
            String key = Keyboard.getKeyName(Math.max(0, mc.gameSettings.keyBindEmotes.getKeyCode()));
            String hint = page == 0 && emotes.size() < SLOTS ? "Add emotes to your wheel in Cosmetics > Emotes"
                    : "Hold " + key + " and release on an emote, or click. Scroll for more.";
            font(Face.REGULAR, 6.5f).draw(hint, cx, cy + outer + 36f * u, Theme.FAINT, 0.02f, Align.CENTER);
        }
        RenderUtil.setOpacity(1f);
    }

    private void updateHover(int mouseX, int mouseY, List<Emote> emotes) {
        float dx = (mouseX - cx(CENTER_X)) / u, dy = (mouseY - cy(CENTER_Y)) / u;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        centerHovered = dist < INNER * 0.9f;
        hovered = -1;
        if (dist < INNER * 0.9f || dist > OUTER * 1.8f) {
            return;
        }
        double angle = Math.toDegrees(Math.atan2(dy, dx)) + 90.0;
        int slot = (int) Math.floor((angle + 360.0 + 180.0 / SLOTS) / (360.0 / SLOTS)) % SLOTS;
        if (slot < emotes.size()) {
            hovered = slot;
        }
    }

    private void drawSlot(int index, Emote emote, float cx, float cy, float inner, float outer) {
        float hover = anim("slot." + index, index == hovered);
        float playing = anim("play." + index, emote != null && emote == EmoteManager.getActive());
        float span = 360f / SLOTS;
        float start = -90f - span / 2f + index * span + GAP, end = start + span - GAP * 2f;
        float grow = 4f * u * hover;
        int innerColor = emote == null ? Skin.pick(0x99100A16, 0x9912131A) : RenderUtil.lerpColor(Skin.pick(0xD0140C1C, 0xE6141519), Theme.accent(0xCC), hover);
        int outerColor = emote == null ? Skin.pick(0x99150E1D, 0x99181920) : RenderUtil.lerpColor(Skin.pick(0xD8201428, 0xEB1C1D23), Theme.accent(0xF0), hover);
        innerColor = RenderUtil.lerpColor(innerColor, Theme.accent(0x80), playing * (1f - hover));
        sector(cx, cy, inner, outer + grow, start, end, innerColor, outerColor);

        double mid = Math.toRadians(start + (end - start) / 2f);
        float radius = (inner + outer + grow) / 2f;
        float ix = cx + (float) Math.cos(mid) * radius, iy = cy + (float) Math.sin(mid) * radius;
        if (emote == null) {
            font(Face.SEMIBOLD, 11f).draw("+", ix, iy, Theme.FAINT, 0f, Align.CENTER);
            return;
        }
        Icons.draw(Icons.named(emote.getIcon()), ix, iy - 5f * u, 22f * u * (1f + 0.12f * hover),
                RenderUtil.lerpColor(Theme.TEXT, Theme.WHITE, hover));
        font(Face.SEMIBOLD, 6.5f).draw(emote.getName(), ix, iy + 13f * u, RenderUtil.lerpColor(Theme.MUTED, Theme.WHITE, hover), 0.02f, Align.CENTER);
        font(Face.REGULAR, 5.5f).draw(String.valueOf(index + 1), cx + (float) Math.cos(mid) * (outer - 9f * u + grow),
                cy + (float) Math.sin(mid) * (outer - 9f * u + grow), Theme.FAINT, 0f, Align.CENTER);
    }

    private static void sector(float cx, float cy, float inner, float outer, float start, float end, int innerColor, int outerColor) {
        float[] xy = new float[STEPS * 12];
        int[] colors = new int[STEPS * 6];
        int v = 0;
        for (int i = 0; i < STEPS; i++) {
            double a0 = Math.toRadians(start + (end - start) * i / STEPS);
            double a1 = Math.toRadians(start + (end - start) * (i + 1) / STEPS);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float[] points = { cx + c0 * inner, cy + s0 * inner, cx + c0 * outer, cy + s0 * outer, cx + c1 * outer, cy + s1 * outer,
                    cx + c0 * inner, cy + s0 * inner, cx + c1 * outer, cy + s1 * outer, cx + c1 * inner, cy + s1 * inner };
            int[] shades = { innerColor, outerColor, outerColor, innerColor, outerColor, innerColor };
            for (int k = 0; k < 6; k++) {
                xy[v * 2] = points[k * 2];
                xy[v * 2 + 1] = points[k * 2 + 1];
                colors[v] = shades[k];
                v++;
            }
        }
        RenderUtil.triangles(xy, colors, v);
    }

    private void drawCenter(List<Emote> emotes, float cx, float cy, float inner) {
        Emote active = EmoteManager.getActive();
        float stop = anim("stop", centerHovered && active != null);
        RenderUtil.circle(cx, cy, inner - 6f * u, RenderUtil.lerpColor(Skin.pick(0xF00C0814, 0xF5121317), Skin.pick(0xF03A1424, 0xF53A1720), stop));
        if (hovered >= 0) {
            Emote emote = emotes.get(hovered);
            font(Face.SEMIBOLD, 10f).draw(emote.getName(), cx, cy - 4f * u, Theme.WHITE, 0f, Align.CENTER);
            font(Face.REGULAR, 6f).draw(emote.holds() ? "Plays until you move" : "Release to play", cx, cy + 9f * u, Theme.ACCENT_SOFT, 0.02f, Align.CENTER);
        } else if (active != null) {
            Icons.draw(Icons.CLOSE, cx, cy - 6f * u, 14f * u, RenderUtil.lerpColor(Theme.MUTED, 0xFFFF7A93, stop));
            font(Face.SEMIBOLD, 7f).draw("Stop " + active.getName(), cx, cy + 10f * u, RenderUtil.lerpColor(Theme.TEXT, Theme.WHITE, stop), 0.02f, Align.CENTER);
        } else {
            Icons.draw(Icons.EMOTES, cx, cy - 7f * u, 18f * u, Theme.ACCENT);
            font(Face.SEMIBOLD, 8f).draw("Emotes", cx, cy + 10f * u, Theme.WHITE, 0.02f, Align.CENTER);
        }
    }

    private void drawPager(float cx, float y) {
        int count = pageCount();
        String label = page == 0 ? "Your wheel" : "All emotes " + page + "/" + (count - 1);
        font(Face.SEMIBOLD, 7.5f).draw(label, cx, cy(CENTER_Y) - (OUTER + 20f) * u, Theme.WHITE, 0.04f, Align.CENTER);
        float spacing = 9f * u, left = cx - (count - 1) * spacing / 2f;
        for (int i = 0; i < count; i++) {
            float on = anim("page." + i, i == page);
            RenderUtil.roundedRect(left + i * spacing - (2f + 3f * on) * u, y - 2f * u, (4f + 6f * on) * u, 4f * u, 2f * u,
                    RenderUtil.lerpColor(0x40FFFFFF, Theme.ACCENT, on));
        }
    }

    private void choose(Emote emote) {
        mc.displayGuiScreen(null);
        EmoteManager.play(emote);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton != 0) {
            return;
        }
        List<Emote> emotes = pageEmotes();
        updateHover(mouseX, mouseY, emotes);
        if (hovered >= 0) {
            choose(emotes.get(hovered));
        } else if (centerHovered && EmoteManager.getActive() != null) {
            EmoteManager.stop();
            mc.displayGuiScreen(null);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            int count = pageCount();
            page = (page + (wheel > 0 ? count - 1 : 1)) % count;
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE || !holding && keyCode == mc.gameSettings.keyBindEmotes.getKeyCode()) {
            mc.displayGuiScreen(null);
            return;
        }
        if (keyCode >= Keyboard.KEY_1 && keyCode <= Keyboard.KEY_8) {
            List<Emote> emotes = pageEmotes();
            int slot = keyCode - Keyboard.KEY_1;
            if (slot < emotes.size()) {
                choose(emotes.get(slot));
            }
        } else if (keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_RIGHT) {
            int count = pageCount();
            page = (page + (keyCode == Keyboard.KEY_LEFT ? count - 1 : 1)) % count;
        }
    }

    private float anim(String key, boolean target) {
        Float value = anims.get(key);
        float goal = target ? 1f : 0f;
        float next = Widgets.approach(value == null ? goal : value, goal, delta, 16f);
        anims.put(key, next);
        return next;
    }
}
