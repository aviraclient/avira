package avira.screens.modern;

import java.awt.Desktop;
import java.io.File;

import avira.ClientSettings;
import avira.screens.gallery.ScreenshotGalleryScreen;
import avira.screens.hud.HudEditorScreen;
import avira.screens.menu.ClientMenuScreen;
import avira.screens.profiles.ProfilesScreen;
import avira.ui.Theme;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icons;
import avira.ui.render.ImageTexture;
import avira.ui.render.RenderUtil;
import net.minecraft.client.gui.GuiOptions;

final class ClientPage extends MenuPage {

    private static final float LIST_X = ModernMenu.WIN_X + 20f;
    private static final float LIST_W = 516f;
    private static final float SIDE_X = LIST_X + LIST_W + 14f;
    private static final float SIDE_W = ModernMenu.RIGHT - 14f - SIDE_X;
    private static final float LIST_TOP = ModernMenu.BODY_TOP + 16f;
    private static final float THEME_H = 196f;
    private static final float SHORTCUT_ROW = 30f;
    private static final String[] SHORTCUTS = { "Mod profiles", "Edit HUD layout", "Screenshot gallery", "Minecraft settings", "Config folder" };

    private final SettingsPanel panel;
    private final ModernMenu.Scroll scroll = new ModernMenu.Scroll();
    private ImageTexture[] shortcutIcons;

    ClientPage(ModernMenu m) {
        super(m);
        panel = new SettingsPanel(m, "client");
    }

    @Override
    void open() {
        shortcutIcons = new ImageTexture[] { Icons.PROFILES, Icons.EDIT_HUD, Icons.SCREENSHOT, Icons.MENU_SETTINGS, Icons.named("inventory_2") };
    }

    @Override
    void close() {
        panel.reset();
    }

    @Override
    void draw(int mouseX, int mouseY) {
        float top = ModernMenu.BODY_TOP, bottom = ModernMenu.BODY_BOTTOM;
        m.caps("CLIENT", LIST_X + 4f, top + 6f, ModernMenu.TEXT3);
        float view = bottom - LIST_TOP;
        float content = panel.height(ClientSettings.get().getSettings(), null, LIST_W);
        float max = scroll.update(content, view, m.delta);
        m.clip(LIST_X - 2f, LIST_TOP - 2f, LIST_W + 4f, view + 2f);
        boolean inList = m.over(mouseX, mouseY, LIST_X, LIST_TOP, LIST_W, view);
        panel.draw(ClientSettings.get().getSettings(), null, LIST_X, LIST_TOP - scroll.value, LIST_W, mouseX, inList ? mouseY : -9999);
        m.unclip();
        m.scrollbar(LIST_X + LIST_W + 4f, LIST_TOP, bottom, scroll.value, max);
        drawThemes(mouseX, mouseY);
        drawShortcuts(mouseX, mouseY);
    }

    private void drawThemes(int mouseX, int mouseY) {
        float top = ModernMenu.BODY_TOP;
        m.card(SIDE_X, top, SIDE_W, THEME_H, 18f, ModernMenu.CARD);
        m.caps("THEME", SIDE_X + 16f, top + 16f, ModernMenu.TEXT3);
        Theme.Preset[] presets = Theme.Preset.values();
        float cellW = (SIDE_W - 28f) / 2f;
        AviraFont name = m.f(Face.REGULAR, 7.2f);
        for (int i = 0; i < presets.length; i++) {
            float x = SIDE_X + 14f + (i % 2) * cellW, y = top + 28f + (i / 2) * 27f;
            boolean active = Theme.preset() == presets[i];
            float hover = m.anim("theme." + i, m.over(mouseX, mouseY, x, y, cellW - 4f, 24f));
            if (active || hover > 0.01f) {
                RenderUtil.roundedRect(m.X(x), m.Y(y), (cellW - 4f) * m.u(), 24f * m.u(), 9f * m.u(), active ? 0xFF22232A : RenderUtil.withAlpha(0xFFFFFF, 0.04f * hover));
            }
            if (active) {
                RenderUtil.roundedOutline(m.X(x), m.Y(y), (cellW - 4f) * m.u(), 24f * m.u(), 9f * m.u(), m.hair(), RenderUtil.withAlpha(presets[i].getAccent() & 0xFFFFFF, 0.7f));
            }
            RenderUtil.circle(m.X(x + 13f), m.Y(y + 12f), 6.5f * m.u(), presets[i].getAccent());
            RenderUtil.circle(m.X(x + 15f), m.Y(y + 10f), 2.4f * m.u(), presets[i].getSoft());
            name.draw(ModernMenu.fit(name, presets[i].getDisplayName(), (cellW - 32f) * m.u()), m.X(x + 25f), m.Y(y + 12f), active ? ModernMenu.TEXT : ModernMenu.TEXT2, 0f, Align.LEFT);
        }
    }

    private void drawShortcuts(int mouseX, int mouseY) {
        float top = ModernMenu.BODY_TOP + THEME_H + 10f;
        float h = 26f + SHORTCUTS.length * SHORTCUT_ROW + 6f;
        m.card(SIDE_X, top, SIDE_W, h, 18f, ModernMenu.CARD);
        m.caps("SHORTCUTS", SIDE_X + 16f, top + 16f, ModernMenu.TEXT3);
        AviraFont label = m.f(Face.REGULAR, 8f);
        for (int i = 0; i < SHORTCUTS.length; i++) {
            float y = top + 26f + i * SHORTCUT_ROW;
            float hover = m.anim("shortcut." + i, m.over(mouseX, mouseY, SIDE_X + 8f, y, SIDE_W - 16f, SHORTCUT_ROW));
            if (hover > 0.01f) {
                RenderUtil.roundedRect(m.X(SIDE_X + 8f), m.Y(y), (SIDE_W - 16f) * m.u(), SHORTCUT_ROW * m.u(), 9f * m.u(), RenderUtil.withAlpha(0xFFFFFF, 0.05f * hover));
            }
            Icons.draw(shortcutIcons[i], m.X(SIDE_X + 24f), m.Y(y + SHORTCUT_ROW / 2f), 13f * m.u(), RenderUtil.lerpColor(ModernMenu.TEXT3, Theme.ACCENT_SOFT, hover));
            label.draw(SHORTCUTS[i], m.X(SIDE_X + 40f), m.Y(y + SHORTCUT_ROW / 2f), RenderUtil.lerpColor(ModernMenu.TEXT2, ModernMenu.TEXT, hover), 0f, Align.LEFT);
            Icons.draw(Icons.CHEVRON, m.X(SIDE_X + SIDE_W - 22f + 2f * hover), m.Y(y + SHORTCUT_ROW / 2f), 11f * m.u(), ModernMenu.TEXT3);
        }
    }

    @Override
    void click(int mouseX, int mouseY) {
        float top = ModernMenu.BODY_TOP;
        Theme.Preset[] presets = Theme.Preset.values();
        float cellW = (SIDE_W - 28f) / 2f;
        for (int i = 0; i < presets.length; i++) {
            if (m.over(mouseX, mouseY, SIDE_X + 14f + (i % 2) * cellW, top + 28f + (i / 2) * 27f, cellW - 4f, 24f)) {
                ClientSettings.get().setTheme(presets[i]);
                m.click();
                return;
            }
        }
        float shortcutsTop = top + THEME_H + 10f + 26f;
        for (int i = 0; i < SHORTCUTS.length; i++) {
            if (m.over(mouseX, mouseY, SIDE_X + 8f, shortcutsTop + i * SHORTCUT_ROW, SIDE_W - 16f, SHORTCUT_ROW)) {
                m.click();
                shortcut(i);
                return;
            }
        }
        float view = ModernMenu.BODY_BOTTOM - LIST_TOP;
        if (!m.over(mouseX, mouseY, LIST_X, LIST_TOP, LIST_W, view)) {
            return;
        }
        int style = ClientSettings.get().interfaceStyle.getIndex();
        panel.click(ClientSettings.get().getSettings(), null, LIST_X, LIST_TOP - scroll.value, LIST_W, mouseX, mouseY);
        afterChange(style);
    }

    private void afterChange(int style) {
        if (!panel.takeChanged()) {
            return;
        }
        ClientSettings.get().save();
        if (ClientSettings.get().interfaceStyle.getIndex() != style) {
            m.mc.displayGuiScreen(new ClientMenuScreen(m.parent, ClientMenuScreen.Page.SETTINGS));
        }
    }

    private void shortcut(int index) {
        switch (index) {
        case 0:
            m.mc.displayGuiScreen(new ProfilesScreen(m));
            break;
        case 1:
            m.mc.displayGuiScreen(m.parent instanceof HudEditorScreen ? m.parent : new HudEditorScreen());
            break;
        case 2:
            m.mc.displayGuiScreen(new ScreenshotGalleryScreen(m));
            break;
        case 3:
            m.mc.displayGuiScreen(new GuiOptions(m, m.mc.gameSettings));
            break;
        default:
            File folder = new File(m.mc.mcDataDir, "avira");
            folder.mkdirs();
            try {
                Desktop.getDesktop().open(folder);
            } catch (Exception e) {
                System.err.println("Avira: could not open " + folder + ": " + e);
            }
            break;
        }
    }

    @Override
    boolean mousePressed(int mouseX, int mouseY, int button) {
        return panel.mousePressed(button);
    }

    @Override
    void drag(int mouseX, int mouseY) {
        panel.drag(mouseX);
    }

    @Override
    void release() {
        boolean dragging = panel.dragging();
        panel.release();
        if (dragging && panel.takeChanged()) {
            ClientSettings.get().save();
            m.initGui();
        }
    }

    @Override
    void wheel(int mouseX, int mouseY, int direction) {
        if (m.over(mouseX, mouseY, LIST_X, LIST_TOP, LIST_W, ModernMenu.BODY_BOTTOM - LIST_TOP)) {
            scroll.by(direction * 56f);
        }
    }

    @Override
    boolean key(char typedChar, int keyCode) {
        if (panel.key(typedChar, keyCode)) {
            ClientSettings.get().save();
            return true;
        }
        return false;
    }
}
