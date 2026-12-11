package avira.screens.quickplay;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.lwjgl.input.Keyboard;

import avira.ClientSettings;
import avira.screens.quickplay.Quickplay.Game;
import avira.screens.quickplay.Quickplay.Group;
import avira.ui.AviraScreen;
import avira.ui.Skin;
import avira.ui.Theme;
import avira.ui.Widgets;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;

public class QuickplayScreen extends AviraScreen {

    private static final float WIN_X = 220f, WIN_Y = 110f, WIN_W = 520f, WIN_H = 320f;
    private static final float LIST_X = 234f, LIST_W = 140f, ROW_H = 28f, LIST_TOP = 160f;
    private static final float GRID_X = 390f, GRID_TOP = 160f, CELL_W = 110f, CELL_H = 38f, CELL_GAP = 6f;
    private static final int COLUMNS = 3;
    private static int selectedGroup;

    private final Map<String, Float> anims = new HashMap<String, Float>();
    private float delta;

    @Override
    public void initGui() {
        super.initGui();
        Icons.load();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        delta = frameDelta();
        float in = appear(0f, 250f);
        RenderUtil.setOpacity(in);
        RenderUtil.rect(0, 0, width, height, RenderUtil.withAlpha(Skin.dim(), ClientSettings.get().backgroundDim.get() / 100f));
        float x = X(WIN_X), y = Y(WIN_Y) + (1f - in) * 8f * u, w = WIN_W * u, h = WIN_H * u;
        Skin.window(x, y, w, h, u, px());

        Icons.draw(Icons.SINGLEPLAYER, X(WIN_X + 24f), Y(WIN_Y + 26f), 16f * u, Theme.ACCENT);
        font(Face.SEMIBOLD, 13f).draw("Quickplay", X(WIN_X + 40f), Y(WIN_Y + 22f), Theme.WHITE, 0f, Align.LEFT);
        font(Face.REGULAR, 7f).draw("Jump straight into a Hypixel game.", X(WIN_X + 40f), Y(WIN_Y + 35f), Theme.MUTED, 0f, Align.LEFT);
        if (!Quickplay.onHypixel()) {
            chip("NOT ON HYPIXEL", WIN_X + WIN_W - 128f, WIN_Y + 18f, 0xFFFFB347);
        }
        float close = anim("close", over(mouseX, mouseY, WIN_X + WIN_W - 30f, WIN_Y + 14f, 20f, 20f));
        Icons.draw(Icons.CLOSE, X(WIN_X + WIN_W - 20f), Y(WIN_Y + 24f), 12f * u, RenderUtil.lerpColor(Theme.MUTED, 0xFFFF7A93, close));
        RenderUtil.rect(X(WIN_X + 16f), Y(WIN_Y + 46f), X(WIN_X + WIN_W - 16f), Y(WIN_Y + 46f) + px(), 0x1AFFFFFF);

        List<Group> groups = Quickplay.groups();
        for (int i = 0; i < groups.size(); i++) {
            drawGroup(groups.get(i), i, mouseX, mouseY);
        }
        RenderUtil.rect(X(LIST_X + LIST_W + 8f), Y(LIST_TOP), X(LIST_X + LIST_W + 8f) + px(), Y(WIN_Y + WIN_H - 18f), 0x1AFFFFFF);

        Group group = groups.get(selectedGroup);
        font(Face.SEMIBOLD, 9f).draw(group.getName(), X(GRID_X), Y(GRID_TOP - 2f), Theme.WHITE, 0f, Align.LEFT);
        List<Game> games = group.getGames();
        for (int i = 0; i < games.size(); i++) {
            drawGame(games.get(i), i, mouseX, mouseY);
        }

        String last = Quickplay.lastLabel();
        if (last != null) {
            float again = anim("again", overAgain(mouseX, mouseY));
            float bw = font(Face.SEMIBOLD, 7.5f).getWidth("Play again: " + last, 0f) / u + 30f;
            float bx = WIN_X + WIN_W - 18f - bw, by = WIN_Y + WIN_H - 34f;
            RenderUtil.roundedRect(X(bx), Y(by), bw * u, 20f * u, 6f * u, RenderUtil.lerpColor(Theme.accent(0x40), Theme.ACCENT, again));
            Icons.draw(Icons.CHANGELOG, X(bx + 12f), Y(by + 10f), 11f * u, Theme.WHITE);
            font(Face.SEMIBOLD, 7.5f).draw("Play again: " + last, X(bx + 22f), Y(by + 10f), Theme.WHITE, 0f, Align.LEFT);
        }
        if (ClientSettings.get().keyHints.get()) {
            font(Face.REGULAR, 6.5f).draw("Press G to open, Esc to close", X(LIST_X), Y(WIN_Y + WIN_H - 24f), Theme.FAINT, 0f, Align.LEFT);
        }
        RenderUtil.setOpacity(1f);
    }

    private void drawGroup(Group group, int index, int mouseX, int mouseY) {
        float top = LIST_TOP + index * (ROW_H + 2f);
        boolean active = index == selectedGroup;
        float hover = anim("group." + index, over(mouseX, mouseY, LIST_X, top, LIST_W, ROW_H));
        if (active) {
            RenderUtil.roundedRectGradient(X(LIST_X), Y(top), LIST_W * u, ROW_H * u, 6f * u, Theme.deep(0x66), Theme.deep(0x26), Theme.deep(0x26), Theme.deep(0x66));
            RenderUtil.roundedRect(X(LIST_X), Y(top + ROW_H * 0.25f), 3f * u, ROW_H * 0.5f * u, 1.5f * u, Theme.ACCENT);
        } else if (hover > 0.01f) {
            RenderUtil.roundedRect(X(LIST_X), Y(top), LIST_W * u, ROW_H * u, 6f * u, RenderUtil.withAlpha(0xFFFFFF, 0.05f * hover));
        }
        Icons.draw(group.getIcon(), X(LIST_X + 18f), Y(top + ROW_H / 2f), 13f * u,
                active ? Theme.ACCENT : RenderUtil.lerpColor(Theme.MUTED, Theme.ACCENT_SOFT, hover));
        font(Face.REGULAR, 8.5f).draw(group.getName(), X(LIST_X + 32f), Y(top + ROW_H / 2f),
                active ? Theme.WHITE : RenderUtil.lerpColor(Theme.TEXT, Theme.WHITE, hover), 0f, Align.LEFT);
    }

    private void drawGame(Game game, int index, int mouseX, int mouseY) {
        float cellX = GRID_X + index % COLUMNS * (CELL_W + CELL_GAP);
        float cellY = GRID_TOP + 12f + index / COLUMNS * (CELL_H + CELL_GAP);
        float hover = anim("game." + selectedGroup + "." + index, over(mouseX, mouseY, cellX, cellY, CELL_W, CELL_H));
        int top = Skin.pick(RenderUtil.lerpColor(0xCC160E1F, 0xE62A1638, hover), Skin.card(hover));
        RenderUtil.roundedRectGradient(X(cellX), Y(cellY), CELL_W * u, CELL_H * u, Skin.radius(6f, 9f) * u, top, top, Skin.cardBottom(hover), Skin.cardBottom(hover));
        RenderUtil.roundedOutline(X(cellX), Y(cellY), CELL_W * u, CELL_H * u, 6f * u, px(),
                RenderUtil.lerpColor(0x1FFFFFFF, Theme.accent(0xCC), hover));
        font(Face.SEMIBOLD, 8.5f).draw(game.getName(), X(cellX + 10f), Y(cellY + 14f), Theme.WHITE, 0f, Align.LEFT);
        AviraFont small = font(Face.REGULAR, 6f);
        small.draw(game.getCommand(), X(cellX + 10f), Y(cellY + 27f), RenderUtil.lerpColor(Theme.FAINT, Theme.ACCENT_SOFT, hover), 0f, Align.LEFT);
        Icons.draw(Icons.CHEVRON, X(cellX + CELL_W - 12f), Y(cellY + CELL_H / 2f), 11f * u * (1f + 0.1f * hover),
                RenderUtil.lerpColor(Theme.FAINT, Theme.WHITE, hover));
    }

    private void chip(String text, float refX, float refY, int color) {
        AviraFont chip = font(Face.SEMIBOLD, 5.5f);
        float w = chip.getWidth(text, 0.12f) + 10f * u;
        RenderUtil.roundedRect(X(refX), Y(refY), w, 12f * u, 6f * u, RenderUtil.withAlpha(color, 0.2f));
        RenderUtil.roundedOutline(X(refX), Y(refY), w, 12f * u, 6f * u, px(), RenderUtil.withAlpha(color, 0.6f));
        chip.draw(text, X(refX) + w / 2f, Y(refY + 6f), color, 0.12f, Align.CENTER);
    }

    private boolean overAgain(int mouseX, int mouseY) {
        String last = Quickplay.lastLabel();
        if (last == null) {
            return false;
        }
        float bw = font(Face.SEMIBOLD, 7.5f).getWidth("Play again: " + last, 0f) / u + 30f;
        return over(mouseX, mouseY, WIN_X + WIN_W - 18f - bw, WIN_Y + WIN_H - 34f, bw, 20f);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton != 0) {
            return;
        }
        if (over(mouseX, mouseY, WIN_X + WIN_W - 30f, WIN_Y + 14f, 20f, 20f)) {
            mc.displayGuiScreen(null);
            return;
        }
        if (overAgain(mouseX, mouseY)) {
            play(Quickplay.last());
            return;
        }
        List<Group> groups = Quickplay.groups();
        for (int i = 0; i < groups.size(); i++) {
            if (over(mouseX, mouseY, LIST_X, LIST_TOP + i * (ROW_H + 2f), LIST_W, ROW_H)) {
                selectedGroup = i;
                return;
            }
        }
        List<Game> games = groups.get(selectedGroup).getGames();
        for (int i = 0; i < games.size(); i++) {
            float cellX = GRID_X + i % COLUMNS * (CELL_W + CELL_GAP);
            float cellY = GRID_TOP + 12f + i / COLUMNS * (CELL_H + CELL_GAP);
            if (over(mouseX, mouseY, cellX, cellY, CELL_W, CELL_H)) {
                play(games.get(i));
                return;
            }
        }
    }

    private void play(Game game) {
        if (game == null) {
            return;
        }
        mc.displayGuiScreen(null);
        Quickplay.join(game);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE || keyCode == mc.gameSettings.keyBindQuickplay.getKeyCode()) {
            mc.displayGuiScreen(null);
        } else if (keyCode == Keyboard.KEY_UP || keyCode == Keyboard.KEY_DOWN) {
            int count = Quickplay.groups().size();
            selectedGroup = (selectedGroup + (keyCode == Keyboard.KEY_UP ? count - 1 : 1)) % count;
        }
    }

    private float anim(String key, boolean target) {
        Float value = anims.get(key);
        float goal = target ? 1f : 0f;
        float next = Widgets.approach(value == null ? goal : value, goal, delta, 14f);
        anims.put(key, next);
        return next;
    }

    private boolean over(int mouseX, int mouseY, float refX, float refY, float refW, float refH) {
        return Widgets.inside(mouseX, mouseY, X(refX), Y(refY), refW * u, refH * u);
    }

    private float X(float ref) {
        return cx(ref);
    }

    private float Y(float ref) {
        return cy(ref);
    }
}
