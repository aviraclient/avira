package avira.screens.modern;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import avira.AviraClient;
import avira.ClientSettings;
import avira.modules.impl.MenuBlurModule;
import avira.profiles.ProfileManager;
import avira.screens.hud.HudEditorScreen;
import avira.screens.menu.ClientMenuScreen;
import avira.screens.profiles.ProfilesScreen;
import avira.ui.AviraScreen;
import avira.ui.Style;
import avira.ui.Theme;
import avira.ui.Widgets;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icons;
import avira.ui.render.ImageTexture;
import avira.ui.render.RenderUtil;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.util.ResourceLocation;

public class ModernMenu extends AviraScreen {

    public enum Tab {
        MODS("Mods"), COSMETICS("Cosmetics"), EMOTES("Emotes"), SETTINGS("Settings");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    static final int TEXT = 0xFFF4F5F8;
    static final int TEXT2 = 0xFFB3B6BF;
    static final int TEXT3 = 0xFF7B7F89;
    static final int SURFACE = 0xFF17181C;
    static final int SURFACE_HOVER = 0xFF1C1D22;
    static final int SURFACE_SELECTED = 0xFF212228;
    static final int CARD = 0xFF131418;
    static final int WELL = 0xFF0C0D10;
    static final int LINE = 0x14FFFFFF;
    static final int LINE2 = 0x26FFFFFF;

    static final float WIN_X = 64f, WIN_Y = 32f, WIN_W = 832f, WIN_H = 476f;
    static final float RIGHT = WIN_X + WIN_W;
    static final float BODY_TOP = WIN_Y + 70f;
    static final float BODY_BOTTOM = WIN_Y + WIN_H - 14f;
    static final float RAIL_X = WIN_X + 12f, RAIL_W = 54f, RAIL_ITEM = 44f, RAIL_GAP = 4f;

    private static final float TABS_W = 4f * 90f + 8f, TABS_H = 34f, TABS_Y = WIN_Y + 17f;
    private static final float PROFILE_W = 132f, PROFILE_H = 32f, PROFILE_ROW = 24f;
    private static final int PROFILE_ROWS = 8;
    private static final float MIN_PIXELS_PER_UNIT = 1.15f;

    private static final ResourceLocation LOGO = new ResourceLocation("aviraclient/images/logo.png");
    private static final ResourceLocation BACKGROUND = new ResourceLocation("aviraclient/images/mainmenu_bg.png");
    private static final int[] MARK_AREA = { 395, 335, 460, 395 };
    private static ImageTexture mark;
    private static ImageTexture wallpaper;
    private static boolean imagesLoaded;

    final GuiScreen parent;
    Tab tab;
    float delta;
    private final Map<String, Float> anims = new HashMap<String, Float>();
    private final MenuPage[] pages;
    private boolean profileOpen;
    private ShaderGroup blur;

    public ModernMenu(GuiScreen parent, Tab tab) {
        this.parent = parent;
        this.tab = tab;
        this.pages = new MenuPage[] { new ModsPage(this), new CosmeticsPage(this), new EmotesPage(this), new ClientPage(this) };
    }

    public static GuiScreen select(GuiScreen screen) {
        if (screen instanceof ClientMenuScreen && Style.modern()) {
            ClientMenuScreen legacy = (ClientMenuScreen) screen;
            ClientMenuScreen.Page page = legacy.getPage();
            Tab tab = page == ClientMenuScreen.Page.COSMETICS ? Tab.COSMETICS : page == ClientMenuScreen.Page.SETTINGS ? Tab.SETTINGS : Tab.MODS;
            return new ModernMenu(legacy.getParent(), tab);
        }
        if (screen instanceof ModernMenu && Style.legacy()) {
            ModernMenu modern = (ModernMenu) screen;
            ClientMenuScreen.Page page = modern.tab == Tab.SETTINGS ? ClientMenuScreen.Page.SETTINGS
                    : modern.tab == Tab.MODS ? ClientMenuScreen.Page.MODULES : ClientMenuScreen.Page.COSMETICS;
            return new ClientMenuScreen(modern.parent, page);
        }
        return screen;
    }

    @Override
    public void initGui() {
        super.initGui();
        float windowScale = ClientSettings.get().windowSize.get() / 100f;
        u *= Math.max(windowScale, Math.min(1f, MIN_PIXELS_PER_UNIT / (u * scaleFactor)));
        Icons.load();
        Keyboard.enableRepeatEvents(true);
        if (!imagesLoaded) {
            ImageTexture sheet = ImageTexture.load(LOGO);
            mark = sheet == null ? null : sheet.crop(MARK_AREA[0], MARK_AREA[1], MARK_AREA[2], MARK_AREA[3]);
            wallpaper = ImageTexture.load(BACKGROUND);
            imagesLoaded = true;
        }
        enableBlur();
        page().open();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        disableBlur();
        AviraClient.getInstance.getModuleManager.save();
        ClientSettings.get().save();
    }

    private void enableBlur() {
        EntityRenderer renderer = mc.entityRenderer;
        if (blur != null || renderer == null || mc.theWorld == null || !OpenGlHelper.shadersSupported || renderer.getShaderGroup() != null) {
            return;
        }
        MenuBlurModule menuBlur = AviraClient.getInstance.getModuleManager.get(MenuBlurModule.class);
        if (menuBlur != null && menuBlur.isEnabled()) {
            return;
        }
        renderer.loadClientShader(new ResourceLocation("shaders/post/avira_menu_blur_2.json"));
        blur = renderer.getShaderGroup();
    }

    private void disableBlur() {
        EntityRenderer renderer = mc.entityRenderer;
        if (blur != null && renderer != null && renderer.getShaderGroup() == blur) {
            renderer.stopUseShader();
        }
        blur = null;
    }

    MenuPage page() {
        return pages[tab.ordinal()];
    }

    void switchTab(Tab next) {
        if (tab != next) {
            page().close();
            tab = next;
            page().open();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        delta = frameDelta();
        float opened = appear(0f, 260f);
        drawBackdrop(opened);
        RenderUtil.setOpacity(opened);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0f, (1f - opened) * 14f * u, 0f);
        drawWindow();
        int pageX = profileOpen ? -9999 : mouseX;
        int pageY = profileOpen ? -9999 : mouseY;
        drawHeader(pageX, pageY);
        page().draw(pageX, pageY);
        drawProfileMenu(mouseX, mouseY);
        GlStateManager.popMatrix();
        RenderUtil.setOpacity(1f);
    }

    private void drawBackdrop(float opened) {
        if (mc.theWorld == null) {
            if (wallpaper != null) {
                float cover = Math.max(width / (float) wallpaper.getWidth(), height / (float) wallpaper.getHeight());
                float w = wallpaper.getWidth() * cover, h = wallpaper.getHeight() * cover;
                wallpaper.draw((width - w) / 2f, (height - h) / 2f, w, h, 0xFFFFFFFF);
            }
            RenderUtil.rect(0, 0, width, height, 0xC8060709);
            return;
        }
        float dim = ClientSettings.get().backgroundDim.get() / 100f * 0.75f;
        RenderUtil.rect(0, 0, width, height, RenderUtil.withAlpha(0x050608, dim * opened));
    }

    private void drawWindow() {
        float x = X(WIN_X), y = Y(WIN_Y), w = WIN_W * u, h = WIN_H * u, r = 22f * u;
        RenderUtil.shadow(x, y + 12f * u, w, h, r, 46f * u, 0x99000000);
        RenderUtil.roundedRectGradient(x, y, w, h, r, 0xF0121317, 0xF0121317, 0xF40C0D10, 0xF40C0D10);
        RenderUtil.roundedOutline(x, y, w, h, r, px(), 0x1FFFFFFF);
        RenderUtil.gradientH(x + r, y + px(), x + w / 2f, y + px() * 2f, 0x00FFFFFF, 0x26FFFFFF);
        RenderUtil.gradientH(x + w / 2f, y + px(), x + w - r, y + px() * 2f, 0x26FFFFFF, 0x00FFFFFF);
        RenderUtil.rect(X(WIN_X + 20f), Y(WIN_Y + 66f), X(RIGHT - 20f), Y(WIN_Y + 66f) + px(), LINE);
    }

    private void drawHeader(int mouseX, int mouseY) {
        float midY = WIN_Y + 34f;
        if (mark != null) {
            float size = 22f * u;
            float markH = size * mark.getHeight() / mark.getWidth();
            mark.draw(X(WIN_X + 26f), Y(midY) - markH / 2f, size, markH, 0xFFFFFFFF);
        }
        f(Face.SEMIBOLD, 11.5f).draw("AVIRA", X(WIN_X + 56f), Y(midY), TEXT, 0.42f, Align.LEFT);
        f(Face.REGULAR, 6.5f).draw(AviraClient.getInstance.getVersion, X(WIN_X + 56f), Y(midY + 11f), TEXT3, 0.06f, Align.LEFT);

        float tabsX = 480f - TABS_W / 2f;
        RenderUtil.roundedRect(X(tabsX), Y(TABS_Y), TABS_W * u, TABS_H * u, TABS_H / 2f * u, 0xFF16171B);
        RenderUtil.roundedOutline(X(tabsX), Y(TABS_Y), TABS_W * u, TABS_H * u, TABS_H / 2f * u, px(), LINE);
        float pill = anim2("tabs", tab.ordinal());
        float pillX = tabsX + 4f + pill * 90f;
        RenderUtil.shadow(X(pillX), Y(TABS_Y + 4f) + px(), 90f * u, (TABS_H - 8f) * u, (TABS_H - 8f) / 2f * u, 6f * u, 0x40000000);
        RenderUtil.roundedRect(X(pillX), Y(TABS_Y + 4f), 90f * u, (TABS_H - 8f) * u, (TABS_H - 8f) / 2f * u, 0xFFF1F2F5);
        AviraFont label = f(Face.SEMIBOLD, 8.5f);
        for (Tab t : Tab.values()) {
            float tx = tabsX + 4f + t.ordinal() * 90f;
            float hover = anim("tab." + t.ordinal(), over(mouseX, mouseY, tx, TABS_Y, 90f, TABS_H));
            float active = 1f - Math.min(1f, Math.abs(pill - t.ordinal()));
            int idle = RenderUtil.lerpColor(TEXT3, TEXT, hover);
            label.draw(t.label, X(tx + 45f), Y(TABS_Y + TABS_H / 2f), RenderUtil.lerpColor(idle, 0xFF111216, active), 0.03f, Align.CENTER);
        }

        float closeX = RIGHT - 38f, editX = RIGHT - 76f;
        iconButton("close", Icons.CLOSE, closeX, midY, mouseX, mouseY, 0xFFFF6B81);
        iconButton("edit", Icons.EDIT_HUD, editX, midY, mouseX, mouseY, Theme.ACCENT_SOFT);
        drawProfileChip(mouseX, mouseY);
    }

    private void iconButton(String key, ImageTexture icon, float centerX, float centerY, int mouseX, int mouseY, int hoverColor) {
        float hover = anim("btn." + key, over(mouseX, mouseY, centerX - 15f, centerY - 15f, 30f, 30f));
        RenderUtil.circle(X(centerX), Y(centerY), 15f * u, RenderUtil.lerpColor(0xFF17181C, 0xFF222329, hover));
        RenderUtil.ring(X(centerX), Y(centerY), 15f * u, 1f, RenderUtil.lerpColor(LINE, LINE2, hover));
        Icons.draw(icon, X(centerX), Y(centerY), 14f * u, RenderUtil.lerpColor(TEXT2, hoverColor, hover));
    }

    private float profileX() {
        return RIGHT - 98f - PROFILE_W;
    }

    private void drawProfileChip(int mouseX, int mouseY) {
        float x = profileX(), y = WIN_Y + 34f - PROFILE_H / 2f;
        float hover = anim("profile", profileOpen || over(mouseX, mouseY, x, y, PROFILE_W, PROFILE_H));
        RenderUtil.roundedRect(X(x), Y(y), PROFILE_W * u, PROFILE_H * u, PROFILE_H / 2f * u, RenderUtil.lerpColor(0xFF17181C, 0xFF1F2026, hover));
        RenderUtil.roundedOutline(X(x), Y(y), PROFILE_W * u, PROFILE_H * u, PROFILE_H / 2f * u, px(), RenderUtil.lerpColor(LINE, Theme.accent(0x66), hover));
        RenderUtil.circle(X(x + 16f), Y(y + PROFILE_H / 2f), 10f * u, Theme.accent(0x33));
        Icons.draw(Icons.PROFILES, X(x + 16f), Y(y + PROFILE_H / 2f), 11f * u, Theme.ACCENT_SOFT);
        f(Face.REGULAR, 5.8f).draw("PROFILE", X(x + 32f), Y(y + 10.5f), TEXT3, 0.14f, Align.LEFT);
        AviraFont name = f(Face.SEMIBOLD, 7.8f);
        name.draw(fit(name, ProfileManager.get().active(), (PROFILE_W - 56f) * u), X(x + 32f), Y(y + 21f), TEXT, 0f, Align.LEFT);
        Icons.draw(Icons.EXPAND, X(x + PROFILE_W - 14f), Y(y + PROFILE_H / 2f), 12f * u, TEXT3);
    }

    private List<ProfileManager.Profile> menuProfiles() {
        List<ProfileManager.Profile> all = ProfileManager.get().list();
        return all.size() > PROFILE_ROWS ? all.subList(0, PROFILE_ROWS) : all;
    }

    private void drawProfileMenu(int mouseX, int mouseY) {
        if (!profileOpen) {
            return;
        }
        List<ProfileManager.Profile> list = menuProfiles();
        float x = profileX(), y = WIN_Y + 34f + PROFILE_H / 2f + 6f;
        float h = (list.size() + 1) * PROFILE_ROW + 13f;
        RenderUtil.shadow(X(x), Y(y) + 6f * u, PROFILE_W * u, h * u, 12f * u, 22f * u, 0x80000000);
        RenderUtil.roundedRect(X(x), Y(y), PROFILE_W * u, h * u, 12f * u, 0xFC1A1B20);
        RenderUtil.roundedOutline(X(x), Y(y), PROFILE_W * u, h * u, 12f * u, px(), LINE2);
        String active = ProfileManager.get().active();
        AviraFont row = f(Face.REGULAR, 7.8f);
        for (int i = 0; i < list.size(); i++) {
            String name = list.get(i).getName();
            float rowY = y + 4f + i * PROFILE_ROW;
            boolean on = name.equals(active);
            float hover = anim("profileRow." + name, over(mouseX, mouseY, x + 4f, rowY, PROFILE_W - 8f, PROFILE_ROW));
            if (hover > 0.01f || on) {
                RenderUtil.roundedRect(X(x + 4f), Y(rowY), (PROFILE_W - 8f) * u, PROFILE_ROW * u, 8f * u,
                        on ? Theme.accent(0x2E) : RenderUtil.withAlpha(0xFFFFFF, 0.06f * hover));
            }
            row.draw(fit(row, name, (PROFILE_W - 40f) * u), X(x + 14f), Y(rowY + PROFILE_ROW / 2f), on ? TEXT : TEXT2, 0f, Align.LEFT);
            if (on) {
                RenderUtil.circle(X(x + PROFILE_W - 16f), Y(rowY + PROFILE_ROW / 2f), 3f * u, Theme.ACCENT);
            }
        }
        float lineY = y + 8f + list.size() * PROFILE_ROW;
        RenderUtil.rect(X(x + 10f), Y(lineY), X(x + PROFILE_W - 10f), Y(lineY) + px(), LINE);
        float manageY = lineY + 2f;
        float manage = anim("profileManage", over(mouseX, mouseY, x + 4f, manageY, PROFILE_W - 8f, PROFILE_ROW));
        if (manage > 0.01f) {
            RenderUtil.roundedRect(X(x + 4f), Y(manageY), (PROFILE_W - 8f) * u, PROFILE_ROW * u, 8f * u, RenderUtil.withAlpha(0xFFFFFF, 0.06f * manage));
        }
        row.draw("Manage profiles", X(x + 14f), Y(manageY + PROFILE_ROW / 2f), RenderUtil.lerpColor(TEXT2, TEXT, manage), 0f, Align.LEFT);
    }

    private boolean clickProfiles(int mouseX, int mouseY) {
        float x = profileX();
        if (profileOpen) {
            profileOpen = false;
            List<ProfileManager.Profile> list = menuProfiles();
            float y = WIN_Y + 34f + PROFILE_H / 2f + 6f;
            for (int i = 0; i < list.size(); i++) {
                if (over(mouseX, mouseY, x + 4f, y + 4f + i * PROFILE_ROW, PROFILE_W - 8f, PROFILE_ROW)) {
                    ProfileManager.get().load(list.get(i).getName());
                    click();
                    return true;
                }
            }
            float manageY = y + 10f + list.size() * PROFILE_ROW;
            if (over(mouseX, mouseY, x + 4f, manageY, PROFILE_W - 8f, PROFILE_ROW)) {
                click();
                mc.displayGuiScreen(new ProfilesScreen(this));
            }
            return true;
        }
        if (over(mouseX, mouseY, x, WIN_Y + 34f - PROFILE_H / 2f, PROFILE_W, PROFILE_H)) {
            profileOpen = true;
            click();
            return true;
        }
        return false;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        int y = mouseY - Math.round((1f - appear(0f, 260f)) * 14f * u);
        if (page().mousePressed(mouseX, y, mouseButton)) {
            return;
        }
        if (mouseButton != 0) {
            return;
        }
        if (clickProfiles(mouseX, y)) {
            return;
        }
        if (over(mouseX, y, RIGHT - 53f, WIN_Y + 19f, 30f, 30f)) {
            click();
            mc.displayGuiScreen(parent);
            return;
        }
        if (over(mouseX, y, RIGHT - 91f, WIN_Y + 19f, 30f, 30f)) {
            click();
            mc.displayGuiScreen(parent instanceof HudEditorScreen ? parent : new HudEditorScreen());
            return;
        }
        float tabsX = 480f - TABS_W / 2f;
        for (Tab t : Tab.values()) {
            if (over(mouseX, y, tabsX + 4f + t.ordinal() * 90f, TABS_Y, 90f, TABS_H)) {
                if (t != tab) {
                    click();
                }
                switchTab(t);
                return;
            }
        }
        page().click(mouseX, y);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        page().drag(mouseX, mouseY);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        page().release();
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && !profileOpen) {
            int mouseX = Mouse.getEventX() * width / mc.displayWidth;
            int mouseY = height - Mouse.getEventY() * height / mc.displayHeight - 1;
            page().wheel(mouseX, mouseY, wheel > 0 ? -1 : 1);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (page().key(typedChar, keyCode)) {
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (profileOpen) {
                profileOpen = false;
            } else {
                mc.displayGuiScreen(parent);
            }
            return;
        }
        if (keyCode == Keyboard.KEY_TAB) {
            Tab[] tabs = Tab.values();
            switchTab(tabs[(tab.ordinal() + (isShiftKeyDown() ? tabs.length - 1 : 1)) % tabs.length]);
        }
    }

    void click() {
        if (ClientSettings.get().sounds.get()) {
            mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.0F));
        }
    }

    float X(float ref) {
        return cx(ref);
    }

    float Y(float ref) {
        return cy(ref);
    }

    float hair() {
        return px();
    }

    float u() {
        return u;
    }

    AviraFont f(Face face, float size) {
        return font(face, size);
    }

    boolean over(int mouseX, int mouseY, float refX, float refY, float refW, float refH) {
        return Widgets.inside(mouseX, mouseY, X(refX), Y(refY), refW * u, refH * u);
    }

    float anim(String key, boolean target) {
        return anim2(key, target ? 1f : 0f);
    }

    float anim2(String key, float target) {
        Float value = anims.get(key);
        float next = Widgets.approach(value == null ? target : value, target, delta, 16f);
        anims.put(key, next);
        return next;
    }

    void clip(float refX, float refY, float refW, float refH) {
        RenderUtil.scissor(X(refX), Y(refY) + (1f - appear(0f, 260f)) * 14f * u, refW * u, refH * u);
    }

    void unclip() {
        RenderUtil.endScissor();
    }

    static String fit(AviraFont font, String text, float maxWidth) {
        if (font.getWidth(text, 0f) <= maxWidth) {
            return text;
        }
        String cut = text;
        while (cut.length() > 1 && font.getWidth(cut + "...", 0f) > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut.trim() + "...";
    }

    static List<String> wrap(String text, AviraFont font, float maxWidth) {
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

    void toggle(float refX, float refY, float refW, float refH, float on) {
        float x = X(refX), y = Y(refY), w = refW * u, h = refH * u;
        RenderUtil.roundedRect(x, y, w, h, h / 2f, RenderUtil.lerpColor(0xFF2A2B31, Theme.ACCENT, on));
        float knob = h - h * 0.24f;
        float inset = (h - knob) / 2f;
        float knobX = x + inset + (w - knob - inset * 2f) * on;
        RenderUtil.circle(knobX + knob / 2f, y + h / 2f + h * 0.05f, knob / 2f + h * 0.04f, 0x40000000);
        RenderUtil.circle(knobX + knob / 2f, y + h / 2f, knob / 2f, 0xFFFFFFFF);
    }

    void button(String key, float refX, float refY, float refW, float refH, String label, boolean primary, boolean enabled, int mouseX, int mouseY) {
        float hover = anim("button." + key, enabled && over(mouseX, mouseY, refX, refY, refW, refH));
        int fill;
        if (!enabled) {
            fill = 0xFF1A1B1F;
        } else if (primary) {
            fill = RenderUtil.lerpColor(Theme.ACCENT, Theme.ACCENT_SOFT, hover * 0.35f);
        } else {
            fill = RenderUtil.lerpColor(0xFF202127, 0xFF2A2B32, hover);
        }
        RenderUtil.roundedRect(X(refX), Y(refY), refW * u, refH * u, refH / 2f * u, fill);
        if (!primary || !enabled) {
            RenderUtil.roundedOutline(X(refX), Y(refY), refW * u, refH * u, refH / 2f * u, px(), LINE);
        }
        int color = !enabled ? TEXT3 : primary ? 0xFF140A12 : TEXT;
        f(Face.SEMIBOLD, 7.8f).draw(label, X(refX + refW / 2f), Y(refY + refH / 2f), color, 0.03f, Align.CENTER);
    }

    void card(float refX, float refY, float refW, float refH, float radius, int fill) {
        RenderUtil.roundedRect(X(refX), Y(refY), refW * u, refH * u, radius * u, fill);
        RenderUtil.roundedOutline(X(refX), Y(refY), refW * u, refH * u, radius * u, px(), LINE);
    }

    void caps(String text, float refX, float refY, int color) {
        f(Face.SEMIBOLD, 6f).draw(text, X(refX), Y(refY), color, 0.16f, Align.LEFT);
    }

    void chip(String text, float refX, float refY, int color) {
        AviraFont font = f(Face.SEMIBOLD, 5.6f);
        float w = font.getWidth(text, 0.12f) + 10f * u;
        RenderUtil.roundedRect(X(refX), Y(refY), w, 12f * u, 6f * u, RenderUtil.withAlpha(color & 0xFFFFFF, 0.2f));
        font.draw(text, X(refX) + w / 2f, Y(refY + 6f), color, 0.12f, Align.CENTER);
    }

    void scrollbar(float refX, float top, float bottom, float scroll, float maxScroll) {
        if (maxScroll <= 0f) {
            return;
        }
        float track = bottom - top;
        float thumb = Math.max(28f, track * track / (track + maxScroll));
        float thumbY = top + (track - thumb) * (scroll / maxScroll);
        RenderUtil.roundedRect(X(refX), Y(thumbY), 3f * u, thumb * u, 1.5f * u, 0x33FFFFFF);
    }

    void drawRail(String key, String[] labels, ImageTexture[] icons, int active, int mouseX, int mouseY) {
        float indicator = anim2(key + ".rail", active);
        float iy = BODY_TOP + indicator * (RAIL_ITEM + RAIL_GAP);
        RenderUtil.roundedRect(X(RAIL_X), Y(iy), RAIL_W * u, RAIL_ITEM * u, 12f * u, Theme.accent(0x2B));
        RenderUtil.roundedOutline(X(RAIL_X), Y(iy), RAIL_W * u, RAIL_ITEM * u, 12f * u, px(), Theme.accent(0x4D));
        AviraFont label = f(Face.SEMIBOLD, 5.6f);
        for (int i = 0; i < labels.length; i++) {
            float top = BODY_TOP + i * (RAIL_ITEM + RAIL_GAP);
            boolean on = i == active;
            float hover = anim(key + ".rail." + i, !on && over(mouseX, mouseY, RAIL_X, top, RAIL_W, RAIL_ITEM));
            if (hover > 0.01f) {
                RenderUtil.roundedRect(X(RAIL_X), Y(top), RAIL_W * u, RAIL_ITEM * u, 12f * u, RenderUtil.withAlpha(0xFFFFFF, 0.05f * hover));
            }
            int color = on ? Theme.ACCENT_SOFT : RenderUtil.lerpColor(TEXT3, TEXT, hover);
            Icons.draw(icons[i], X(RAIL_X + RAIL_W / 2f), Y(top + 16f), 15f * u, color);
            label.draw(labels[i], X(RAIL_X + RAIL_W / 2f), Y(top + 33f), on ? TEXT : RenderUtil.lerpColor(TEXT3, TEXT2, hover), 0.04f, Align.CENTER);
        }
        RenderUtil.rect(X(RAIL_X + RAIL_W + 10f), Y(BODY_TOP), X(RAIL_X + RAIL_W + 10f) + px(), Y(BODY_BOTTOM), LINE);
    }

    int railAt(int count, int mouseX, int mouseY) {
        for (int i = 0; i < count; i++) {
            if (over(mouseX, mouseY, RAIL_X, BODY_TOP + i * (RAIL_ITEM + RAIL_GAP), RAIL_W, RAIL_ITEM)) {
                return i;
            }
        }
        return -1;
    }

    static final class Scroll {
        float value, target;

        float update(float content, float view, float delta) {
            float max = Math.max(0f, content - view);
            target = Math.max(0f, Math.min(target, max));
            value = Widgets.approach(value, target, delta, 18f);
            return max;
        }

        void by(float amount) {
            target += amount;
        }

        void reset() {
            value = target = 0f;
        }
    }
}
