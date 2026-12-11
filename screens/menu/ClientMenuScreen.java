package avira.screens.menu;

import java.awt.Color;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import avira.AviraClient;
import avira.ClientSettings;
import avira.cosmetics.Cape;
import avira.cosmetics.Cosmetic;
import avira.cosmetics.CosmeticsManager;
import avira.cosmetics.Shapes;
import avira.emotes.Emote;
import avira.emotes.EmoteManager;
import avira.emotes.Emotes;
import avira.modules.Category;
import avira.modules.HudModule;
import avira.modules.Module;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.KeySetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.modules.settings.TextSetting;
import avira.profiles.ProfileManager;
import avira.screens.gallery.ScreenshotGalleryScreen;
import avira.screens.hud.HudEditorScreen;
import avira.screens.profiles.ProfilesScreen;
import avira.ui.AviraScreen;
import avira.ui.Skin;
import avira.ui.Style;
import avira.ui.Theme;
import avira.ui.Widgets;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts.Face;
import avira.ui.render.ImageTexture;
import avira.ui.render.Icons;
import avira.ui.render.PlayerPreview;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.ResourceLocation;

public class ClientMenuScreen extends AviraScreen {

    public enum Page {
        MODULES, COSMETICS, SETTINGS
    }

    private static final ResourceLocation LOGO = new ResourceLocation("aviraclient/images/logo.png");
    private static final int[] MARK_AREA = { 395, 335, 460, 395 };
    private static ImageTexture logoMark;
    private static boolean logoLoaded;
    private static final Map<String, ImageTexture> CAPE_THUMBNAILS = new HashMap<String, ImageTexture>();

    private static final String[] SORTS = { "A - Z", "Z - A", "Favorites", "Enabled" };
    private static final Category[] TABS = { null, Category.HUD, Category.PVP, Category.BEDWARS, Category.SERVERS, Category.VISUAL, Category.UTILITY };

    private static final float WIN_X = 90f, WIN_Y = 38f, WIN_W = 780f, WIN_H = 464f;
    private static final float SIDEBAR_RIGHT = 270f;
    private static final float CONTENT_X = 290f, CONTENT_RIGHT = 850f;
    private static final float GRID_TOP = 166f, GRID_BOTTOM = 492f;
    private static final float TOOLBAR_Y = 134f, TOOLBAR_H = 22f, SORT_X = 756f, VIEW_X = SORT_X - 28f;
    private static final float ROW_H = 30f, ROW_GAP = 6f, ROW_W = (CONTENT_RIGHT - CONTENT_X - ROW_GAP) / 2f;
    private static final float CARD_W = 180f, CARD_H = 146f, CARD_GAP = 10f;
    private static final float OPTIONS_TOP = 140f, OPTIONS_RIGHT = 632f, PREVIEW_X = 646f;
    private static final float CAPES_X = 474f, CAPE_W = 88f, CAPE_H = 128f, CAPE_GAP = 8f;
    private static final float PROFILE_X = 704f, PROFILE_Y = 52f, PROFILE_W = 122f, PROFILE_H = 20f, PROFILE_ROW = 20f;
    private static final int PROFILE_ROWS = 8;

    private final GuiScreen parent;
    private final Map<String, Float> anims = new HashMap<String, Float>();
    private float delta;

    private Page page;
    private int cosmeticTab;
    private String query = "";
    private Category category;
    private boolean searchFocused;
    private int sort;
    private boolean sortOpen;
    private boolean profileOpen;
    private float scroll, scrollTarget;
    private Module selected;
    private NumberSetting draggingSlider;
    private ColorSetting draggingHue;
    private float hueLeft, hueWidth;
    private KeySetting listeningKey;
    private TextSetting editingText;
    private float sliderLeft, sliderWidth;
    private float previewYaw = 160f;
    private boolean rotatingPreview;
    private int lastDragX;

    public ClientMenuScreen(GuiScreen parent, Page page) {
        this.parent = parent;
        this.page = page;
    }

    public GuiScreen getParent() {
        return parent;
    }

    public Page getPage() {
        return page;
    }

    private static final float MIN_PIXELS_PER_UNIT = 1.15f;
    private static final float THEME_W = 87f, THEME_H = 32f, THEME_GAP = 6f;
    private static final String[] COSMETIC_TABS = { "Capes", "Hats", "Wings", "Halos", "Ears", "Bandanas", "Auras", "Emotes" };
    private static final int EMOTE_TAB = 7;
    private static final float COSMETIC_TAB_Y = 98f, COSMETIC_TAB_H = 20f;
    private static final float EMOTE_H = 78f;

    @Override
    public void initGui() {
        super.initGui();
        float windowScale = ClientSettings.get().windowSize.get() / 100f;
        u *= Math.max(windowScale, Math.min(1f, MIN_PIXELS_PER_UNIT / (u * scaleFactor)));
        Icons.load();
        Keyboard.enableRepeatEvents(true);
        if (!logoLoaded) {
            ImageTexture sheet = ImageTexture.load(LOGO);
            logoMark = sheet == null ? null : sheet.crop(MARK_AREA[0], MARK_AREA[1], MARK_AREA[2], MARK_AREA[3]);
            logoLoaded = true;
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        AviraClient.getInstance.getModuleManager.save();
        ClientSettings.get().save();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        delta = frameDelta();
        float opened = appear(0f, 300f);
        RenderUtil.setOpacity(opened);
        RenderUtil.rect(0, 0, width, height, RenderUtil.withAlpha(Skin.dim(), ClientSettings.get().backgroundDim.get() / 100f));
        boolean rise = Style.modern() && opened < 1f;
        if (rise) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(0f, (1f - opened) * 10f * u, 0f);
        }

        float x = X(WIN_X), y = Y(WIN_Y), w = WIN_W * u, h = WIN_H * u;
        Skin.window(x, y, w, h, u, px());

        drawTopBar(mouseX, mouseY);
        drawSidebar(mouseX, mouseY);
        if (page == Page.COSMETICS) {
            drawCosmetics(mouseX, mouseY);
        } else if (page == Page.SETTINGS) {
            drawSettings(mouseX, mouseY);
        } else if (selected != null) {
            drawOptions(mouseX, mouseY);
        } else {
            drawModules(mouseX, mouseY);
        }
        drawProfileMenu(mouseX, mouseY);
        if (rise) {
            GlStateManager.popMatrix();
        }
        RenderUtil.setOpacity(1f);
    }

    private void drawTopBar(int mouseX, int mouseY) {
        if (logoMark != null) {
            float markWidth = 26f * u;
            float markHeight = markWidth * logoMark.getHeight() / logoMark.getWidth();
            logoMark.draw(X(108f), Y(62f) - markHeight / 2f, markWidth, markHeight, 0xFFFFFFFF);
        }
        font(Face.SEMIBOLD, 12f).draw("AVIRA", X(142f), Y(62f), Theme.WHITE, 0.45f, Align.LEFT);
        font(Face.REGULAR, 7.5f).draw(AviraClient.getInstance.getVersion, X(CONTENT_X), Y(62f), Theme.MUTED, 0.04f, Align.LEFT);

        drawProfileButton(mouseX, mouseY);

        float close = anim("close", over(mouseX, mouseY, 834f, 52f, 22f, 20f));
        if (close > 0.01f) {
            RenderUtil.roundedRect(X(834f), Y(52f), 22f * u, 20f * u, 4f * u, RenderUtil.withAlpha(0xFF5C7A, 0.25f * close));
        }
        Icons.draw(Icons.CLOSE, X(845f), Y(62f), 13f * u, RenderUtil.lerpColor(Theme.MUTED, 0xFFFF7A93, close));
    }

    private void drawProfileButton(int mouseX, int mouseY) {
        float hover = anim("profile", profileOpen || over(mouseX, mouseY, PROFILE_X, PROFILE_Y, PROFILE_W, PROFILE_H));
        float x = X(PROFILE_X), y = Y(PROFILE_Y), w = PROFILE_W * u, h = PROFILE_H * u;
        RenderUtil.roundedRect(x, y, w, h, 6f * u, RenderUtil.lerpColor(Skin.control(), Skin.pick(Theme.deep(0x99), Theme.accent(0x26)), hover));
        RenderUtil.roundedOutline(x, y, w, h, 6f * u, px(), RenderUtil.lerpColor(Theme.BORDER, Theme.accent(0x80), hover));
        Icons.draw(Icons.PROFILES, x + 11f * u, y + h / 2f, 11f * u, Theme.ACCENT_SOFT);
        AviraFont name = font(Face.REGULAR, 7.5f);
        String active = ProfileManager.get().active();
        float room = w - 38f * u;
        while (active.length() > 1 && name.getWidth(active, 0.02f) > room) {
            active = active.substring(0, active.length() - 1);
        }
        name.draw(active, x + 21f * u, y + h / 2f, Theme.WHITE, 0.02f, Align.LEFT);
        Icons.draw(Icons.EXPAND, x + w - 10f * u, y + h / 2f, 12f * u, Theme.MUTED);
    }

    private List<ProfileManager.Profile> menuProfiles() {
        List<ProfileManager.Profile> all = ProfileManager.get().list();
        return all.size() > PROFILE_ROWS ? all.subList(0, PROFILE_ROWS) : all;
    }

    private float profileMenuHeight() {
        return (menuProfiles().size() + 1) * PROFILE_ROW + 11f;
    }

    private void drawProfileMenu(int mouseX, int mouseY) {
        if (!profileOpen) {
            return;
        }
        float top = PROFILE_Y + PROFILE_H + 4f;
        Skin.popupShadow(X(PROFILE_X), Y(top), PROFILE_W * u, profileMenuHeight() * u, u);
        RenderUtil.roundedRect(X(PROFILE_X), Y(top), PROFILE_W * u, profileMenuHeight() * u, 6f * u, Skin.popup());
        RenderUtil.roundedOutline(X(PROFILE_X), Y(top), PROFILE_W * u, profileMenuHeight() * u, 6f * u, px(), Skin.popupBorder());
        String active = ProfileManager.get().active();
        List<ProfileManager.Profile> list = menuProfiles();
        AviraFont row = font(Face.REGULAR, 7.5f);
        for (int i = 0; i < list.size(); i++) {
            String name = list.get(i).getName();
            float rowY = top + 3f + i * PROFILE_ROW;
            boolean on = name.equals(active);
            float rowHover = anim("profile." + name, over(mouseX, mouseY, PROFILE_X + 3f, rowY, PROFILE_W - 6f, PROFILE_ROW));
            if (rowHover > 0.01f || on) {
                RenderUtil.roundedRect(X(PROFILE_X + 3f), Y(rowY), (PROFILE_W - 6f) * u, PROFILE_ROW * u, 4f * u,
                        on ? Theme.accent(0x40) : RenderUtil.withAlpha(0xFFFFFF, 0.06f * rowHover));
            }
            if (on) {
                RenderUtil.circle(X(PROFILE_X + 12f), Y(rowY + PROFILE_ROW / 2f), 2.5f * u, Theme.ACCENT);
            }
            row.draw(name, X(PROFILE_X + 20f), Y(rowY + PROFILE_ROW / 2f), on ? Theme.ACCENT_SOFT : Theme.TEXT, 0.02f, Align.LEFT);
        }
        float lineY = top + 5f + list.size() * PROFILE_ROW;
        RenderUtil.rect(X(PROFILE_X + 8f), Y(lineY), X(PROFILE_X + PROFILE_W - 8f), Y(lineY) + px(), Skin.separator());
        float manageY = lineY + 3f;
        float manage = anim("profile.manage", over(mouseX, mouseY, PROFILE_X + 3f, manageY, PROFILE_W - 6f, PROFILE_ROW));
        if (manage > 0.01f) {
            RenderUtil.roundedRect(X(PROFILE_X + 3f), Y(manageY), (PROFILE_W - 6f) * u, PROFILE_ROW * u, 4f * u, RenderUtil.withAlpha(0xFFFFFF, 0.06f * manage));
        }
        row.draw("Manage profiles...", X(PROFILE_X + 20f), Y(manageY + PROFILE_ROW / 2f), RenderUtil.lerpColor(Theme.MUTED, Theme.WHITE, manage), 0.02f, Align.LEFT);
    }

    private boolean clickProfileMenu(int mouseX, int mouseY) {
        if (profileOpen) {
            profileOpen = false;
            float top = PROFILE_Y + PROFILE_H + 4f;
            List<ProfileManager.Profile> list = menuProfiles();
            for (int i = 0; i < list.size(); i++) {
                if (over(mouseX, mouseY, PROFILE_X + 3f, top + 3f + i * PROFILE_ROW, PROFILE_W - 6f, PROFILE_ROW)) {
                    ProfileManager.get().load(list.get(i).getName());
                    return true;
                }
            }
            float manageY = top + 8f + list.size() * PROFILE_ROW;
            if (over(mouseX, mouseY, PROFILE_X + 3f, manageY, PROFILE_W - 6f, PROFILE_ROW)) {
                mc.displayGuiScreen(new ProfilesScreen(this));
            }
            return true;
        }
        if (over(mouseX, mouseY, PROFILE_X, PROFILE_Y, PROFILE_W, PROFILE_H)) {
            profileOpen = true;
            sortOpen = false;
            return true;
        }
        return false;
    }

    private void drawSidebar(int mouseX, int mouseY) {
        RenderUtil.rect(X(SIDEBAR_RIGHT), Y(86f), X(SIDEBAR_RIGHT) + px(), Y(490f), Skin.separator());
        navItem(mouseX, mouseY, "home", Icons.HOME, "Modules", 98f, page == Page.MODULES, false);
        navItem(mouseX, mouseY, "cosmetics", Icons.COSMETICS, "Cosmetics", 134f, page == Page.COSMETICS, false);
        navItem(mouseX, mouseY, "friends", Icons.FRIENDS, "Friends", 170f, false, true);
        navItem(mouseX, mouseY, "chat", Icons.CHAT, "Chat", 206f, false, true);
        navItem(mouseX, mouseY, "party", Icons.PARTY, "Party", 242f, false, true);

        RenderUtil.gradientH(X(104f), Y(440f), X(256f), Y(440f) + px(), 0x26FFFFFF, 0x00FFFFFF);
        footerItem(mouseX, mouseY, "settings", Icons.MENU_SETTINGS, "Settings", 448f, page == Page.SETTINGS);
        footerItem(mouseX, mouseY, "edithud", Icons.EDIT_HUD, "Edit HUD", 474f, false);
    }

    private void navItem(int mouseX, int mouseY, String key, ImageTexture icon, String label, float top, boolean active, boolean soon) {
        float hover = anim("nav." + key, over(mouseX, mouseY, 100f, top, 162f, 32f));
        float x = X(100f), y = Y(top), w = 162f * u, h = 32f * u;
        if (active) {
            RenderUtil.roundedRectGradient(x, y, w, h, Skin.radius(6f, 8f) * u, Skin.navActiveLeft(), Skin.navActiveRight(), Skin.navActiveRight(), Skin.navActiveLeft());
            if (Skin.glows()) {
                RenderUtil.roundedRect(x, y + h * 0.25f, 3f * u, h * 0.5f, 1.5f * u, Theme.ACCENT);
            }
        } else if (hover > 0.01f) {
            RenderUtil.roundedRect(x, y, w, h, Skin.radius(6f, 8f) * u, Skin.hoverWash(hover));
        }
        int color = active ? Theme.WHITE : RenderUtil.lerpColor(Theme.TEXT, Theme.WHITE, hover);
        Icons.draw(icon, x + 22f * u, y + h / 2f, 15f * u, active ? Theme.ACCENT : RenderUtil.lerpColor(Theme.MUTED, Theme.ACCENT_SOFT, hover));
        font(Face.REGULAR, 9.5f).draw(label, x + 40f * u, y + h / 2f, color, 0f, Align.LEFT);
        if (soon) {
            AviraFont chip = font(Face.SEMIBOLD, 5f);
            float chipWidth = chip.getWidth("SOON", 0.12f) + 8f * u;
            float chipX = x + w - chipWidth - 8f * u;
            RenderUtil.roundedRect(chipX, y + h / 2f - 5f * u, chipWidth, 10f * u, 5f * u, 0x1AFFFFFF);
            chip.draw("SOON", chipX + chipWidth / 2f, y + h / 2f, Theme.FAINT, 0.12f, Align.CENTER);
        }
    }

    private void footerItem(int mouseX, int mouseY, String key, ImageTexture icon, String label, float top, boolean active) {
        float hover = anim("nav." + key, over(mouseX, mouseY, 100f, top, 162f, 24f));
        float x = X(100f), y = Y(top), h = 24f * u;
        if (active) {
            RenderUtil.roundedRectGradient(x, y, 162f * u, h, Skin.radius(6f, 8f) * u, Skin.navActiveLeft(), Skin.navActiveRight(), Skin.navActiveRight(), Skin.navActiveLeft());
            if (Skin.glows()) {
                RenderUtil.roundedRect(x, y + h * 0.25f, 3f * u, h * 0.5f, 1.5f * u, Theme.ACCENT);
            }
        } else if (hover > 0.01f) {
            RenderUtil.roundedRect(x, y, 162f * u, h, Skin.radius(6f, 8f) * u, Skin.hoverWash(hover));
        }
        Icons.draw(icon, x + 22f * u, y + h / 2f, 13f * u, active ? Theme.ACCENT : RenderUtil.lerpColor(Theme.MUTED, Theme.ACCENT_SOFT, hover));
        font(Face.REGULAR, 8.5f).draw(label, x + 40f * u, y + h / 2f, active ? Theme.WHITE : RenderUtil.lerpColor(Theme.TEXT, Theme.WHITE, hover), 0f, Align.LEFT);
    }

    private void pageTitle(String title, String subtitle) {
        font(Face.SEMIBOLD, 15f).draw(title, X(CONTENT_X), Y(106f), Theme.WHITE, 0f, Align.LEFT);
        font(Face.REGULAR, 7.5f).draw(subtitle, X(CONTENT_X), Y(121f), Theme.MUTED, 0f, Align.LEFT);
    }

    private void drawModules(int mouseX, int mouseY) {
        pageTitle("Modules", "Customize your Minecraft experience with powerful client-side modules.");

        float[] tabs = tabLayout();
        float searchW = tabs[0] - 6f - CONTENT_X;
        float focus = anim("search", searchFocused || over(mouseX, mouseY, CONTENT_X, TOOLBAR_Y, searchW, TOOLBAR_H));
        RenderUtil.roundedRect(X(CONTENT_X), Y(TOOLBAR_Y), searchW * u, TOOLBAR_H * u, 6f * u, Skin.control());
        RenderUtil.roundedOutline(X(CONTENT_X), Y(TOOLBAR_Y), searchW * u, TOOLBAR_H * u, 6f * u, px(),
                searchFocused ? Theme.accent(0x99) : RenderUtil.lerpColor(Theme.BORDER, 0x40FFFFFF, focus));
        Icons.draw(Icons.SEARCH, X(CONTENT_X + 14f), Y(145f), 12f * u, searchFocused ? Theme.ACCENT_SOFT : Theme.MUTED);
        AviraFont input = font(Face.REGULAR, 8f);
        RenderUtil.scissor(X(CONTENT_X + 26f), Y(TOOLBAR_Y), (searchW - 32f) * u, TOOLBAR_H * u);
        if (query.isEmpty() && !searchFocused) {
            input.draw("Search...", X(CONTENT_X + 28f), Y(145f), Theme.FAINT, 0f, Align.LEFT);
        } else {
            float end = input.draw(query, X(CONTENT_X + 28f), Y(145f), Theme.WHITE, 0f, Align.LEFT);
            if (searchFocused && System.currentTimeMillis() / 500L % 2L == 0L) {
                RenderUtil.rect(end + 1f * u, Y(140f), end + 1f * u + px(), Y(150f), Theme.ACCENT_SOFT);
            }
        }
        RenderUtil.endScissor();
        drawTabs(mouseX, mouseY, tabs);

        drawViewToggle(mouseX, mouseY);
        List<Module> modules = visibleModules();
        boolean list = listView();
        int columns = list ? 2 : 3;
        float cellH = list ? ROW_H : CARD_H, gap = list ? ROW_GAP : CARD_GAP;
        int rows = (modules.size() + columns - 1) / columns;
        float maxScroll = updateScroll(rows * (cellH + gap) - gap, GRID_BOTTOM - GRID_TOP);

        RenderUtil.scissor(X(CONTENT_X - 8f), Y(GRID_TOP - 4f), (CONTENT_RIGHT - CONTENT_X + 16f) * u, (GRID_BOTTOM - GRID_TOP + 4f) * u);
        boolean gridHover = over(mouseX, mouseY, CONTENT_X, GRID_TOP, CONTENT_RIGHT - CONTENT_X, GRID_BOTTOM - GRID_TOP) && !sortOpen && !profileOpen;
        for (int i = 0; i < modules.size(); i++) {
            float[] cell = cell(i);
            if (cell[1] + cellH >= GRID_TOP - 4f && cell[1] <= GRID_BOTTOM) {
                if (list) {
                    drawModuleRow(modules.get(i), cell[0], cell[1], mouseX, mouseY, gridHover);
                } else {
                    drawModuleCard(modules.get(i), cell[0], cell[1], mouseX, mouseY, gridHover);
                }
            }
        }
        RenderUtil.endScissor();

        if (modules.isEmpty()) {
            String where = category == null ? "" : " in " + category.getDisplayName();
            font(Face.REGULAR, 8.5f).draw("No modules match \"" + query + "\"" + where, X((CONTENT_X + CONTENT_RIGHT) / 2f), Y(240f),
                    Theme.MUTED, 0f, Align.CENTER);
        }
        drawScrollbar(GRID_TOP, GRID_BOTTOM, maxScroll);
        drawSort(mouseX, mouseY);
    }

    private void drawModuleCard(Module module, float refX, float refY, int mouseX, int mouseY, boolean gridHover) {
        String key = module.getName();
        float hover = anim("card." + key, gridHover && over(mouseX, mouseY, refX, refY, CARD_W, CARD_H));
        float on = anim("on." + key, module.isEnabled());
        float x = X(refX), y = Y(refY), w = CARD_W * u, h = CARD_H * u;

        if (on > 0.01f && Skin.glows()) {
            RenderUtil.glow(x + w / 2f, y + h / 2f, w * 0.75f, RenderUtil.withAlpha(Theme.ACCENT, 0.12f * on));
        }
        float radius = Skin.radius(7f, 10f) * u;
        int top = Skin.card(hover);
        RenderUtil.roundedRectGradient(x, y, w, h, radius, top, top, Skin.cardBottom(hover), Skin.cardBottom(hover));
        RenderUtil.roundedOutline(x, y, w, h, radius, RenderUtil.snap(0.6f * u + 0.4f * u * on), Skin.cardBorder(hover, on));

        RenderUtil.roundedRect(x + 6f * u, y + 6f * u, w - 12f * u, 80f * u, Skin.radius(5f, 7f) * u, Skin.well());
        module.renderPreview(x + w / 2f, y + 46f * u, w - 40f * u, 58f * u);

        float heart = anim("heart." + key, gridHover && over(mouseX, mouseY, refX + CARD_W - 24f, refY + 6f, 18f, 18f));
        if (module.isFavorite()) {
            Icons.draw(Icons.HEART_FILLED, x + w - 15f * u, y + 15f * u, 13f * u, Theme.ACCENT);
        } else {
            Icons.draw(Icons.HEART, x + w - 15f * u, y + 15f * u, 13f * u, RenderUtil.lerpColor(Theme.MUTED, Theme.ACCENT_SOFT, heart));
        }

        font(Face.SEMIBOLD, 9f).draw(module.getName(), x + 12f * u, y + 100f * u, Theme.WHITE, 0f, Align.LEFT);
        AviraFont desc = font(Face.REGULAR, 6.8f);
        List<String> lines = wrap(module.getDescription(), desc, w - 24f * u - 34f * u);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            desc.draw(lines.get(i), x + 12f * u, y + (113f + i * 9f) * u, Theme.MUTED, 0f, Align.LEFT);
        }

        Widgets.toggle(x + w - 36f * u, y + h - 25f * u, 24f * u, 13f * u, on);
        if (module.getToggleKey() != null && module.getToggleKey().isBound()) {
            chip(module.getToggleKey().display().toUpperCase(Locale.ROOT), refX + 12f, refY + 12f, Theme.ACCENT_SOFT);
        }
        if (!module.getSettings().isEmpty() || module instanceof HudModule) {
            float options = anim("options." + key, gridHover && over(mouseX, mouseY, refX + CARD_W - 58f, refY + CARD_H - 27f, 17f, 17f));
            RenderUtil.roundedRect(x + w - 58f * u, y + h - 27f * u, 17f * u, 17f * u, 4f * u, Skin.iconButton(options));
            Icons.draw(Icons.OPTIONS, x + w - 49.5f * u, y + h - 18.5f * u, 11f * u, RenderUtil.lerpColor(Theme.MUTED, Theme.WHITE, options));
        }
    }

    private boolean listView() {
        return ClientSettings.get().moduleView.is("List");
    }

    private float[] cell(int index) {
        if (listView()) {
            return new float[] { CONTENT_X + (index % 2) * (ROW_W + ROW_GAP), GRID_TOP + (index / 2) * (ROW_H + ROW_GAP) - scroll, ROW_W, ROW_H };
        }
        return new float[] { CONTENT_X + (index % 3) * (CARD_W + CARD_GAP), GRID_TOP + (index / 3) * (CARD_H + CARD_GAP) - scroll, CARD_W, CARD_H };
    }

    private void drawViewToggle(int mouseX, int mouseY) {
        float hover = anim("view", !sortOpen && over(mouseX, mouseY, VIEW_X, TOOLBAR_Y, 22f, TOOLBAR_H));
        RenderUtil.roundedRect(X(VIEW_X), Y(TOOLBAR_Y), 22f * u, TOOLBAR_H * u, 6f * u, Skin.control());
        RenderUtil.roundedOutline(X(VIEW_X), Y(TOOLBAR_Y), 22f * u, TOOLBAR_H * u, 6f * u, px(), RenderUtil.lerpColor(Theme.BORDER, Theme.accent(0x66), hover));
        int color = RenderUtil.lerpColor(Theme.MUTED, Theme.WHITE, hover);
        float cx = X(VIEW_X + 11f), cy = Y(TOOLBAR_Y + TOOLBAR_H / 2f);
        if (listView()) {
            for (int i = 0; i < 2; i++) {
                for (int j = 0; j < 2; j++) {
                    float sx = cx + (i == 0 ? -5f : 0.8f) * u, sy = cy + (j == 0 ? -5f : 0.8f) * u;
                    RenderUtil.roundedRect(sx, sy, 4.2f * u, 4.2f * u, 1f * u, color);
                }
            }
        } else {
            for (int k = -1; k <= 1; k++) {
                RenderUtil.roundedRect(cx - 5.5f * u, cy + (k * 3.6f - 0.75f) * u, 11f * u, 1.5f * u, 0.75f * u, color);
            }
        }
    }

    private void drawModuleRow(Module module, float refX, float refY, int mouseX, int mouseY, boolean gridHover) {
        String key = module.getName();
        float hover = anim("card." + key, gridHover && over(mouseX, mouseY, refX, refY, ROW_W, ROW_H));
        float on = anim("on." + key, module.isEnabled());
        float x = X(refX), y = Y(refY), w = ROW_W * u, h = ROW_H * u;
        RenderUtil.roundedRect(x, y, w, h, Skin.radius(6f, 8f) * u, Skin.listRow(hover));
        RenderUtil.roundedOutline(x, y, w, h, Skin.radius(6f, 8f) * u, px(), Skin.pick(RenderUtil.lerpColor(RenderUtil.lerpColor(0x1FFFFFFF, 0x40FFFFFF, hover), Theme.accent(0xB3), on), Skin.cardBorder(hover, on)));
        if (on > 0.01f) {
            RenderUtil.roundedRect(x + 4f * u, y + 8f * u, 2.5f * u, h - 16f * u, 1.25f * u, RenderUtil.withAlpha(Theme.ACCENT & 0xFFFFFF, on));
        }
        float textLeft = refX + 12f;
        float rightControls = refX + ROW_W - 82f;
        AviraFont name = font(Face.SEMIBOLD, 8f);
        float nameEnd = name.draw(module.getName(), X(textLeft), Y(refY + 11f), Theme.WHITE, 0f, Align.LEFT);
        if (module.getToggleKey() != null && module.getToggleKey().isBound()) {
            String bind = module.getToggleKey().display().toUpperCase(Locale.ROOT);
            font(Face.SEMIBOLD, 5.5f).draw(bind, nameEnd + 5f * u, Y(refY + 11.5f), Theme.ACCENT_SOFT, 0.1f, Align.LEFT);
        }
        AviraFont desc = font(Face.REGULAR, 6.2f);
        String text = module.getDescription();
        float room = (rightControls - textLeft - 6f) * u;
        if (desc.getWidth(text, 0f) > room) {
            while (text.length() > 1 && desc.getWidth(text + "...", 0f) > room) {
                text = text.substring(0, text.length() - 1);
            }
            text = text.trim() + "...";
        }
        desc.draw(text, X(textLeft), Y(refY + 21.5f), Theme.MUTED, 0f, Align.LEFT);

        float heart = anim("heart." + key, gridHover && over(mouseX, mouseY, refX + ROW_W - 80f, refY + 6f, 18f, 18f));
        if (module.isFavorite()) {
            Icons.draw(Icons.HEART_FILLED, X(refX + ROW_W - 71f), Y(refY + 15f), 11f * u, Theme.ACCENT);
        } else {
            Icons.draw(Icons.HEART, X(refX + ROW_W - 71f), Y(refY + 15f), 11f * u, RenderUtil.lerpColor(Theme.FAINT, Theme.ACCENT_SOFT, heart));
        }
        if (!module.getSettings().isEmpty() || module instanceof HudModule) {
            float options = anim("options." + key, gridHover && over(mouseX, mouseY, refX + ROW_W - 58f, refY + 6.5f, 17f, 17f));
            RenderUtil.roundedRect(X(refX + ROW_W - 58f), Y(refY + 6.5f), 17f * u, 17f * u, 4f * u, RenderUtil.lerpColor(0x14FFFFFF, Theme.accent(0x4D), options));
            Icons.draw(Icons.OPTIONS, X(refX + ROW_W - 49.5f), Y(refY + 15f), 10f * u, RenderUtil.lerpColor(Theme.MUTED, Theme.WHITE, options));
        }
        Widgets.toggle(X(refX + ROW_W - 34f), Y(refY + 8.5f), 24f * u, 13f * u, on);
    }

    private float[] tabLayout() {
        AviraFont label = font(Face.SEMIBOLD, 7f);
        float[] layout = new float[1 + TABS.length * 2];
        float total = 0f;
        for (int i = 0; i < TABS.length; i++) {
            layout[2 + i * 2] = label.getWidth(tabName(i), 0.02f) / u + 14f;
            total += layout[2 + i * 2];
        }
        float left = VIEW_X - 6f - total - 4f;
        layout[0] = left;
        float x = left + 2f;
        for (int i = 0; i < TABS.length; i++) {
            layout[1 + i * 2] = x;
            x += layout[2 + i * 2];
        }
        return layout;
    }

    private static String tabName(int index) {
        return TABS[index] == null ? "All" : TABS[index].getDisplayName();
    }

    private void drawTabs(int mouseX, int mouseY, float[] layout) {
        float left = layout[0];
        float width = VIEW_X - 6f - left;
        RenderUtil.roundedRect(X(left), Y(TOOLBAR_Y), width * u, TOOLBAR_H * u, 6f * u, Skin.control());
        RenderUtil.roundedOutline(X(left), Y(TOOLBAR_Y), width * u, TOOLBAR_H * u, 6f * u, px(), Theme.BORDER);
        int active = 0;
        for (int i = 0; i < TABS.length; i++) {
            if (TABS[i] == category) {
                active = i;
            }
        }
        float pillX = anim2("tab.x", layout[1 + active * 2]);
        float pillW = anim2("tab.w", layout[2 + active * 2]);
        RenderUtil.roundedRect(X(pillX), Y(TOOLBAR_Y + 2f), pillW * u, (TOOLBAR_H - 4f) * u, 4.5f * u, Skin.tabPill());
        AviraFont label = font(Face.SEMIBOLD, 7f);
        for (int i = 0; i < TABS.length; i++) {
            float tabX = layout[1 + i * 2], tabW = layout[2 + i * 2];
            float hover = anim("tab." + i, !sortOpen && over(mouseX, mouseY, tabX, TOOLBAR_Y, tabW, TOOLBAR_H));
            int color = i == active ? Theme.WHITE : RenderUtil.lerpColor(Theme.MUTED, Theme.WHITE, hover);
            label.draw(tabName(i), X(tabX + tabW / 2f), Y(TOOLBAR_Y + TOOLBAR_H / 2f), color, 0.02f, Align.CENTER);
        }
    }

    private void drawSort(int mouseX, int mouseY) {
        float hover = anim("sort", sortOpen || over(mouseX, mouseY, 756f, 134f, 94f, 22f));
        RenderUtil.roundedRect(X(756f), Y(134f), 94f * u, 22f * u, 6f * u, Skin.control());
        RenderUtil.roundedOutline(X(756f), Y(134f), 94f * u, 22f * u, 6f * u, px(), RenderUtil.lerpColor(Theme.BORDER, Theme.accent(0x66), hover));
        font(Face.REGULAR, 8f).draw(SORTS[sort], X(768f), Y(145f), Theme.WHITE, 0.02f, Align.LEFT);
        Icons.draw(Icons.EXPAND, X(838f), Y(145f), 13f * u, Theme.MUTED);
        if (!sortOpen) {
            return;
        }
        float listY = 160f;
        Skin.popupShadow(X(756f), Y(listY), 94f * u, (SORTS.length * 20f + 6f) * u, u);
        RenderUtil.roundedRect(X(756f), Y(listY), 94f * u, (SORTS.length * 20f + 6f) * u, 6f * u, Skin.popup());
        RenderUtil.roundedOutline(X(756f), Y(listY), 94f * u, (SORTS.length * 20f + 6f) * u, 6f * u, px(), Skin.popupBorder());
        for (int i = 0; i < SORTS.length; i++) {
            float rowY = listY + 3f + i * 20f;
            float rowHover = anim("sort." + i, over(mouseX, mouseY, 759f, rowY, 88f, 20f));
            if (rowHover > 0.01f || i == sort) {
                RenderUtil.roundedRect(X(759f), Y(rowY), 88f * u, 20f * u, 4f * u,
                        i == sort ? Theme.accent(0x40) : RenderUtil.withAlpha(0xFFFFFF, 0.06f * rowHover));
            }
            font(Face.REGULAR, 8f).draw(SORTS[i], X(768f), Y(rowY + 10f), i == sort ? Theme.ACCENT_SOFT : Theme.TEXT, 0.02f, Align.LEFT);
        }
    }

    private void drawOptions(int mouseX, int mouseY) {
        Module module = selected;
        float back = anim("back", over(mouseX, mouseY, CONTENT_X - 4f, 94f, 24f, 24f));
        RenderUtil.roundedRect(X(CONTENT_X - 4f), Y(94f), 24f * u, 24f * u, 6f * u, RenderUtil.lerpColor(0x14FFFFFF, Theme.accent(0x4D), back));
        Icons.draw(Icons.BACK, X(CONTENT_X + 8f), Y(106f), 13f * u, Theme.WHITE);
        font(Face.SEMIBOLD, 15f).draw(module.getName(), X(CONTENT_X + 30f), Y(106f), Theme.WHITE, 0f, Align.LEFT);
        font(Face.REGULAR, 7.5f).draw(module.getDescription(), X(CONTENT_X + 30f), Y(121f), Theme.MUTED, 0f, Align.LEFT);

        float previewW = CONTENT_RIGHT - PREVIEW_X, previewH = 170f;
        Widgets.glass(X(PREVIEW_X), Y(OPTIONS_TOP), previewW * u, previewH * u, 8f * u, 1f);
        font(Face.SEMIBOLD, 6f).draw("PREVIEW", X(PREVIEW_X + 12f), Y(OPTIONS_TOP + 13f), Theme.FAINT, 0.16f, Align.LEFT);
        module.renderPreview(X(PREVIEW_X + previewW / 2f), Y(OPTIONS_TOP + previewH / 2f + 6f), (previewW - 30f) * u, (previewH - 50f) * u);

        float maxScroll = updateScroll(optionRows(mouseX, mouseY, false, true), GRID_BOTTOM - OPTIONS_TOP);
        RenderUtil.scissor(X(CONTENT_X - 4f), Y(OPTIONS_TOP), (OPTIONS_RIGHT - CONTENT_X + 8f) * u, (GRID_BOTTOM - OPTIONS_TOP) * u);
        optionRows(mouseX, mouseY, false, false);
        RenderUtil.endScissor();
        drawScrollbarAt(OPTIONS_RIGHT + 4f, OPTIONS_TOP, GRID_BOTTOM, maxScroll);
    }

    private float optionRows(int mouseX, int mouseY, boolean click, boolean measure) {
        Module module = selected;
        float y = OPTIONS_TOP - scroll;
        float start = y;
        y = switchRow(mouseX, mouseY, click, measure, y, "Enabled", "Turn " + module.getName() + " on or off.", module.isEnabled(), "enabled");
        if (click && clicked) {
            module.toggle();
            return 0f;
        }
        for (Setting setting : module.getSettings()) {
            if (!setting.isVisible()) {
                continue;
            }
            if (setting instanceof BooleanSetting) {
                BooleanSetting bool = (BooleanSetting) setting;
                y = switchRow(mouseX, mouseY, click, measure, y, bool.getName(), null, bool.get(), "set." + bool.getName());
                if (click && clicked) {
                    bool.toggle();
                    return 0f;
                }
            } else if (setting instanceof ModeSetting) {
                y = modeRow(mouseX, mouseY, click, measure, y, (ModeSetting) setting);
            } else if (setting instanceof NumberSetting) {
                y = sliderRow(mouseX, mouseY, click, measure, y, (NumberSetting) setting);
            } else if (setting instanceof ColorSetting) {
                y = colorRow(mouseX, mouseY, click, measure, y, (ColorSetting) setting);
            } else if (setting instanceof KeySetting) {
                y = keyRow(mouseX, mouseY, click, measure, y, (KeySetting) setting);
            } else if (setting instanceof TextSetting) {
                y = textRow(mouseX, mouseY, click, measure, y, (TextSetting) setting);
            }
            if (click && clicked) {
                return 0f;
            }
        }
        if (module instanceof HudModule) {
            y = buttonRow(mouseX, mouseY, click, measure, y, "Reset position and size", "Moves it back to where it started.", "Reset");
            if (click && clicked) {
                ((HudModule) module).resetLayout();
                return 0f;
            }
        }
        return y - start - 6f;
    }

    private boolean clicked;

    private float rowBackground(int mouseX, int mouseY, float top, float height, String key, boolean measure) {
        if (!measure) {
            boolean inView = over(mouseX, mouseY, CONTENT_X, OPTIONS_TOP, OPTIONS_RIGHT - CONTENT_X, GRID_BOTTOM - OPTIONS_TOP);
            float hover = anim("row." + key, inView && over(mouseX, mouseY, CONTENT_X, top, OPTIONS_RIGHT - CONTENT_X, height));
            RenderUtil.roundedRect(X(CONTENT_X), Y(top), (OPTIONS_RIGHT - CONTENT_X) * u, height * u, Skin.radius(6f, 8f) * u, Skin.row(hover));
            RenderUtil.roundedOutline(X(CONTENT_X), Y(top), (OPTIONS_RIGHT - CONTENT_X) * u, height * u, Skin.radius(6f, 8f) * u, px(), Theme.BORDER);
        }
        return top + height + 6f;
    }

    private void rowLabel(String label, String hint, float top, float height) {
        if (hint == null) {
            font(Face.REGULAR, 8.5f).draw(label, X(CONTENT_X + 12f), Y(top + height / 2f), Theme.WHITE, 0f, Align.LEFT);
        } else {
            font(Face.REGULAR, 8.5f).draw(label, X(CONTENT_X + 12f), Y(top + 12.5f), Theme.WHITE, 0f, Align.LEFT);
            font(Face.REGULAR, 6.5f).draw(hint, X(CONTENT_X + 12f), Y(top + 23.5f), Theme.MUTED, 0f, Align.LEFT);
        }
    }

    private boolean clickInView(int mouseX, int mouseY) {
        return over(mouseX, mouseY, CONTENT_X, OPTIONS_TOP, OPTIONS_RIGHT - CONTENT_X, GRID_BOTTOM - OPTIONS_TOP);
    }

    private float switchRow(int mouseX, int mouseY, boolean click, boolean measure, float top, String label, String hint, boolean on, String key) {
        float height = hint == null ? 28f : 34f;
        if (click) {
            clicked = clickInView(mouseX, mouseY) && over(mouseX, mouseY, CONTENT_X, top, OPTIONS_RIGHT - CONTENT_X, height);
            return top + height + 6f;
        }
        float next = rowBackground(mouseX, mouseY, top, height, key, measure);
        if (!measure) {
            rowLabel(label, hint, top, height);
            Widgets.toggle(X(OPTIONS_RIGHT - 36f), Y(top + height / 2f - 6.5f), 24f * u, 13f * u, anim("toggle." + key, on));
        }
        return next;
    }

    private float buttonRow(int mouseX, int mouseY, boolean click, boolean measure, float top, String label, String hint, String button) {
        float height = 34f;
        float bx = OPTIONS_RIGHT - 60f;
        if (click) {
            clicked = clickInView(mouseX, mouseY) && over(mouseX, mouseY, bx, top + 8f, 50f, 18f);
            return top + height + 6f;
        }
        float next = rowBackground(mouseX, mouseY, top, height, "button." + label, measure);
        if (!measure) {
            rowLabel(label, hint, top, height);
            float hover = anim("btn." + label, over(mouseX, mouseY, bx, top + 8f, 50f, 18f));
            RenderUtil.roundedRect(X(bx), Y(top + 8f), 50f * u, 18f * u, 5f * u, Skin.quiet(hover));
            font(Face.SEMIBOLD, 7f).draw(button, X(bx + 25f), Y(top + 17f), Theme.WHITE, 0.04f, Align.CENTER);
        }
        return next;
    }

    private float modeRow(int mouseX, int mouseY, boolean click, boolean measure, float top, ModeSetting mode) {
        float height = 28f;
        List<String> modes = mode.getModes();
        float segment = modes.size() > 2 ? 52f : 62f;
        float left = OPTIONS_RIGHT - 10f - segment * modes.size();
        if (click) {
            clicked = false;
            for (int i = 0; i < modes.size(); i++) {
                if (clickInView(mouseX, mouseY) && over(mouseX, mouseY, left + i * segment, top + 5f, segment, 18f)) {
                    mode.setIndex(i);
                    clicked = true;
                }
            }
            return top + height + 6f;
        }
        float next = rowBackground(mouseX, mouseY, top, height, "mode." + mode.getName(), measure);
        if (!measure) {
            rowLabel(mode.getName(), null, top, height);
            RenderUtil.roundedRect(X(left), Y(top + 5f), segment * modes.size() * u, 18f * u, 5f * u, Skin.control());
            float knob = anim2("mode." + mode.getName(), mode.getIndex());
            RenderUtil.roundedRect(X(left + knob * segment + 1f), Y(top + 6f), (segment - 2f) * u, 16f * u, 4f * u, Skin.tabPill());
            for (int i = 0; i < modes.size(); i++) {
                int color = i == mode.getIndex() ? Theme.WHITE : Theme.MUTED;
                font(Face.REGULAR, 7f).draw(modes.get(i), X(left + i * segment + segment / 2f), Y(top + 14f), color, 0.02f, Align.CENTER);
            }
        }
        return next;
    }

    private float sliderRow(int mouseX, int mouseY, boolean click, boolean measure, float top, NumberSetting number) {
        float height = 28f;
        float trackX = OPTIONS_RIGHT - 178f, trackW = 110f;
        if (click) {
            clicked = clickInView(mouseX, mouseY) && over(mouseX, mouseY, trackX - 4f, top + 6f, trackW + 8f, 16f);
            if (clicked) {
                draggingSlider = number;
                sliderLeft = X(trackX);
                sliderWidth = trackW * u;
                number.setProgress((mouseX - sliderLeft) / sliderWidth);
            }
            return top + height + 6f;
        }
        float next = rowBackground(mouseX, mouseY, top, height, "slider." + number.getName(), measure);
        if (!measure) {
            rowLabel(number.getName(), null, top, height);
            float middle = Y(top + height / 2f);
            RenderUtil.roundedRect(X(trackX), middle - 1.5f * u, trackW * u, 3f * u, 1.5f * u, 0x33FFFFFF);
            float filled = trackW * u * number.getProgress();
            RenderUtil.roundedRect(X(trackX), middle - 1.5f * u, filled, 3f * u, 1.5f * u, Theme.ACCENT);
            RenderUtil.circle(X(trackX) + filled, middle, 5f * u, 0xFFFFFFFF);
            font(Face.SEMIBOLD, 7.5f).draw(number.display(), X(OPTIONS_RIGHT - 12f), middle, Theme.ACCENT_SOFT, 0.02f, Align.RIGHT);
        }
        return next;
    }

    private float keyRow(int mouseX, int mouseY, boolean click, boolean measure, float top, KeySetting key) {
        float height = 34f;
        float bw = 78f, bx = OPTIONS_RIGHT - 10f - bw;
        boolean listening = listeningKey == key;
        if (click) {
            clicked = clickInView(mouseX, mouseY) && over(mouseX, mouseY, bx, top + 8f, bw, 18f);
            if (clicked) {
                listeningKey = listening ? null : key;
            }
            return top + height + 6f;
        }
        float next = rowBackground(mouseX, mouseY, top, height, "key." + key.getName(), measure);
        if (!measure) {
            String hint = key.getName().equals("Toggle key") ? "Turns this module on or off in game." : "Press it in game to use this.";
            rowLabel(key.getName(), listening ? "Press a key or a side mouse button. Backspace clears, Esc cancels." : hint, top, height);
            float hover = anim("keybtn." + key.getName(), over(mouseX, mouseY, bx, top + 8f, bw, 18f));
            int fill = listening ? Theme.accent(0xCC) : RenderUtil.lerpColor(0x26FFFFFF, Theme.accent(0x80), hover);
            RenderUtil.roundedRect(X(bx), Y(top + 8f), bw * u, 18f * u, 5f * u, fill);
            String text = listening ? "Press a key" : key.display();
            font(Face.SEMIBOLD, 7f).draw(text, X(bx + bw / 2f), Y(top + 17f), key.isBound() || listening ? Theme.WHITE : Theme.MUTED, 0.04f, Align.CENTER);
        }
        return next;
    }

    private float textRow(int mouseX, int mouseY, boolean click, boolean measure, float top, TextSetting text) {
        float height = 34f;
        float fw = 160f, fx = OPTIONS_RIGHT - 10f - fw;
        boolean editing = editingText == text;
        if (click) {
            clicked = clickInView(mouseX, mouseY) && over(mouseX, mouseY, fx, top + 8f, fw, 18f);
            if (clicked) {
                editingText = text;
            }
            return top + height + 6f;
        }
        float next = rowBackground(mouseX, mouseY, top, height, "text." + text.getName(), measure);
        if (!measure) {
            rowLabel(text.getName(), editing ? "Type, then press Enter. Ctrl+V pastes." : "Click the box to edit.", top, height);
            float hover = anim("textbox." + text.getName(), over(mouseX, mouseY, fx, top + 8f, fw, 18f));
            RenderUtil.roundedRect(X(fx), Y(top + 8f), fw * u, 18f * u, 5f * u, Skin.control());
            int outline = editing ? Theme.ACCENT : RenderUtil.lerpColor(Theme.BORDER, Theme.accent(0x80), hover);
            RenderUtil.roundedOutline(X(fx), Y(top + 8f), fw * u, 18f * u, 5f * u, px(), outline);
            boolean empty = text.get().isEmpty();
            String shown = empty && !editing ? text.getPlaceholder() : text.get();
            float room = (fw - 14f) * u;
            while (!shown.isEmpty() && font(Face.REGULAR, 7f).getWidth(shown, 0f) > room) {
                shown = shown.substring(1);
            }
            boolean caret = editing && System.currentTimeMillis() / 500L % 2L == 0L;
            font(Face.REGULAR, 7f).draw(shown + (caret ? "_" : ""), X(fx + 7f), Y(top + 17f), empty && !editing ? Theme.FAINT : Theme.WHITE, 0f, Align.LEFT);
        }
        return next;
    }

    private float colorRow(int mouseX, int mouseY, boolean click, boolean measure, float top, ColorSetting color) {
        float height = 62f;
        float swatch = 15f, gap = 5f;
        float swatchesX = CONTENT_X + 12f;
        float swatchY = top + 22f;
        float themeX = swatchesX + ColorSetting.PALETTE.length * (swatch + gap) + 4f;
        float chromaX = themeX + 48f;
        float hueX = CONTENT_X + 12f, hueY = top + 44f, hueW = OPTIONS_RIGHT - CONTENT_X - 24f;
        if (click) {
            clicked = false;
            if (!clickInView(mouseX, mouseY)) {
                return top + height + 6f;
            }
            for (int i = 0; i < ColorSetting.PALETTE.length; i++) {
                if (over(mouseX, mouseY, swatchesX + i * (swatch + gap), swatchY, swatch, swatch)) {
                    color.set(ColorSetting.PALETTE[i]);
                    clicked = true;
                }
            }
            if (over(mouseX, mouseY, themeX, swatchY, 44f, swatch)) {
                color.setThemed(!color.isThemed());
                clicked = true;
            }
            if (over(mouseX, mouseY, chromaX, swatchY, 52f, swatch)) {
                color.setChroma(!color.isChroma());
                clicked = true;
            }
            if (over(mouseX, mouseY, hueX - 3f, hueY - 4f, hueW + 6f, 14f)) {
                draggingHue = color;
                hueLeft = X(hueX);
                hueWidth = hueW * u;
                color.setHue(Math.max(0f, Math.min(1f, (mouseX - hueLeft) / hueWidth)));
                clicked = true;
            }
            return top + height + 6f;
        }
        float next = rowBackground(mouseX, mouseY, top, height, "color." + color.getName(), measure);
        if (!measure) {
            font(Face.REGULAR, 8.5f).draw(color.getName(), X(CONTENT_X + 12f), Y(top + 11f), Theme.WHITE, 0f, Align.LEFT);
            float dot = 9f;
            RenderUtil.roundedRect(X(OPTIONS_RIGHT - 12f - dot), Y(top + 11f - dot / 2f), dot * u, dot * u, 2.5f * u, color.get());
            for (int i = 0; i < ColorSetting.PALETTE.length; i++) {
                float sx = swatchesX + i * (swatch + gap);
                boolean picked = !color.isChroma() && !color.isThemed() && color.getBase() == ColorSetting.PALETTE[i];
                if (picked) {
                    RenderUtil.roundedOutline(X(sx - 2f), Y(swatchY - 2f), (swatch + 4f) * u, (swatch + 4f) * u, 5f * u, RenderUtil.snap(0.8f * u), Theme.WHITE);
                }
                RenderUtil.roundedRect(X(sx), Y(swatchY), swatch * u, swatch * u, 3.5f * u, ColorSetting.PALETTE[i]);
            }
            if (color.isThemed()) {
                RenderUtil.roundedOutline(X(themeX - 2f), Y(swatchY - 2f), 48f * u, (swatch + 4f) * u, 5f * u, RenderUtil.snap(0.8f * u), Theme.WHITE);
            }
            RenderUtil.roundedRect(X(themeX), Y(swatchY), 44f * u, swatch * u, 3.5f * u, Theme.ACCENT);
            font(Face.SEMIBOLD, 6.5f).draw("THEME", X(themeX + 22f), Y(swatchY + swatch / 2f), 0xFF1A0E16, 0.08f, Align.CENTER);
            int segments = 24;
            for (int i = 0; i < segments; i++) {
                int left = 0xFF000000 | (Color.HSBtoRGB(i / (float) segments, 0.62f, 1f) & 0xFFFFFF);
                int right = 0xFF000000 | (Color.HSBtoRGB((i + 1) / (float) segments, 0.62f, 1f) & 0xFFFFFF);
                RenderUtil.gradientH(X(hueX + hueW * i / segments), Y(hueY), X(hueX + hueW * (i + 1) / segments), Y(hueY + 6f), left, right);
            }
            if (!color.isChroma() && !color.isThemed()) {
                float knob = X(hueX) + hueW * u * color.getHue();
                RenderUtil.circle(knob, Y(hueY + 3f), 4.5f * u, 0xFFFFFFFF);
                RenderUtil.circle(knob, Y(hueY + 3f), 3f * u, color.get());
            }
            float chromaW = 52f;
            if (color.isChroma()) {
                RenderUtil.roundedOutline(X(chromaX - 2f), Y(swatchY - 2f), (chromaW + 4f) * u, (swatch + 4f) * u, 5f * u, RenderUtil.snap(0.8f * u), Theme.WHITE);
            }
            int a = color.isChroma() ? color.get(0f) : Theme.BAD;
            int b = color.isChroma() ? color.get(0.5f) : 0xFF6EA8FE;
            RenderUtil.roundedRectGradient(X(chromaX), Y(swatchY), chromaW * u, swatch * u, 3.5f * u, a, b, b, a);
            font(Face.SEMIBOLD, 6.5f).draw("CHROMA", X(chromaX + chromaW / 2f), Y(swatchY + swatch / 2f), Theme.WHITE, 0.08f, Align.CENTER);
        }
        return next;
    }

    private void drawSettings(int mouseX, int mouseY) {
        pageTitle("Settings", "Customize Avira Client. Game options are under Minecraft settings.");
        float maxScroll = updateScroll(settingsRows(mouseX, mouseY, false, true), GRID_BOTTOM - OPTIONS_TOP);
        RenderUtil.scissor(X(CONTENT_X - 4f), Y(OPTIONS_TOP), (OPTIONS_RIGHT - CONTENT_X + 8f) * u, (GRID_BOTTOM - OPTIONS_TOP) * u);
        settingsRows(mouseX, mouseY, false, false);
        RenderUtil.endScissor();
        drawScrollbarAt(OPTIONS_RIGHT + 4f, OPTIONS_TOP, GRID_BOTTOM, maxScroll);
        drawThemes(mouseX, mouseY);
    }

    private float settingsRows(int mouseX, int mouseY, boolean click, boolean measure) {
        float y = OPTIONS_TOP - scroll;
        float start = y;
        for (Setting setting : ClientSettings.get().getSettings()) {
            if (setting instanceof BooleanSetting) {
                BooleanSetting bool = (BooleanSetting) setting;
                y = switchRow(mouseX, mouseY, click, measure, y, bool.getName(), null, bool.get(), "client." + bool.getName());
                if (click && clicked) {
                    bool.toggle();
                    ClientSettings.get().save();
                    return 0f;
                }
            } else if (setting instanceof NumberSetting) {
                y = sliderRow(mouseX, mouseY, click, measure, y, (NumberSetting) setting);
            } else if (setting instanceof ModeSetting) {
                y = modeRow(mouseX, mouseY, click, measure, y, (ModeSetting) setting);
            }
            if (click && clicked) {
                ClientSettings.get().save();
                return 0f;
            }
        }
        y = profileRows(mouseX, mouseY, click, measure, y);
        if (click && clicked) {
            return 0f;
        }
        y = buttonRow(mouseX, mouseY, click, measure, y, "Screenshot gallery", "Browse, copy, rename and delete your screenshots.", "Open");
        if (click && clicked) {
            mc.displayGuiScreen(new ScreenshotGalleryScreen(this));
            return 0f;
        }
        y = buttonRow(mouseX, mouseY, click, measure, y, "Minecraft settings", "Video, audio, controls and other game options.", "Open");
        if (click && clicked) {
            mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
            return 0f;
        }
        y = buttonRow(mouseX, mouseY, click, measure, y, "HUD layout", "Move and resize your HUD modules.", "Edit");
        if (click && clicked) {
            mc.displayGuiScreen(parent instanceof HudEditorScreen ? parent : new HudEditorScreen());
            return 0f;
        }
        y = buttonRow(mouseX, mouseY, click, measure, y, "Config folder", "Where your modules, cosmetics and settings are saved.", "Show");
        if (click && clicked) {
            openConfigFolder();
            return 0f;
        }
        return y - start - 6f;
    }

    private float profileRows(int mouseX, int mouseY, boolean click, boolean measure, float y) {
        y = buttonRow(mouseX, mouseY, click, measure, y, "Mod profiles", "Using " + ProfileManager.get().active() + ". Create, edit and load profiles.", "Manage");
        if (click && clicked) {
            mc.displayGuiScreen(new ProfilesScreen(this));
        }
        return y;
    }

    private void openConfigFolder() {
        File folder = new File(mc.mcDataDir, "avira");
        folder.mkdirs();
        try {
            Desktop.getDesktop().open(folder);
        } catch (Exception e) {
            System.err.println("Avira: could not open " + folder + ": " + e);
        }
    }

    private void drawThemes(int mouseX, int mouseY) {
        float panelW = CONTENT_RIGHT - PREVIEW_X;
        Widgets.glass(X(PREVIEW_X), Y(OPTIONS_TOP), panelW * u, (GRID_BOTTOM - OPTIONS_TOP) * u, 8f * u, 1f);
        font(Face.SEMIBOLD, 6f).draw("THEME", X(PREVIEW_X + 12f), Y(OPTIONS_TOP + 13f), Theme.FAINT, 0.16f, Align.LEFT);
        Theme.Preset[] presets = Theme.Preset.values();
        for (int i = 0; i < presets.length; i++) {
            Theme.Preset preset = presets[i];
            float cardX = PREVIEW_X + 12f + (i % 2) * (THEME_W + THEME_GAP);
            float cardY = OPTIONS_TOP + 26f + (i / 2) * (THEME_H + THEME_GAP);
            boolean active = Theme.preset() == preset;
            float hover = anim("theme." + i, over(mouseX, mouseY, cardX, cardY, THEME_W, THEME_H));
            float x = X(cardX), y = Y(cardY), w = THEME_W * u, h = THEME_H * u;
            RenderUtil.roundedRect(x, y, w, h, Skin.radius(6f, 8f) * u, Skin.row(hover));
            RenderUtil.roundedOutline(x, y, w, h, 6f * u, RenderUtil.snap(active ? 1.2f * u : px()),
                    active ? preset.getAccent() : RenderUtil.lerpColor(Theme.BORDER, 0x40FFFFFF, hover));
            float swatch = 7f * u;
            RenderUtil.circle(x + 15f * u, y + h / 2f, swatch, preset.getAccent());
            RenderUtil.circle(x + 15f * u + swatch * 0.35f, y + h / 2f - swatch * 0.35f, swatch * 0.4f, preset.getSoft());
            font(Face.REGULAR, 8f).draw(preset.getDisplayName(), x + 28f * u, y + h / 2f, active ? Theme.WHITE : Theme.TEXT, 0f, Align.LEFT);
        }
        float sampleTop = OPTIONS_TOP + 26f + ((presets.length + 1) / 2) * (THEME_H + THEME_GAP) + 8f;
        font(Face.SEMIBOLD, 6f).draw("PREVIEW", X(PREVIEW_X + 12f), Y(sampleTop), Theme.FAINT, 0.16f, Align.LEFT);
        Widgets.toggle(X(PREVIEW_X + 12f), Y(sampleTop + 10f), 24f * u, 13f * u, 1f);
        RenderUtil.roundedRect(X(PREVIEW_X + 44f), Y(sampleTop + 10f), 60f * u, 13f * u, 4f * u, Theme.ACCENT);
        font(Face.SEMIBOLD, 6.5f).draw("Button", X(PREVIEW_X + 74f), Y(sampleTop + 16.5f), Theme.WHITE, 0.04f, Align.CENTER);
        float barX = X(PREVIEW_X + 112f), barW = (panelW - 124f) * u;
        RenderUtil.roundedRect(barX, Y(sampleTop + 15f), barW, 3f * u, 1.5f * u, 0x33FFFFFF);
        RenderUtil.roundedRect(barX, Y(sampleTop + 15f), barW * 0.6f, 3f * u, 1.5f * u, Theme.ACCENT);
        RenderUtil.circle(barX + barW * 0.6f, Y(sampleTop + 16.5f), 5f * u, 0xFFFFFFFF);
    }

    private void clickSettings(int mouseX, int mouseY) {
        Theme.Preset[] presets = Theme.Preset.values();
        for (int i = 0; i < presets.length; i++) {
            float cardX = PREVIEW_X + 12f + (i % 2) * (THEME_W + THEME_GAP);
            float cardY = OPTIONS_TOP + 26f + (i / 2) * (THEME_H + THEME_GAP);
            if (over(mouseX, mouseY, cardX, cardY, THEME_W, THEME_H)) {
                ClientSettings.get().setTheme(presets[i]);
                return;
            }
        }
        int style = ClientSettings.get().interfaceStyle.getIndex();
        settingsRows(mouseX, mouseY, true, false);
        if (ClientSettings.get().interfaceStyle.getIndex() != style) {
            mc.displayGuiScreen(new ClientMenuScreen(parent, Page.SETTINGS));
        }
    }

    private void drawCosmetics(int mouseX, int mouseY) {
        CosmeticsManager cosmetics = AviraClient.getInstance.getCosmeticsManager;
        pageTitle("Cosmetics", "Everything here is free to wear.");
        drawCosmeticTabs(mouseX, mouseY);
        if (cosmeticTab == EMOTE_TAB) {
            drawEmotes(mouseX, mouseY);
            return;
        }
        Cape equipped = cosmetics.getEquippedCape();
        Cosmetic.Type type = cosmeticType();
        Cosmetic worn = type == null ? null : cosmetics.getEquipped(type);
        boolean wearing = type == null ? equipped != null : worn != null;

        float panelW = CAPES_X - CONTENT_X - 14f;
        Widgets.glass(X(CONTENT_X), Y(OPTIONS_TOP), panelW * u, (GRID_BOTTOM - OPTIONS_TOP) * u, 8f * u, 1f);
        font(Face.SEMIBOLD, 6f).draw("PREVIEW", X(CONTENT_X + 12f), Y(OPTIONS_TOP + 13f), Theme.FAINT, 0.16f, Align.LEFT);
        float centerX = X(CONTENT_X + panelW / 2f);
        if (!rotatingPreview) {
            previewYaw += delta * 25f;
        }
        RenderUtil.glow(centerX, Y(300f), 80f * u, Theme.accent(0x40));
        if (mc.thePlayer != null) {
            PlayerPreview.draw(centerX, Y(392f), 62f * u, previewYaw, mc.thePlayer);
            font(Face.REGULAR, 6f).draw("Drag to turn", centerX, Y(404f), Theme.FAINT, 0.04f, Align.CENTER);
        } else if (type != null && worn != null) {
            drawModel(worn, centerX, Y(300f), 120f * u, previewYaw);
        } else if (type == null && equipped != null) {
            ImageTexture thumb = thumbnail(equipped, true);
            if (thumb != null) {
                thumb.draw(centerX - 45f * u, Y(196f), 90f * u, 144f * u, 0xFFFFFFFF);
            }
        } else {
            font(Face.REGULAR, 7.5f).draw("Join a world to see yourself", centerX, Y(300f), Theme.MUTED, 0f, Align.CENTER);
        }
        String wornName = type == null ? equipped == null ? "No cape" : equipped.getName()
                : worn == null ? "Nothing equipped" : worn.getName();
        font(Face.SEMIBOLD, 9f).draw(wornName, centerX, Y(428f), Theme.WHITE, 0f, Align.CENTER);
        if (wearing) {
            float hover = anim("unequip", over(mouseX, mouseY, CONTENT_X + panelW / 2f - 36f, 442f, 72f, 20f));
            RenderUtil.roundedRect(X(CONTENT_X + panelW / 2f - 36f), Y(442f), 72f * u, 20f * u, 5f * u, Skin.quiet(hover));
            font(Face.SEMIBOLD, 7f).draw("Unequip", centerX, Y(452f), Theme.WHITE, 0.04f, Align.CENTER);
        }
        if (type == null) {
            font(Face.REGULAR, 7.5f).draw("Cloth physics", X(CONTENT_X + 16f), Y(476f), Theme.TEXT, 0f, Align.LEFT);
            Widgets.toggle(X(CONTENT_X + panelW - 40f), Y(469.5f), 24f * u, 13f * u, anim("cloth", cosmetics.isClothCape()));
        }

        if (type != null) {
            drawCosmeticGrid(cosmetics, type, mouseX, mouseY);
            return;
        }
        List<Cape> capes = cosmetics.getCapes();
        int columns = 4;
        int rows = (capes.size() + columns - 1) / columns;
        float maxScroll = updateScroll(rows * (CAPE_H + CAPE_GAP) - CAPE_GAP, GRID_BOTTOM - OPTIONS_TOP);
        int loads = 0;
        RenderUtil.scissor(X(CAPES_X - 6f), Y(OPTIONS_TOP - 4f), (CONTENT_RIGHT - CAPES_X + 12f) * u, (GRID_BOTTOM - OPTIONS_TOP + 4f) * u);
        boolean gridHover = over(mouseX, mouseY, CAPES_X, OPTIONS_TOP, CONTENT_RIGHT - CAPES_X, GRID_BOTTOM - OPTIONS_TOP);
        for (int i = 0; i < capes.size(); i++) {
            Cape cape = capes.get(i);
            float cardX = CAPES_X + (i % columns) * (CAPE_W + CAPE_GAP);
            float cardY = OPTIONS_TOP + (i / columns) * (CAPE_H + CAPE_GAP) - scroll;
            if (cardY + CAPE_H < OPTIONS_TOP - 4f || cardY > GRID_BOTTOM) {
                continue;
            }
            boolean load = loads < 2 && !CAPE_THUMBNAILS.containsKey(cape.getId());
            if (load) {
                loads++;
            }
            drawCapeCard(cape, cape == equipped, cardX, cardY, mouseX, mouseY, gridHover, load);
        }
        RenderUtil.endScissor();
        drawScrollbarAt(CONTENT_RIGHT + 6f, OPTIONS_TOP, GRID_BOTTOM, maxScroll);
    }

    private void drawCapeCard(Cape cape, boolean equipped, float refX, float refY, int mouseX, int mouseY, boolean gridHover, boolean load) {
        float hover = anim("cape." + cape.getId(), gridHover && over(mouseX, mouseY, refX, refY, CAPE_W, CAPE_H));
        float on = anim("capeOn." + cape.getId(), equipped);
        float x = X(refX), y = Y(refY), w = CAPE_W * u, h = CAPE_H * u;
        float radius = Skin.radius(6f, 9f) * u;
        int top = Skin.card(hover);
        RenderUtil.roundedRectGradient(x, y, w, h, radius, top, top, Skin.cardBottom(hover), Skin.cardBottom(hover));
        RenderUtil.roundedOutline(x, y, w, h, radius, RenderUtil.snap(0.6f * u + 0.4f * u * on), Skin.cardBorder(hover, on));
        RenderUtil.roundedRect(x + 5f * u, y + 5f * u, w - 10f * u, 92f * u, Skin.radius(4f, 6f) * u, Skin.well());

        ImageTexture thumb = load ? thumbnail(cape, false) : CAPE_THUMBNAILS.get(cape.getId());
        if (thumb != null) {
            float th = 78f * u * (1f + 0.04f * hover);
            float tw = th * 10f / 16f;
            thumb.draw(x + w / 2f - tw / 2f, y + 51f * u - th / 2f, tw, th, 0xFFFFFFFF);
        }
        chip(cape.isFree() ? "FREE" : "PREMIUM", refX + 9f, refY + 9f, cape.isFree() ? Theme.GOOD : Theme.ACCENT);
        if (equipped) {
            chip("EQUIPPED", refX + 9f, refY + 82f, Theme.ACCENT);
        }
        font(Face.SEMIBOLD, 7.5f).draw(cape.getName(), x + w / 2f, y + 112f * u, Theme.WHITE, 0f, Align.CENTER);
    }

    private Cosmetic.Type cosmeticType() {
        return cosmeticTab == 0 || cosmeticTab == EMOTE_TAB ? null : Cosmetic.Type.values()[cosmeticTab - 1];
    }

    private static Emote shownEmote() {
        Emote emote = EmoteManager.getPreview();
        if (emote == null) {
            List<Emote> wheel = EmoteManager.getWheel();
            emote = wheel.isEmpty() ? Emotes.all().get(0) : wheel.get(0);
            EmoteManager.preview(emote);
        }
        return emote;
    }

    private void drawEmotes(int mouseX, int mouseY) {
        Emote shown = shownEmote();
        float panelW = CAPES_X - CONTENT_X - 14f;
        Widgets.glass(X(CONTENT_X), Y(OPTIONS_TOP), panelW * u, (GRID_BOTTOM - OPTIONS_TOP) * u, 8f * u, 1f);
        font(Face.SEMIBOLD, 6f).draw("PREVIEW", X(CONTENT_X + 12f), Y(OPTIONS_TOP + 13f), Theme.FAINT, 0.16f, Align.LEFT);
        float centerX = X(CONTENT_X + panelW / 2f);
        if (!rotatingPreview) {
            previewYaw += delta * 12f;
        }
        RenderUtil.glow(centerX, Y(300f), 80f * u, Theme.accent(0x40));
        if (mc.thePlayer != null) {
            EmoteManager.setPreviewing(true);
            PlayerPreview.draw(centerX, Y(386f), 58f * u, previewYaw, mc.thePlayer);
            EmoteManager.setPreviewing(false);
            font(Face.REGULAR, 6f).draw("Drag to turn", centerX, Y(404f), Theme.FAINT, 0.04f, Align.CENTER);
        } else {
            Icons.draw(Icons.named(shown.getIcon()), centerX, Y(280f), 54f * u, Theme.ACCENT);
            font(Face.REGULAR, 7.5f).draw("Join a world to see yourself", centerX, Y(330f), Theme.MUTED, 0f, Align.CENTER);
        }
        font(Face.SEMIBOLD, 9f).draw(shown.getName(), centerX, Y(424f), Theme.WHITE, 0f, Align.CENTER);

        boolean onWheel = EmoteManager.onWheel(shown);
        boolean full = !onWheel && EmoteManager.getWheel().size() >= EmoteManager.WHEEL_SLOTS;
        float wheelX = CONTENT_X + panelW / 2f - 74f, playX = CONTENT_X + panelW / 2f + 26f;
        float wheelHover = anim("emoteWheel", !full && over(mouseX, mouseY, wheelX, 436f, 96f, 20f));
        int wheelColor = full ? 0x14FFFFFF : onWheel ? RenderUtil.lerpColor(0x26FFFFFF, 0xFFE0485F, wheelHover) : RenderUtil.lerpColor(Theme.accent(0x80), Theme.ACCENT, wheelHover);
        RenderUtil.roundedRect(X(wheelX), Y(436f), 96f * u, 20f * u, 5f * u, wheelColor);
        font(Face.SEMIBOLD, 7f).draw(full ? "Wheel is full" : onWheel ? "Remove from wheel" : "Add to wheel", X(wheelX + 48f), Y(446f),
                full ? Theme.FAINT : Theme.WHITE, 0.04f, Align.CENTER);
        boolean canPlay = mc.thePlayer != null;
        float playHover = anim("emotePlay", canPlay && over(mouseX, mouseY, playX, 436f, 48f, 20f));
        RenderUtil.roundedRect(X(playX), Y(436f), 48f * u, 20f * u, 5f * u, canPlay ? RenderUtil.lerpColor(0x26FFFFFF, Theme.ACCENT, playHover) : 0x14FFFFFF);
        font(Face.SEMIBOLD, 7f).draw("Play", X(playX + 24f), Y(446f), canPlay ? Theme.WHITE : Theme.FAINT, 0.04f, Align.CENTER);
        String key = Keyboard.getKeyName(Math.max(0, mc.gameSettings.keyBindEmotes.getKeyCode()));
        font(Face.REGULAR, 6.5f).draw("Wheel " + EmoteManager.getWheel().size() + "/" + EmoteManager.WHEEL_SLOTS + "  -  hold " + key + " in game",
                centerX, Y(474f), Theme.MUTED, 0.02f, Align.CENTER);

        List<Emote> all = Emotes.all();
        int columns = 4;
        int rows = (all.size() + columns - 1) / columns;
        float maxScroll = updateScroll(rows * (EMOTE_H + CAPE_GAP) - CAPE_GAP, GRID_BOTTOM - OPTIONS_TOP);
        RenderUtil.scissor(X(CAPES_X - 6f), Y(OPTIONS_TOP - 4f), (CONTENT_RIGHT - CAPES_X + 12f) * u, (GRID_BOTTOM - OPTIONS_TOP + 4f) * u);
        boolean gridHover = over(mouseX, mouseY, CAPES_X, OPTIONS_TOP, CONTENT_RIGHT - CAPES_X, GRID_BOTTOM - OPTIONS_TOP);
        for (int i = 0; i < all.size(); i++) {
            float cardX = CAPES_X + (i % columns) * (CAPE_W + CAPE_GAP);
            float cardY = OPTIONS_TOP + (i / columns) * (EMOTE_H + CAPE_GAP) - scroll;
            if (cardY + EMOTE_H < OPTIONS_TOP - 4f || cardY > GRID_BOTTOM) {
                continue;
            }
            drawEmoteCard(all.get(i), all.get(i) == shown, cardX, cardY, mouseX, mouseY, gridHover);
        }
        RenderUtil.endScissor();
        drawScrollbarAt(CONTENT_RIGHT + 6f, OPTIONS_TOP, GRID_BOTTOM, maxScroll);
    }

    private void drawEmoteCard(Emote emote, boolean selected, float refX, float refY, int mouseX, int mouseY, boolean gridHover) {
        float hover = anim("emote." + emote.getId(), gridHover && over(mouseX, mouseY, refX, refY, CAPE_W, EMOTE_H));
        float on = anim("emoteOn." + emote.getId(), selected);
        float x = X(refX), y = Y(refY), w = CAPE_W * u, h = EMOTE_H * u;
        float radius = Skin.radius(6f, 9f) * u;
        int top = Skin.card(hover);
        RenderUtil.roundedRectGradient(x, y, w, h, radius, top, top, Skin.cardBottom(hover), Skin.cardBottom(hover));
        RenderUtil.roundedOutline(x, y, w, h, radius, RenderUtil.snap(0.6f * u + 0.4f * u * on), Skin.cardBorder(hover, on));
        if (Skin.glows()) {
            RenderUtil.glow(x + w / 2f, y + 32f * u, 26f * u, Theme.accent((int) (0x30 * (hover + on))));
        }
        Icons.draw(Icons.named(emote.getIcon()), x + w / 2f, y + 32f * u, 26f * u * (1f + 0.08f * hover),
                RenderUtil.lerpColor(Theme.TEXT, Theme.WHITE, Math.max(hover, on)));
        if (EmoteManager.onWheel(emote)) {
            chip("ON WHEEL", refX + 7f, refY + 7f, Theme.ACCENT);
        } else if (emote.holds()) {
            chip("LOOP", refX + 7f, refY + 7f, Theme.GOOD);
        }
        font(Face.SEMIBOLD, 7.5f).draw(emote.getName(), x + w / 2f, y + 64f * u, Theme.WHITE, 0f, Align.CENTER);
    }

    private float cosmeticTabWidth() {
        return (CONTENT_RIGHT - CAPES_X) / COSMETIC_TABS.length;
    }

    private void drawCosmeticTabs(int mouseX, int mouseY) {
        float tabW = cosmeticTabWidth();
        RenderUtil.roundedRect(X(CAPES_X), Y(COSMETIC_TAB_Y), (CONTENT_RIGHT - CAPES_X) * u, COSMETIC_TAB_H * u, 6f * u, Skin.control());
        RenderUtil.roundedOutline(X(CAPES_X), Y(COSMETIC_TAB_Y), (CONTENT_RIGHT - CAPES_X) * u, COSMETIC_TAB_H * u, 6f * u, px(), Theme.BORDER);
        float pill = anim2("cosmeticTab", cosmeticTab);
        RenderUtil.roundedRect(X(CAPES_X + 2f + pill * tabW), Y(COSMETIC_TAB_Y + 2f), (tabW - 4f) * u, (COSMETIC_TAB_H - 4f) * u, 4.5f * u, Skin.tabPill());
        for (int i = 0; i < COSMETIC_TABS.length; i++) {
            float hover = anim("cosTab." + i, over(mouseX, mouseY, CAPES_X + i * tabW, COSMETIC_TAB_Y, tabW, COSMETIC_TAB_H));
            int color = i == cosmeticTab ? Theme.WHITE : RenderUtil.lerpColor(Theme.MUTED, Theme.WHITE, hover);
            font(Face.SEMIBOLD, 7f).draw(COSMETIC_TABS[i], X(CAPES_X + i * tabW + tabW / 2f), Y(COSMETIC_TAB_Y + COSMETIC_TAB_H / 2f), color, 0.02f, Align.CENTER);
        }
    }

    private void drawCosmeticGrid(CosmeticsManager cosmetics, Cosmetic.Type type, int mouseX, int mouseY) {
        List<Cosmetic> items = cosmetics.getCosmetics(type);
        int columns = 4;
        int rows = (items.size() + columns - 1) / columns;
        float maxScroll = updateScroll(rows * (CAPE_H + CAPE_GAP) - CAPE_GAP, GRID_BOTTOM - OPTIONS_TOP);
        RenderUtil.scissor(X(CAPES_X - 6f), Y(OPTIONS_TOP - 4f), (CONTENT_RIGHT - CAPES_X + 12f) * u, (GRID_BOTTOM - OPTIONS_TOP + 4f) * u);
        boolean gridHover = over(mouseX, mouseY, CAPES_X, OPTIONS_TOP, CONTENT_RIGHT - CAPES_X, GRID_BOTTOM - OPTIONS_TOP);
        Cosmetic worn = cosmetics.getEquipped(type);
        for (int i = 0; i < items.size(); i++) {
            float cardX = CAPES_X + (i % columns) * (CAPE_W + CAPE_GAP);
            float cardY = OPTIONS_TOP + (i / columns) * (CAPE_H + CAPE_GAP) - scroll;
            if (cardY + CAPE_H < OPTIONS_TOP - 4f || cardY > GRID_BOTTOM) {
                continue;
            }
            drawCosmeticCard(items.get(i), items.get(i) == worn, cardX, cardY, mouseX, mouseY, gridHover);
        }
        RenderUtil.endScissor();
        drawScrollbarAt(CONTENT_RIGHT + 6f, OPTIONS_TOP, GRID_BOTTOM, maxScroll);
    }

    private void drawCosmeticCard(Cosmetic cosmetic, boolean equipped, float refX, float refY, int mouseX, int mouseY, boolean gridHover) {
        float hover = anim("cos." + cosmetic.getId(), gridHover && over(mouseX, mouseY, refX, refY, CAPE_W, CAPE_H));
        float on = anim("cosOn." + cosmetic.getId(), equipped);
        float x = X(refX), y = Y(refY), w = CAPE_W * u, h = CAPE_H * u;
        float radius = Skin.radius(6f, 9f) * u;
        int top = Skin.card(hover);
        RenderUtil.roundedRectGradient(x, y, w, h, radius, top, top, Skin.cardBottom(hover), Skin.cardBottom(hover));
        RenderUtil.roundedOutline(x, y, w, h, radius, RenderUtil.snap(0.6f * u + 0.4f * u * on), Skin.cardBorder(hover, on));
        RenderUtil.roundedRect(x + 5f * u, y + 5f * u, w - 10f * u, 92f * u, Skin.radius(4f, 6f) * u, Skin.well());
        float spin = (Minecraft.getSystemTime() % 7200L) / 20f;
        drawModel(cosmetic, x + w / 2f, y + 54f * u, 64f * u * (1f + 0.05f * hover), spin);
        chip("FREE", refX + 9f, refY + 9f, Theme.GOOD);
        if (equipped) {
            chip("EQUIPPED", refX + 9f, refY + 82f, Theme.ACCENT);
        }
        font(Face.SEMIBOLD, 7.5f).draw(cosmetic.getName(), x + w / 2f, y + 112f * u, Theme.WHITE, 0f, Align.CENTER);
    }

    private void drawModel(Cosmetic cosmetic, float centerX, float centerY, float size, float yaw) {
        float k = size / cosmetic.previewSize();
        boolean depth = GlStateManager.isDepthEnabled();
        GlStateManager.pushMatrix();
        GlStateManager.translate(centerX, centerY, 300f);
        GlStateManager.scale(k, k, k);
        GlStateManager.rotate(-18f, 1f, 0f, 0f);
        GlStateManager.rotate(yaw, 0f, 1f, 0f);
        GlStateManager.translate(0f, -cosmetic.previewCenterY(), 0f);
        GlStateManager.enableDepth();
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
        Shapes.begin(1f);
        cosmetic.render(Minecraft.getSystemTime() / 50f);
        Shapes.end();
        if (!depth) {
            GlStateManager.disableDepth();
        }
        GlStateManager.popMatrix();
    }

    private void chip(String text, float refX, float refY, int color) {
        AviraFont chip = font(Face.SEMIBOLD, 5f);
        float w = chip.getWidth(text, 0.12f) + 8f * u;
        RenderUtil.roundedRect(X(refX), Y(refY), w, 10f * u, 5f * u, RenderUtil.withAlpha(color, 0.2f));
        RenderUtil.roundedOutline(X(refX), Y(refY), w, 10f * u, 5f * u, px(), RenderUtil.withAlpha(color, 0.55f));
        chip.draw(text, X(refX) + w / 2f, Y(refY + 5f), color, 0.12f, Align.CENTER);
    }

    private static ImageTexture thumbnail(Cape cape, boolean force) {
        if (!CAPE_THUMBNAILS.containsKey(cape.getId()) || force && CAPE_THUMBNAILS.get(cape.getId()) == null) {
            CAPE_THUMBNAILS.put(cape.getId(), ImageTexture.thumbnail(cape.getTexture(), 1f / 64f, 1f / 32f, 10f / 64f, 16f / 32f, 160, 256));
        }
        return CAPE_THUMBNAILS.get(cape.getId());
    }

    private float updateScroll(float contentHeight, float viewHeight) {
        float maxScroll = Math.max(0f, contentHeight - viewHeight);
        scrollTarget = Math.max(0f, Math.min(scrollTarget, maxScroll));
        scroll = Widgets.approach(scroll, scrollTarget, delta, 16f);
        return maxScroll;
    }

    private void drawScrollbar(float top, float bottom, float maxScroll) {
        drawScrollbarAt(CONTENT_RIGHT + 6f, top, bottom, maxScroll);
    }

    private void drawScrollbarAt(float refX, float top, float bottom, float maxScroll) {
        if (maxScroll <= 0f) {
            return;
        }
        float track = bottom - top;
        float thumb = Math.max(24f, track * track / (track + maxScroll));
        float thumbY = top + (track - thumb) * (scroll / maxScroll);
        RenderUtil.roundedRect(X(refX), Y(thumbY), 2.5f * u, thumb * u, 1.25f * u, Skin.scrollbar());
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (listeningKey != null && mouseButton >= 2) {
            listeningKey.set(mouseButton - 100);
            listeningKey = null;
            return;
        }
        if (mouseButton != 0) {
            return;
        }
        editingText = null;
        if (clickProfileMenu(mouseX, mouseY)) {
            return;
        }
        if (over(mouseX, mouseY, 834f, 52f, 22f, 20f)) {
            mc.displayGuiScreen(null);
            return;
        }
        if (clickSidebar(mouseX, mouseY)) {
            return;
        }
        if (page == Page.COSMETICS) {
            clickCosmetics(mouseX, mouseY);
        } else if (page == Page.SETTINGS) {
            clickSettings(mouseX, mouseY);
        } else if (selected != null) {
            if (over(mouseX, mouseY, CONTENT_X - 4f, 94f, 24f, 24f)) {
                openOptions(null);
            } else {
                optionRows(mouseX, mouseY, true, false);
            }
        } else {
            clickModules(mouseX, mouseY);
        }
    }

    private boolean clickSidebar(int mouseX, int mouseY) {
        if (over(mouseX, mouseY, 100f, 98f, 162f, 32f)) {
            switchPage(Page.MODULES);
            openOptions(null);
            return true;
        }
        if (over(mouseX, mouseY, 100f, 134f, 162f, 32f)) {
            switchPage(Page.COSMETICS);
            return true;
        }
        String[] soon = { "Friends", "Chat", "Party" };
        ImageTexture[] icons = { Icons.FRIENDS, Icons.CHAT, Icons.PARTY };
        for (int i = 0; i < soon.length; i++) {
            if (over(mouseX, mouseY, 100f, 170f + i * 36f, 162f, 32f)) {
                mc.displayGuiScreen(new ComingSoonScreen(this, soon[i], icons[i]));
                return true;
            }
        }
        if (over(mouseX, mouseY, 100f, 448f, 162f, 24f)) {
            switchPage(Page.SETTINGS);
            openOptions(null);
            return true;
        }
        if (over(mouseX, mouseY, 100f, 474f, 162f, 24f)) {
            mc.displayGuiScreen(parent instanceof HudEditorScreen ? parent : new HudEditorScreen());
            return true;
        }
        return false;
    }

    private void clickModules(int mouseX, int mouseY) {
        if (sortOpen) {
            for (int i = 0; i < SORTS.length; i++) {
                if (over(mouseX, mouseY, 759f, 163f + i * 20f, 88f, 20f)) {
                    sort = i;
                    scrollTarget = 0f;
                }
            }
            sortOpen = false;
            return;
        }
        if (over(mouseX, mouseY, 756f, 134f, 94f, 22f)) {
            sortOpen = true;
            return;
        }
        if (over(mouseX, mouseY, VIEW_X, TOOLBAR_Y, 22f, TOOLBAR_H)) {
            ClientSettings.get().moduleView.setIndex(listView() ? 0 : 1);
            ClientSettings.get().save();
            scroll = scrollTarget = 0f;
            return;
        }
        float[] tabs = tabLayout();
        for (int i = 0; i < TABS.length; i++) {
            if (over(mouseX, mouseY, tabs[1 + i * 2], TOOLBAR_Y, tabs[2 + i * 2], TOOLBAR_H)) {
                category = TABS[i];
                scrollTarget = 0f;
                searchFocused = false;
                return;
            }
        }
        searchFocused = over(mouseX, mouseY, CONTENT_X, TOOLBAR_Y, tabs[0] - 6f - CONTENT_X, TOOLBAR_H);
        if (searchFocused || !over(mouseX, mouseY, CONTENT_X, GRID_TOP, CONTENT_RIGHT - CONTENT_X, GRID_BOTTOM - GRID_TOP)) {
            return;
        }
        List<Module> modules = visibleModules();
        boolean list = listView();
        for (int i = 0; i < modules.size(); i++) {
            float[] cell = cell(i);
            float cardX = cell[0], cardY = cell[1], cardW = cell[2], cardH = cell[3];
            if (!over(mouseX, mouseY, cardX, cardY, cardW, cardH)) {
                continue;
            }
            Module module = modules.get(i);
            boolean heart = list ? over(mouseX, mouseY, cardX + cardW - 80f, cardY + 6f, 18f, 18f) : over(mouseX, mouseY, cardX + cardW - 24f, cardY + 6f, 18f, 18f);
            boolean gear = list ? over(mouseX, mouseY, cardX + cardW - 58f, cardY + 6.5f, 17f, 17f) : over(mouseX, mouseY, cardX + cardW - 58f, cardY + cardH - 27f, 17f, 17f);
            if (heart) {
                module.setFavorite(!module.isFavorite());
            } else if ((!module.getSettings().isEmpty() || module instanceof HudModule) && gear) {
                openOptions(module);
            } else {
                module.toggle();
            }
            return;
        }
    }

    private void clickCosmetics(int mouseX, int mouseY) {
        CosmeticsManager cosmetics = AviraClient.getInstance.getCosmeticsManager;
        float panelW = CAPES_X - CONTENT_X - 14f;
        float tabW = cosmeticTabWidth();
        for (int i = 0; i < COSMETIC_TABS.length; i++) {
            if (over(mouseX, mouseY, CAPES_X + i * tabW, COSMETIC_TAB_Y, tabW, COSMETIC_TAB_H)) {
                cosmeticTab = i;
                scroll = scrollTarget = 0f;
                if (i == EMOTE_TAB) {
                    previewYaw = 20f;
                }
                return;
            }
        }
        if (cosmeticTab == EMOTE_TAB) {
            clickEmotes(mouseX, mouseY, panelW);
            return;
        }
        Cosmetic.Type type = cosmeticType();
        if (type == null && over(mouseX, mouseY, CONTENT_X + 8f, 466f, panelW - 16f, 20f)) {
            cosmetics.setClothCape(!cosmetics.isClothCape());
            return;
        }
        boolean wearing = type == null ? cosmetics.getEquippedCape() != null : cosmetics.getEquipped(type) != null;
        if (wearing && over(mouseX, mouseY, CONTENT_X + panelW / 2f - 36f, 442f, 72f, 20f)) {
            if (type == null) {
                cosmetics.equip(null);
            } else {
                cosmetics.unequip(type);
            }
            return;
        }
        if (over(mouseX, mouseY, CONTENT_X, OPTIONS_TOP, panelW, 290f)) {
            rotatingPreview = true;
            lastDragX = mouseX;
            return;
        }
        if (!over(mouseX, mouseY, CAPES_X, OPTIONS_TOP, CONTENT_RIGHT - CAPES_X, GRID_BOTTOM - OPTIONS_TOP)) {
            return;
        }
        if (type != null) {
            List<Cosmetic> items = cosmetics.getCosmetics(type);
            for (int i = 0; i < items.size(); i++) {
                float cardX = CAPES_X + (i % 4) * (CAPE_W + CAPE_GAP);
                float cardY = OPTIONS_TOP + (i / 4) * (CAPE_H + CAPE_GAP) - scroll;
                if (over(mouseX, mouseY, cardX, cardY, CAPE_W, CAPE_H)) {
                    cosmetics.toggle(items.get(i));
                    previewYaw = type == Cosmetic.Type.WINGS ? 160f : 20f;
                    return;
                }
            }
            return;
        }
        List<Cape> capes = cosmetics.getCapes();
        for (int i = 0; i < capes.size(); i++) {
            float cardX = CAPES_X + (i % 4) * (CAPE_W + CAPE_GAP);
            float cardY = OPTIONS_TOP + (i / 4) * (CAPE_H + CAPE_GAP) - scroll;
            if (over(mouseX, mouseY, cardX, cardY, CAPE_W, CAPE_H)) {
                Cape cape = capes.get(i);
                cosmetics.equip(cosmetics.getEquippedCape() == cape ? null : cape);
                previewYaw = 160f;
                return;
            }
        }
    }

    private void clickEmotes(int mouseX, int mouseY, float panelW) {
        Emote shown = shownEmote();
        if (over(mouseX, mouseY, CONTENT_X + panelW / 2f - 74f, 436f, 96f, 20f)) {
            EmoteManager.toggleWheel(shown);
            return;
        }
        if (over(mouseX, mouseY, CONTENT_X + panelW / 2f + 26f, 436f, 48f, 20f)) {
            if (mc.thePlayer != null) {
                mc.displayGuiScreen(null);
                EmoteManager.play(shown);
            }
            return;
        }
        if (over(mouseX, mouseY, CONTENT_X, OPTIONS_TOP, panelW, 270f)) {
            rotatingPreview = true;
            lastDragX = mouseX;
            return;
        }
        if (!over(mouseX, mouseY, CAPES_X, OPTIONS_TOP, CONTENT_RIGHT - CAPES_X, GRID_BOTTOM - OPTIONS_TOP)) {
            return;
        }
        List<Emote> all = Emotes.all();
        for (int i = 0; i < all.size(); i++) {
            float cardX = CAPES_X + (i % 4) * (CAPE_W + CAPE_GAP);
            float cardY = OPTIONS_TOP + (i / 4) * (EMOTE_H + CAPE_GAP) - scroll;
            if (over(mouseX, mouseY, cardX, cardY, CAPE_W, EMOTE_H)) {
                EmoteManager.preview(all.get(i));
                return;
            }
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (draggingSlider != null) {
            draggingSlider.setProgress((mouseX - sliderLeft) / sliderWidth);
        }
        if (draggingHue != null) {
            draggingHue.setHue(Math.max(0f, Math.min(1f, (mouseX - hueLeft) / hueWidth)));
        }
        if (rotatingPreview) {
            previewYaw += (mouseX - lastDragX) * 2.5f;
            lastDragX = mouseX;
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        if (draggingSlider == ClientSettings.get().windowSize) {
            initGui();
        }
        if (draggingSlider != null && page == Page.SETTINGS) {
            ClientSettings.get().save();
        }
        draggingSlider = null;
        draggingHue = null;
        rotatingPreview = false;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && !sortOpen && !profileOpen) {
            scrollTarget += wheel > 0 ? -60f : 60f;
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (listeningKey != null) {
            if (keyCode == Keyboard.KEY_BACK || keyCode == Keyboard.KEY_DELETE) {
                listeningKey.set(0);
            } else if (keyCode != Keyboard.KEY_ESCAPE && keyCode != Keyboard.KEY_NONE) {
                listeningKey.set(keyCode);
            }
            listeningKey = null;
            return;
        }
        if (editingText != null) {
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER || keyCode == Keyboard.KEY_ESCAPE) {
                editingText = null;
            } else if (keyCode == Keyboard.KEY_BACK) {
                String value = editingText.get();
                editingText.set(value.isEmpty() ? value : value.substring(0, value.length() - 1));
            } else if (GuiScreen.isKeyComboCtrlV(keyCode)) {
                editingText.set(editingText.get() + ChatAllowedCharacters.filterAllowedCharacters(GuiScreen.getClipboardString()));
            } else if (ChatAllowedCharacters.isAllowedCharacter(typedChar)) {
                editingText.set(editingText.get() + typedChar);
            }
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (profileOpen) {
                profileOpen = false;
            } else if (sortOpen) {
                sortOpen = false;
            } else if (selected != null) {
                openOptions(null);
            } else if (searchFocused) {
                searchFocused = false;
            } else {
                mc.displayGuiScreen(parent);
            }
            return;
        }
        if (!searchFocused || page != Page.MODULES || selected != null) {
            return;
        }
        if (keyCode == Keyboard.KEY_BACK) {
            if (!query.isEmpty()) {
                query = query.substring(0, query.length() - 1);
            }
        } else if (ChatAllowedCharacters.isAllowedCharacter(typedChar) && query.length() < 32) {
            query += typedChar;
        }
        scrollTarget = 0f;
    }

    private void switchPage(Page next) {
        if (page != next) {
            page = next;
            scroll = scrollTarget = 0f;
            sortOpen = false;
            searchFocused = false;
        }
    }

    private void openOptions(Module module) {
        selected = module;
        listeningKey = null;
        editingText = null;
        scroll = scrollTarget = 0f;
    }

    private List<Module> visibleModules() {
        List<Module> modules = new ArrayList<Module>();
        String needle = query.trim().toLowerCase(Locale.ROOT);
        for (Module module : AviraClient.getInstance.getModuleManager.getModules()) {
            if (category != null && module.getCategory() != category) {
                continue;
            }
            if (needle.isEmpty() || module.getName().toLowerCase(Locale.ROOT).contains(needle)
                    || module.getDescription().toLowerCase(Locale.ROOT).contains(needle)) {
                modules.add(module);
            }
        }
        Collections.sort(modules, new Comparator<Module>() {
            @Override
            public int compare(Module a, Module b) {
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
        if (sort == 1) {
            Collections.reverse(modules);
        } else if (sort == 2 || sort == 3) {
            final boolean favorites = sort == 2;
            Collections.sort(modules, new Comparator<Module>() {
                @Override
                public int compare(Module a, Module b) {
                    boolean x = favorites ? a.isFavorite() : a.isEnabled();
                    boolean y = favorites ? b.isFavorite() : b.isEnabled();
                    return x == y ? 0 : x ? -1 : 1;
                }
            });
        }
        return modules;
    }

    private float anim(String key, boolean target) {
        return anim2(key, target ? 1f : 0f);
    }

    private float anim2(String key, float target) {
        Float value = anims.get(key);
        float next = Widgets.approach(value == null ? target : value, target, delta, 14f);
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
        lines.add(line);
        return lines;
    }
}
