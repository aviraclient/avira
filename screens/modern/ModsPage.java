package avira.screens.modern;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.lwjgl.input.Keyboard;

import avira.AviraClient;
import avira.modules.Category;
import avira.modules.HudModule;
import avira.modules.Module;
import avira.ui.Theme;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icons;
import avira.ui.render.ImageTexture;
import avira.ui.render.RenderUtil;
import net.minecraft.util.ChatAllowedCharacters;

final class ModsPage extends MenuPage {

    private static final String[] RAIL = { "All", "Favs", "HUD", "PvP", "Bedwars", "Servers", "Visual", "Utility" };
    private static final Category[] RAIL_CATEGORY = { null, null, Category.HUD, Category.PVP, Category.BEDWARS, Category.SERVERS, Category.VISUAL, Category.UTILITY };
    private static final String[] SORTS = { "A - Z", "On first", "Favorites first" };

    private static final float LIST_X = ModernMenu.RAIL_X + ModernMenu.RAIL_W + 20f;
    private static final float LIST_W = 292f;
    private static final float LIST_TOP = ModernMenu.BODY_TOP + 58f;
    private static final float ROW_H = 42f, ROW_GAP = 4f;
    private static final float INSPECT_X = LIST_X + LIST_W + 12f;
    private static final float INSPECT_W = ModernMenu.RIGHT - 14f - INSPECT_X;
    private static final float INSPECT_BODY = ModernMenu.BODY_TOP + 96f;

    private final SettingsPanel panel;
    private final ModernMenu.Scroll listScroll = new ModernMenu.Scroll();
    private final ModernMenu.Scroll inspectScroll = new ModernMenu.Scroll();
    private ImageTexture[] railIcons;
    private int rail;
    private int sort;
    private String query = "";
    private boolean searchFocused;
    private Module selected;
    private boolean picked;

    ModsPage(ModernMenu m) {
        super(m);
        panel = new SettingsPanel(m, "mods");
    }

    @Override
    void open() {
        railIcons = new ImageTexture[] { Icons.named("dashboard_customize"), Icons.HEART_FILLED, Icons.named("layers"), Icons.named("sports_martial_arts"),
                Icons.named("bed"), Icons.named("public"), Icons.named("auto_awesome"), Icons.named("build") };
    }

    @Override
    void close() {
        panel.reset();
        searchFocused = false;
    }

    private static ImageTexture icon(Category category) {
        switch (category) {
        case HUD:
            return Icons.named("layers");
        case PVP:
            return Icons.named("sports_martial_arts");
        case BEDWARS:
            return Icons.named("bed");
        case SERVERS:
            return Icons.named("public");
        case VISUAL:
            return Icons.named("auto_awesome");
        default:
            return Icons.named("build");
        }
    }

    private List<Module> visible() {
        List<Module> list = new ArrayList<Module>();
        String needle = query.trim().toLowerCase(Locale.ROOT);
        for (Module module : AviraClient.getInstance.getModuleManager.getModules()) {
            if (rail == 1 && !module.isFavorite()) {
                continue;
            }
            if (RAIL_CATEGORY[rail] != null && module.getCategory() != RAIL_CATEGORY[rail]) {
                continue;
            }
            if (needle.isEmpty() || module.getName().toLowerCase(Locale.ROOT).contains(needle)
                    || module.getDescription().toLowerCase(Locale.ROOT).contains(needle)) {
                list.add(module);
            }
        }
        Collections.sort(list, new Comparator<Module>() {
            @Override
            public int compare(Module a, Module b) {
                if (sort == 1 && a.isEnabled() != b.isEnabled()) {
                    return a.isEnabled() ? -1 : 1;
                }
                if (sort == 2 && a.isFavorite() != b.isFavorite()) {
                    return a.isFavorite() ? -1 : 1;
                }
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
        return list;
    }

    @Override
    void draw(int mouseX, int mouseY) {
        m.drawRail("mods", RAIL, railIcons, rail, mouseX, mouseY);
        List<Module> modules = visible();
        if (!picked && selected == null && !modules.isEmpty()) {
            selected = modules.get(0);
            picked = true;
        }
        drawSearch(mouseX, mouseY, modules.size());
        drawList(modules, mouseX, mouseY);
        drawInspector(mouseX, mouseY);
    }

    private void drawSearch(int mouseX, int mouseY, int count) {
        float y = ModernMenu.BODY_TOP;
        float focus = m.anim("search", searchFocused || m.over(mouseX, mouseY, LIST_X, y, LIST_W, 34f));
        RenderUtil.roundedRect(m.X(LIST_X), m.Y(y), LIST_W * m.u(), 34f * m.u(), 12f * m.u(), RenderUtil.lerpColor(ModernMenu.SURFACE, ModernMenu.SURFACE_HOVER, focus));
        RenderUtil.roundedOutline(m.X(LIST_X), m.Y(y), LIST_W * m.u(), 34f * m.u(), 12f * m.u(), m.hair(),
                searchFocused ? Theme.accent(0xB3) : RenderUtil.lerpColor(ModernMenu.LINE, ModernMenu.LINE2, focus));
        Icons.draw(Icons.SEARCH, m.X(LIST_X + 18f), m.Y(y + 17f), 13f * m.u(), searchFocused ? Theme.ACCENT_SOFT : ModernMenu.TEXT3);
        AviraFont input = m.f(Face.REGULAR, 8.5f);
        m.clip(LIST_X + 30f, y, LIST_W - 40f, 34f);
        if (query.isEmpty()) {
            input.draw("Search " + AviraClient.getInstance.getModuleManager.getModules().size() + " mods", m.X(LIST_X + 32f), m.Y(y + 17f), ModernMenu.TEXT3, 0f, Align.LEFT);
        } else {
            input.draw(query, m.X(LIST_X + 32f), m.Y(y + 17f), ModernMenu.TEXT, 0f, Align.LEFT);
        }
        m.unclip();
        if (searchFocused && System.currentTimeMillis() / 500L % 2L == 0L) {
            float end = m.X(LIST_X + 32f) + (query.isEmpty() ? 0f : input.getWidth(query, 0f)) + 1f * m.u();
            RenderUtil.rect(end, m.Y(y + 11f), end + m.hair(), m.Y(y + 23f), Theme.ACCENT_SOFT);
        }
        if (!query.isEmpty()) {
            float clear = m.anim("searchClear", m.over(mouseX, mouseY, LIST_X + LIST_W - 26f, y + 7f, 20f, 20f));
            Icons.draw(Icons.CLOSE, m.X(LIST_X + LIST_W - 16f), m.Y(y + 17f), 11f * m.u(), RenderUtil.lerpColor(ModernMenu.TEXT3, ModernMenu.TEXT, clear));
        }
        float metaY = y + 47f;
        int on = 0;
        for (Module module : AviraClient.getInstance.getModuleManager.getModules()) {
            if (module.isEnabled()) {
                on++;
            }
        }
        AviraFont meta = m.f(Face.REGULAR, 7f);
        meta.draw(count + (count == 1 ? " mod" : " mods") + "  -  " + on + " on", m.X(LIST_X + 4f), m.Y(metaY), ModernMenu.TEXT3, 0.02f, Align.LEFT);
        String sortLabel = "Sort: " + SORTS[sort];
        float sortW = meta.getWidth(sortLabel, 0.02f) / m.u();
        float hover = m.anim("sort", m.over(mouseX, mouseY, LIST_X + LIST_W - sortW - 18f, metaY - 8f, sortW + 18f, 16f));
        meta.draw(sortLabel, m.X(LIST_X + LIST_W - 14f), m.Y(metaY), RenderUtil.lerpColor(ModernMenu.TEXT2, ModernMenu.TEXT, hover), 0.02f, Align.RIGHT);
        Icons.draw(Icons.EXPAND, m.X(LIST_X + LIST_W - 6f), m.Y(metaY), 10f * m.u(), RenderUtil.lerpColor(ModernMenu.TEXT3, ModernMenu.TEXT, hover));
    }

    private void drawList(List<Module> modules, int mouseX, int mouseY) {
        float view = ModernMenu.BODY_BOTTOM - LIST_TOP;
        float max = listScroll.update(modules.size() * (ROW_H + ROW_GAP) - ROW_GAP, view, m.delta);
        boolean inList = m.over(mouseX, mouseY, LIST_X, LIST_TOP, LIST_W, view);
        m.clip(LIST_X - 2f, LIST_TOP - 2f, LIST_W + 4f, view + 2f);
        for (int i = 0; i < modules.size(); i++) {
            float y = LIST_TOP + i * (ROW_H + ROW_GAP) - listScroll.value;
            if (y + ROW_H < LIST_TOP || y > ModernMenu.BODY_BOTTOM) {
                continue;
            }
            drawRow(modules.get(i), y, inList, mouseX, mouseY);
        }
        m.unclip();
        if (modules.isEmpty()) {
            m.f(Face.REGULAR, 8f).draw(rail == 1 && query.isEmpty() ? "No favorites yet. Tap the heart on a mod." : "No mods match your search.",
                    m.X(LIST_X + LIST_W / 2f), m.Y(LIST_TOP + 40f), ModernMenu.TEXT3, 0f, Align.CENTER);
        }
        m.scrollbar(LIST_X + LIST_W + 3f, LIST_TOP, ModernMenu.BODY_BOTTOM, listScroll.value, max);
    }

    private void drawRow(Module module, float y, boolean inList, int mouseX, int mouseY) {
        String key = module.getName();
        boolean isSelected = module == selected;
        float hover = m.anim("row." + key, inList && m.over(mouseX, mouseY, LIST_X, y, LIST_W, ROW_H));
        float sel = m.anim("sel." + key, isSelected);
        float on = m.anim("on." + key, module.isEnabled());
        int fill = RenderUtil.lerpColor(RenderUtil.withAlpha(0xFFFFFF, 0.035f * hover), ModernMenu.SURFACE_SELECTED, sel);
        RenderUtil.roundedRect(m.X(LIST_X), m.Y(y), LIST_W * m.u(), ROW_H * m.u(), 12f * m.u(), fill);
        if (sel > 0.01f) {
            RenderUtil.roundedOutline(m.X(LIST_X), m.Y(y), LIST_W * m.u(), ROW_H * m.u(), 12f * m.u(), m.hair(), RenderUtil.withAlpha(Theme.ACCENT & 0xFFFFFF, 0.45f * sel));
        }
        float tile = 28f;
        RenderUtil.roundedRect(m.X(LIST_X + 8f), m.Y(y + 7f), tile * m.u(), tile * m.u(), 9f * m.u(), RenderUtil.lerpColor(0xFF202127, Theme.accent(0x38), on));
        Icons.draw(icon(module.getCategory()), m.X(LIST_X + 8f + tile / 2f), m.Y(y + ROW_H / 2f), 14f * m.u(), RenderUtil.lerpColor(ModernMenu.TEXT3, Theme.ACCENT_SOFT, on));
        AviraFont name = m.f(Face.SEMIBOLD, 8.6f);
        float textX = LIST_X + 46f;
        float nameEnd = name.draw(module.getName(), m.X(textX), m.Y(y + 15.5f), ModernMenu.TEXT, 0f, Align.LEFT);
        if (module.isFavorite()) {
            Icons.draw(Icons.HEART_FILLED, nameEnd + 7f * m.u(), m.Y(y + 15.5f), 9f * m.u(), Theme.ACCENT);
        }
        AviraFont desc = m.f(Face.REGULAR, 6.8f);
        desc.draw(ModernMenu.fit(desc, module.getDescription(), (LIST_W - 46f - 52f) * m.u()), m.X(textX), m.Y(y + 28f), ModernMenu.TEXT3, 0f, Align.LEFT);
        m.toggle(LIST_X + LIST_W - 42f, y + ROW_H / 2f - 8f, 30f, 16f, on);
    }

    private void drawInspector(int mouseX, int mouseY) {
        float top = ModernMenu.BODY_TOP, bottom = ModernMenu.BODY_BOTTOM;
        m.card(INSPECT_X, top, INSPECT_W, bottom - top, 18f, ModernMenu.CARD);
        Module module = selected;
        if (module == null) {
            float cx = INSPECT_X + INSPECT_W / 2f;
            RenderUtil.circle(m.X(cx), m.Y(top + 150f), 34f * m.u(), Theme.accent(0x1F));
            Icons.draw(Icons.MODULES_LARGE, m.X(cx), m.Y(top + 150f), 30f * m.u(), Theme.ACCENT_SOFT);
            m.f(Face.SEMIBOLD, 13f).draw("Pick a mod", m.X(cx), m.Y(top + 206f), ModernMenu.TEXT, 0f, Align.CENTER);
            m.f(Face.REGULAR, 8f).draw("Its live preview and settings show up here.", m.X(cx), m.Y(top + 224f), ModernMenu.TEXT3, 0f, Align.CENTER);
            return;
        }
        float right = INSPECT_X + INSPECT_W;
        float on = m.anim("inspect.on." + module.getName(), module.isEnabled());
        RenderUtil.roundedRect(m.X(INSPECT_X + 18f), m.Y(top + 16f), 36f * m.u(), 36f * m.u(), 11f * m.u(), RenderUtil.lerpColor(0xFF202127, Theme.accent(0x40), on));
        Icons.draw(icon(module.getCategory()), m.X(INSPECT_X + 36f), m.Y(top + 34f), 18f * m.u(), RenderUtil.lerpColor(ModernMenu.TEXT2, Theme.ACCENT_SOFT, on));
        AviraFont title = m.f(Face.SEMIBOLD, 14f);
        title.draw(ModernMenu.fit(title, module.getName(), (INSPECT_W - 170f) * m.u()), m.X(INSPECT_X + 64f), m.Y(top + 27f), ModernMenu.TEXT, 0f, Align.LEFT);
        String sub = module.getCategory().getDisplayName().toUpperCase(Locale.ROOT) + (module.isEnabled() ? "  -  ON" : "  -  OFF");
        m.f(Face.SEMIBOLD, 6f).draw(sub, m.X(INSPECT_X + 64f), m.Y(top + 43f), module.isEnabled() ? Theme.ACCENT_SOFT : ModernMenu.TEXT3, 0.14f, Align.LEFT);
        m.toggle(right - 18f - 40f, top + 23f, 40f, 22f, on);
        float heartX = right - 18f - 40f - 22f;
        float heart = m.anim("inspect.heart", m.over(mouseX, mouseY, heartX - 13f, top + 21f, 26f, 26f));
        RenderUtil.circle(m.X(heartX), m.Y(top + 34f), 13f * m.u(), RenderUtil.lerpColor(0xFF1C1D22, 0xFF26272D, heart));
        Icons.draw(module.isFavorite() ? Icons.HEART_FILLED : Icons.HEART, m.X(heartX), m.Y(top + 34f), 13f * m.u(),
                module.isFavorite() ? Theme.ACCENT : RenderUtil.lerpColor(ModernMenu.TEXT3, Theme.ACCENT_SOFT, heart));
        AviraFont desc = m.f(Face.REGULAR, 7.8f);
        List<String> lines = ModernMenu.wrap(module.getDescription(), desc, (INSPECT_W - 36f) * m.u());
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            desc.draw(lines.get(i), m.X(INSPECT_X + 18f), m.Y(top + 66f + i * 11f), ModernMenu.TEXT2, 0f, Align.LEFT);
        }
        RenderUtil.rect(m.X(INSPECT_X + 18f), m.Y(INSPECT_BODY - 6f), m.X(right - 18f), m.Y(INSPECT_BODY - 6f) + m.hair(), ModernMenu.LINE);

        float contentW = INSPECT_W - 32f;
        float panelH = panel.height(module.getSettings(), actions(module), contentW);
        float content = 136f + 22f + (panelH > 0f ? panelH : 30f) + 10f;
        float view = bottom - 8f - INSPECT_BODY;
        float max = inspectScroll.update(content, view, m.delta);
        m.clip(INSPECT_X + 2f, INSPECT_BODY, INSPECT_W - 4f, view);
        float y = INSPECT_BODY + 4f - inspectScroll.value;
        RenderUtil.roundedRect(m.X(INSPECT_X + 16f), m.Y(y), contentW * m.u(), 126f * m.u(), 14f * m.u(), ModernMenu.WELL);
        RenderUtil.roundedOutline(m.X(INSPECT_X + 16f), m.Y(y), contentW * m.u(), 126f * m.u(), 14f * m.u(), m.hair(), ModernMenu.LINE);
        m.caps("LIVE PREVIEW", INSPECT_X + 28f, y + 14f, ModernMenu.TEXT3);
        module.renderPreview(m.X(INSPECT_X + 16f + contentW / 2f), m.Y(y + 70f), (contentW - 60f) * m.u(), 82f * m.u());
        y += 136f;
        m.caps("SETTINGS", INSPECT_X + 20f, y + 6f, ModernMenu.TEXT3);
        y += 16f;
        if (panelH > 0f) {
            panel.draw(module.getSettings(), actions(module), INSPECT_X + 16f, y, contentW, mouseX, m.over(mouseX, mouseY, INSPECT_X, INSPECT_BODY, INSPECT_W, view) ? mouseY : -9999);
        } else {
            m.f(Face.REGULAR, 7.6f).draw("This mod has no settings.", m.X(INSPECT_X + 20f), m.Y(y + 10f), ModernMenu.TEXT3, 0f, Align.LEFT);
        }
        m.unclip();
        m.scrollbar(right - 7f, INSPECT_BODY, bottom - 8f, inspectScroll.value, max);
    }

    private List<SettingsPanel.Action> actions(final Module module) {
        if (!(module instanceof HudModule)) {
            return null;
        }
        List<SettingsPanel.Action> list = new ArrayList<SettingsPanel.Action>();
        list.add(new SettingsPanel.Action("Position and size", "Move it back to where it started.", "Reset", new Runnable() {
            @Override
            public void run() {
                ((HudModule) module).resetLayout();
            }
        }));
        return list;
    }

    @Override
    void click(int mouseX, int mouseY) {
        int railIndex = m.railAt(RAIL.length, mouseX, mouseY);
        if (railIndex >= 0) {
            if (railIndex != rail) {
                m.click();
            }
            rail = railIndex;
            listScroll.reset();
            return;
        }
        float y = ModernMenu.BODY_TOP;
        if (!query.isEmpty() && m.over(mouseX, mouseY, LIST_X + LIST_W - 26f, y + 7f, 20f, 20f)) {
            query = "";
            listScroll.reset();
            return;
        }
        searchFocused = m.over(mouseX, mouseY, LIST_X, y, LIST_W, 34f);
        if (searchFocused) {
            return;
        }
        if (m.over(mouseX, mouseY, LIST_X + LIST_W / 2f, y + 39f, LIST_W / 2f, 16f)) {
            sort = (sort + 1) % SORTS.length;
            m.click();
            return;
        }
        float view = ModernMenu.BODY_BOTTOM - LIST_TOP;
        if (m.over(mouseX, mouseY, LIST_X, LIST_TOP, LIST_W, view)) {
            List<Module> modules = visible();
            for (int i = 0; i < modules.size(); i++) {
                float rowY = LIST_TOP + i * (ROW_H + ROW_GAP) - listScroll.value;
                if (!m.over(mouseX, mouseY, LIST_X, rowY, LIST_W, ROW_H)) {
                    continue;
                }
                Module module = modules.get(i);
                if (m.over(mouseX, mouseY, LIST_X + LIST_W - 50f, rowY, 50f, ROW_H)) {
                    module.toggle();
                    m.click();
                } else if (module != selected) {
                    selected = module;
                    panel.reset();
                    inspectScroll.reset();
                    m.click();
                }
                return;
            }
            return;
        }
        clickInspector(mouseX, mouseY);
    }

    private void clickInspector(int mouseX, int mouseY) {
        Module module = selected;
        if (module == null) {
            return;
        }
        float top = ModernMenu.BODY_TOP;
        float right = INSPECT_X + INSPECT_W;
        if (m.over(mouseX, mouseY, right - 18f - 40f, top + 21f, 40f, 26f)) {
            module.toggle();
            m.click();
            return;
        }
        float heartX = right - 18f - 40f - 22f;
        if (m.over(mouseX, mouseY, heartX - 13f, top + 21f, 26f, 26f)) {
            module.setFavorite(!module.isFavorite());
            m.click();
            return;
        }
        float view = ModernMenu.BODY_BOTTOM - 8f - INSPECT_BODY;
        if (!m.over(mouseX, mouseY, INSPECT_X, INSPECT_BODY, INSPECT_W, view)) {
            return;
        }
        float y = INSPECT_BODY + 4f - inspectScroll.value + 136f + 16f;
        panel.click(module.getSettings(), actions(module), INSPECT_X + 16f, y, INSPECT_W - 32f, mouseX, mouseY);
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
        panel.release();
    }

    @Override
    void wheel(int mouseX, int mouseY, int direction) {
        if (m.over(mouseX, mouseY, LIST_X, LIST_TOP, LIST_W, ModernMenu.BODY_BOTTOM - LIST_TOP)) {
            listScroll.by(direction * 56f);
        } else if (m.over(mouseX, mouseY, INSPECT_X, ModernMenu.BODY_TOP, INSPECT_W, ModernMenu.BODY_BOTTOM - ModernMenu.BODY_TOP)) {
            inspectScroll.by(direction * 56f);
        }
    }

    @Override
    boolean key(char typedChar, int keyCode) {
        if (panel.key(typedChar, keyCode)) {
            return true;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (searchFocused || !query.isEmpty()) {
                searchFocused = false;
                query = "";
                listScroll.reset();
                return true;
            }
            return false;
        }
        if (keyCode == Keyboard.KEY_BACK) {
            if (!query.isEmpty()) {
                query = query.substring(0, query.length() - 1);
                listScroll.reset();
            }
            return true;
        }
        if (keyCode == Keyboard.KEY_UP || keyCode == Keyboard.KEY_DOWN) {
            List<Module> modules = visible();
            if (!modules.isEmpty()) {
                int index = modules.indexOf(selected);
                index = keyCode == Keyboard.KEY_UP ? Math.max(0, index - 1) : Math.min(modules.size() - 1, index + 1);
                selected = modules.get(index);
                panel.reset();
                inspectScroll.reset();
                float rowTop = index * (ROW_H + ROW_GAP);
                float view = ModernMenu.BODY_BOTTOM - LIST_TOP;
                if (rowTop < listScroll.target) {
                    listScroll.target = rowTop;
                } else if (rowTop + ROW_H > listScroll.target + view) {
                    listScroll.target = rowTop + ROW_H - view;
                }
            }
            return true;
        }
        if ((keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) && selected != null) {
            selected.toggle();
            m.click();
            return true;
        }
        if (ChatAllowedCharacters.isAllowedCharacter(typedChar) && typedChar != ' ' || searchFocused && typedChar == ' ') {
            if (query.length() < 32) {
                query += typedChar;
                searchFocused = true;
                listScroll.reset();
            }
            return true;
        }
        return false;
    }
}
