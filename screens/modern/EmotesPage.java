package avira.screens.modern;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.input.Keyboard;

import avira.emotes.Emote;
import avira.emotes.EmoteManager;
import avira.emotes.Emotes;
import avira.ui.Theme;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icons;
import avira.ui.render.ImageTexture;
import avira.ui.render.PlayerPreview;
import avira.ui.render.RenderUtil;

final class EmotesPage extends MenuPage {

    private static final String[] RAIL = { "All", "Wheel", "Loops" };
    private static final float GRID_X = CosmeticsPage.GRID_X, GRID_W = CosmeticsPage.GRID_W;
    private static final float CARD_W = CosmeticsPage.CARD_W, CARD_H = 92f, CARD_GAP = CosmeticsPage.CARD_GAP;
    private static final float PREVIEW_X = CosmeticsPage.PREVIEW_X, PREVIEW_W = CosmeticsPage.PREVIEW_W;

    private final ModernMenu.Scroll scroll = new ModernMenu.Scroll();
    private ImageTexture[] railIcons;
    private int rail;
    private float yaw = 20f;
    private boolean rotating;
    private int lastDragX;

    EmotesPage(ModernMenu m) {
        super(m);
    }

    @Override
    void open() {
        railIcons = new ImageTexture[] { Icons.EMOTES, Icons.named("radio_button_unchecked"), Icons.named("autorenew") };
        shown();
    }

    private List<Emote> list() {
        List<Emote> out = new ArrayList<Emote>();
        for (Emote emote : Emotes.all()) {
            if (rail == 1 && !EmoteManager.onWheel(emote) || rail == 2 && !emote.holds()) {
                continue;
            }
            out.add(emote);
        }
        return out;
    }

    private static Emote shown() {
        Emote emote = EmoteManager.getPreview();
        if (emote == null) {
            List<Emote> wheel = EmoteManager.getWheel();
            emote = wheel.isEmpty() ? Emotes.all().get(0) : wheel.get(0);
            EmoteManager.preview(emote);
        }
        return emote;
    }

    private float cardY(int index) {
        return ModernMenu.BODY_TOP + (index / 4) * (CARD_H + CARD_GAP) - scroll.value;
    }

    @Override
    void draw(int mouseX, int mouseY) {
        m.drawRail("emotes", RAIL, railIcons, rail, mouseX, mouseY);
        List<Emote> emotes = list();
        float top = ModernMenu.BODY_TOP, bottom = ModernMenu.BODY_BOTTOM;
        int rows = (emotes.size() + 3) / 4;
        float max = scroll.update(rows * (CARD_H + CARD_GAP) - CARD_GAP, bottom - top, m.delta);
        boolean inGrid = m.over(mouseX, mouseY, GRID_X, top, GRID_W, bottom - top);
        Emote shown = shown();
        m.clip(GRID_X - 4f, top - 2f, GRID_W + 8f, bottom - top + 2f);
        for (int i = 0; i < emotes.size(); i++) {
            float x = CosmeticsPage.cardX(i), y = cardY(i);
            if (y + CARD_H < top || y > bottom) {
                continue;
            }
            drawCard(emotes.get(i), emotes.get(i) == shown, x, y, inGrid, mouseX, mouseY);
        }
        m.unclip();
        if (emotes.isEmpty()) {
            m.f(Face.REGULAR, 8f).draw(rail == 1 ? "Your wheel is empty. Pick an emote and add it." : "Nothing here yet.",
                    m.X(GRID_X + GRID_W / 2f), m.Y(top + 40f), ModernMenu.TEXT3, 0f, Align.CENTER);
        }
        m.scrollbar(GRID_X + GRID_W + 3f, top, bottom, scroll.value, max);
        drawPreview(shown, mouseX, mouseY);
    }

    private void drawCard(Emote emote, boolean selected, float x, float y, boolean inGrid, int mouseX, int mouseY) {
        float hover = m.anim("emote.h." + emote.getId(), inGrid && m.over(mouseX, mouseY, x, y, CARD_W, CARD_H));
        float on = m.anim("emote.on." + emote.getId(), selected);
        RenderUtil.roundedRect(m.X(x), m.Y(y), CARD_W * m.u(), CARD_H * m.u(), 14f * m.u(), RenderUtil.lerpColor(ModernMenu.SURFACE, ModernMenu.SURFACE_HOVER, hover));
        RenderUtil.roundedOutline(m.X(x), m.Y(y), CARD_W * m.u(), CARD_H * m.u(), 14f * m.u(), RenderUtil.snap((0.6f + 0.8f * on) * m.u()),
                RenderUtil.lerpColor(RenderUtil.lerpColor(ModernMenu.LINE, ModernMenu.LINE2, hover), Theme.ACCENT, on));
        RenderUtil.circle(m.X(x + CARD_W / 2f), m.Y(y + 36f), 20f * m.u(), RenderUtil.lerpColor(0xFF1F2026, Theme.accent(0x33), Math.max(on, hover * 0.6f)));
        Icons.draw(Icons.named(emote.getIcon()), m.X(x + CARD_W / 2f), m.Y(y + 36f), 22f * m.u() * (1f + 0.08f * hover),
                RenderUtil.lerpColor(ModernMenu.TEXT2, Theme.ACCENT_SOFT, Math.max(on, hover)));
        m.f(Face.SEMIBOLD, 7.8f).draw(emote.getName(), m.X(x + CARD_W / 2f), m.Y(y + 70f), ModernMenu.TEXT, 0f, Align.CENTER);
        String tag = EmoteManager.onWheel(emote) ? "ON WHEEL" : emote.holds() ? "LOOPS" : null;
        if (tag != null) {
            m.f(Face.SEMIBOLD, 5.4f).draw(tag, m.X(x + CARD_W / 2f), m.Y(y + 82f), EmoteManager.onWheel(emote) ? Theme.ACCENT_SOFT : Theme.GOOD, 0.14f, Align.CENTER);
        }
    }

    private void drawPreview(Emote shown, int mouseX, int mouseY) {
        float top = ModernMenu.BODY_TOP, bottom = ModernMenu.BODY_BOTTOM;
        m.card(PREVIEW_X, top, PREVIEW_W, bottom - top, 18f, ModernMenu.CARD);
        m.caps("PREVIEW", PREVIEW_X + 18f, top + 18f, ModernMenu.TEXT3);
        float cx = PREVIEW_X + PREVIEW_W / 2f;
        if (!rotating) {
            yaw += m.delta * 12f;
        }
        RenderUtil.glow(m.X(cx), m.Y(top + 170f), 92f * m.u(), Theme.accent(0x26));
        if (m.mc.thePlayer != null) {
            EmoteManager.setPreviewing(true);
            PlayerPreview.draw(m.X(cx), m.Y(top + 262f), 66f * m.u(), yaw, m.mc.thePlayer);
            EmoteManager.setPreviewing(false);
            m.f(Face.REGULAR, 6.4f).draw("Drag to turn", m.X(cx), m.Y(top + 278f), ModernMenu.TEXT3, 0.04f, Align.CENTER);
        } else {
            Icons.draw(Icons.named(shown.getIcon()), m.X(cx), m.Y(top + 150f), 54f * m.u(), Theme.ACCENT_SOFT);
            m.f(Face.REGULAR, 7.6f).draw("Join a world to see it on you", m.X(cx), m.Y(top + 200f), ModernMenu.TEXT3, 0f, Align.CENTER);
        }
        m.f(Face.SEMIBOLD, 11f).draw(shown.getName(), m.X(cx), m.Y(top + 304f), ModernMenu.TEXT, 0f, Align.CENTER);
        m.f(Face.SEMIBOLD, 6f).draw(shown.holds() ? "LOOPS UNTIL YOU MOVE" : "PLAYS ONCE", m.X(cx), m.Y(top + 318f), ModernMenu.TEXT3, 0.16f, Align.CENTER);
        boolean onWheel = EmoteManager.onWheel(shown);
        boolean full = !onWheel && EmoteManager.getWheel().size() >= EmoteManager.WHEEL_SLOTS;
        m.button("emote.wheel", PREVIEW_X + 18f, top + 332f, PREVIEW_W - 36f - 74f, 26f, full ? "Wheel is full" : onWheel ? "Remove from wheel" : "Add to wheel", !onWheel, !full, mouseX, mouseY);
        m.button("emote.play", PREVIEW_X + PREVIEW_W - 18f - 66f, top + 332f, 66f, 26f, "Play", false, m.mc.thePlayer != null, mouseX, mouseY);
        String key = Keyboard.getKeyName(Math.max(0, m.mc.gameSettings.keyBindEmotes.getKeyCode()));
        m.f(Face.REGULAR, 6.8f).draw("Wheel " + EmoteManager.getWheel().size() + "/" + EmoteManager.WHEEL_SLOTS + "  -  hold " + key + " in game",
                m.X(cx), m.Y(bottom - 22f), ModernMenu.TEXT3, 0.02f, Align.CENTER);
    }

    @Override
    void click(int mouseX, int mouseY) {
        int railIndex = m.railAt(RAIL.length, mouseX, mouseY);
        if (railIndex >= 0) {
            if (railIndex != rail) {
                m.click();
                rail = railIndex;
                scroll.reset();
            }
            return;
        }
        float top = ModernMenu.BODY_TOP, bottom = ModernMenu.BODY_BOTTOM;
        Emote shown = shown();
        if (m.over(mouseX, mouseY, PREVIEW_X + 18f, top + 332f, PREVIEW_W - 36f - 74f, 26f)) {
            boolean full = !EmoteManager.onWheel(shown) && EmoteManager.getWheel().size() >= EmoteManager.WHEEL_SLOTS;
            if (!full) {
                EmoteManager.toggleWheel(shown);
                m.click();
            }
            return;
        }
        if (m.over(mouseX, mouseY, PREVIEW_X + PREVIEW_W - 18f - 66f, top + 332f, 66f, 26f)) {
            if (m.mc.thePlayer != null) {
                m.click();
                m.mc.displayGuiScreen(null);
                EmoteManager.play(shown);
            }
            return;
        }
        if (m.over(mouseX, mouseY, PREVIEW_X, top + 30f, PREVIEW_W, 260f)) {
            rotating = true;
            lastDragX = mouseX;
            return;
        }
        if (!m.over(mouseX, mouseY, GRID_X, top, GRID_W, bottom - top)) {
            return;
        }
        List<Emote> emotes = list();
        for (int i = 0; i < emotes.size(); i++) {
            if (m.over(mouseX, mouseY, CosmeticsPage.cardX(i), cardY(i), CARD_W, CARD_H)) {
                EmoteManager.preview(emotes.get(i));
                m.click();
                return;
            }
        }
    }

    @Override
    void drag(int mouseX, int mouseY) {
        if (rotating) {
            yaw += (mouseX - lastDragX) * 2.5f;
            lastDragX = mouseX;
        }
    }

    @Override
    void release() {
        rotating = false;
    }

    @Override
    void wheel(int mouseX, int mouseY, int direction) {
        if (m.over(mouseX, mouseY, GRID_X, ModernMenu.BODY_TOP, GRID_W, ModernMenu.BODY_BOTTOM - ModernMenu.BODY_TOP)) {
            scroll.by(direction * 60f);
        }
    }
}
