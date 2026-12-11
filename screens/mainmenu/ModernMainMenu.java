package avira.screens.mainmenu;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.Sys;
import org.lwjgl.input.Keyboard;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;

import avira.AviraClient;
import avira.screens.menu.ClientMenuScreen;
import avira.screens.profiles.ProfilesScreen;
import avira.ui.Style;
import avira.ui.Theme;
import avira.ui.Widgets;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icon;
import avira.ui.render.Icons;
import avira.ui.render.ImageTexture;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.util.ResourceLocation;

public class ModernMainMenu extends AviraMainMenu {

    private static final ResourceLocation BACKGROUND = new ResourceLocation("aviraclient/images/mainmenu_bg.png");
    private static final ResourceLocation LOGO = new ResourceLocation("aviraclient/images/logo.png");
    private static final ResourceLocation CHANGELOG = new ResourceLocation("aviraclient/changelog.txt");
    private static final int[] MARK_AREA = { 395, 335, 460, 395 };

    private static final String DISCORD_URL = "https://discord.gg/eXpBwZJzem";
    private static final String YOUTUBE_URL = "https://www.youtube.com/@aviraclient";

    private static final String[] LABELS = { "Singleplayer", "Multiplayer", "Mods", "Profiles", "Settings", "Quit" };
    private static final float LEFT = 64f, NAV_TOP = 200f, ITEM_H = 34f, ITEM_GAP = 4f, ITEM_W = 250f;
    private static final float CARD_W = 268f;
    private static final int INK = 0x07080A;

    private static ImageTexture background;
    private static ImageTexture mark;
    private static List<Changelog.Release> releases;
    private static ResourceLocation skin;
    private static boolean loaded;
    private static boolean introPlayed;

    private final ImageTexture[] icons = new ImageTexture[LABELS.length];
    private final float[] hover = new float[LABELS.length];
    private float pill = -1f;
    private float discordHover, youtubeHover;
    private int focused;
    private int lastMouseX = -1, lastMouseY = -1;
    private boolean pointerMode;

    private long openedAt;
    private boolean playIntro;
    private long lastFrame;
    private float parallaxX, parallaxY;
    private float u;
    private int scaleFactor;

    public static GuiScreen select(GuiScreen screen) {
        if (!(screen instanceof AviraMainMenu)) {
            return screen;
        }
        boolean modern = screen instanceof ModernMainMenu;
        if (Style.modern() && !modern) {
            return new ModernMainMenu();
        }
        if (Style.legacy() && modern) {
            return new AviraMainMenu();
        }
        return screen;
    }

    @Override
    public void initGui() {
        scaleFactor = new ScaledResolution(mc).getScaleFactor();
        u = Math.min(width / 960f, height / 540f);
        if (openedAt == 0L) {
            openedAt = Minecraft.getSystemTime();
            playIntro = !introPlayed;
            introPlayed = true;
        }
        if (!loaded) {
            background = ImageTexture.load(BACKGROUND);
            ImageTexture sheet = ImageTexture.load(LOGO);
            mark = sheet == null ? null : sheet.crop(MARK_AREA[0], MARK_AREA[1], MARK_AREA[2], MARK_AREA[3]);
            Icons.load();
            releases = Changelog.load(CHANGELOG);
            loadSkin();
            loaded = true;
        }
        icons[0] = Icons.SINGLEPLAYER;
        icons[1] = Icons.MULTIPLAYER;
        icons[2] = Icons.MODULES_LARGE;
        icons[3] = Icons.PROFILES;
        icons[4] = Icons.SETTINGS;
        icons[5] = Icons.QUIT;
        buttonList.clear();
    }

    private void loadSkin() {
        GameProfile profile = mc.getSession().getProfile();
        if (profile.getId() == null) {
            skin = DefaultPlayerSkin.getDefaultSkinLegacy();
            return;
        }
        skin = DefaultPlayerSkin.getDefaultSkin(profile.getId());
        mc.getSkinManager().loadProfileTextures(profile, new SkinManager.SkinAvailableCallback() {
            @Override
            public void skinAvailable(MinecraftProfileTexture.Type type, ResourceLocation location, MinecraftProfileTexture texture) {
                if (type == MinecraftProfileTexture.Type.SKIN) {
                    skin = location;
                }
            }
        }, false);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        long now = Minecraft.getSystemTime();
        float delta = lastFrame == 0L ? 0f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        if (mouseX != lastMouseX || mouseY != lastMouseY) {
            boolean moved = lastMouseX != -1;
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            int over = itemAt(mouseX, mouseY);
            if (over >= 0 && moved) {
                focused = over;
                pointerMode = true;
            }
        }
        float follow = Math.min(1f, delta * 2.2f);
        parallaxX += (mouseX / (float) width - 0.5f - parallaxX) * follow;
        parallaxY += (mouseY / (float) height - 0.5f - parallaxY) * follow;

        RenderUtil.setOpacity(intro(0f, 900f));
        drawBackground();
        RenderUtil.setOpacity(intro(200f, 700f));
        drawBrand();
        drawAccount();
        drawSocial(mouseX, mouseY, delta);
        drawFooter();
        RenderUtil.setOpacity(1f);
        drawNav(mouseX, mouseY, delta);
        RenderUtil.setOpacity(intro(450f, 700f));
        drawNews();
        RenderUtil.setOpacity(1f);
    }

    private void drawBackground() {
        if (background != null) {
            float zoom = 1.06f + 0.025f * (float) Math.sin(Minecraft.getSystemTime() / 9000.0);
            float cover = Math.max(width / (float) background.getWidth(), height / (float) background.getHeight()) * zoom;
            float w = background.getWidth() * cover;
            float h = background.getHeight() * cover;
            float x = (width - w) / 2f - parallaxX * (w - width) * 0.5f;
            float y = (height - h) / 2f - parallaxY * (h - height) * 0.5f;
            background.draw(x, y, w, h, 0xFFFFFFFF);
        } else {
            RenderUtil.gradientV(0, 0, width, height, 0xFF15121C, 0xFF07080A);
        }
        RenderUtil.rect(0, 0, width, height, RenderUtil.withAlpha(INK, 0.34f));
        RenderUtil.gradientH(0, 0, width * 0.62f, height, RenderUtil.withAlpha(INK, 0.94f), RenderUtil.withAlpha(INK, 0f));
        RenderUtil.gradientV(0, height * 0.55f, width, height, RenderUtil.withAlpha(INK, 0f), RenderUtil.withAlpha(INK, 0.8f));
        RenderUtil.gradientV(0, 0, width, height * 0.18f, RenderUtil.withAlpha(INK, 0.5f), RenderUtil.withAlpha(INK, 0f));
    }

    private void drawBrand() {
        float lift = (1f - intro(150f, 800f)) * 8f * u;
        float markSize = 30f * u;
        float baseY = y(112f) + lift;
        if (mark != null) {
            float markH = markSize * mark.getHeight() / mark.getWidth();
            mark.draw(x(LEFT), baseY - markH / 2f, markSize, markH, 0xFFFFFFFF);
        }
        font(Face.SEMIBOLD, 21f).draw("AVIRA", x(LEFT + 42f), baseY, 0xFFF7F7FA, 0.42f, Align.LEFT);
        font(Face.REGULAR, 8.5f).draw("Minecraft 1.8.9 PvP client", x(LEFT), y(144f) + lift, 0xFFB5B8C2, 0.02f, Align.LEFT);
    }

    private void drawNav(int mouseX, int mouseY, float delta) {
        float target = NAV_TOP + focused * (ITEM_H + ITEM_GAP);
        pill = pill < 0f ? target : Widgets.approach(pill, target, delta, 18f);
        float navIn = intro(300f, 600f);
        RenderUtil.setOpacity(navIn);
        float pillX = x(LEFT - 10f), pillW = (ITEM_W + 20f) * u;
        RenderUtil.roundedRect(pillX, y(pill), pillW, ITEM_H * u, 10f * u, Theme.accent(0x26));
        RenderUtil.roundedOutline(pillX, y(pill), pillW, ITEM_H * u, 10f * u, px(), Theme.accent(0x4D));
        RenderUtil.roundedRect(pillX + 6f * u, y(pill + ITEM_H * 0.28f), 2.5f * u, ITEM_H * 0.44f * u, 1.25f * u, Theme.ACCENT);
        AviraFont label = font(Face.REGULAR, 12.5f);
        for (int i = 0; i < LABELS.length; i++) {
            float itemIn = intro(330f + i * 60f, 520f);
            RenderUtil.setOpacity(itemIn);
            float shift = (1f - itemIn) * -14f;
            float top = NAV_TOP + i * (ITEM_H + ITEM_GAP);
            boolean on = i == focused;
            hover[i] = Widgets.approach(hover[i], on ? 1f : 0f, delta, 14f);
            float h = hover[i];
            float middle = y(top + ITEM_H / 2f);
            float slide = (shift + 4f * h) * u;
            int iconColor = RenderUtil.lerpColor(0xFF9FA3AE, Theme.ACCENT_SOFT, h);
            Icons.draw(icons[i], x(LEFT + 10f) + slide, middle, 15f * u, iconColor);
            label.draw(LABELS[i], x(LEFT + 32f) + slide, middle, RenderUtil.lerpColor(0xFFD9DBE1, 0xFFFFFFFF, h), 0.01f, Align.LEFT);
            if (h > 0.01f) {
                RenderUtil.setOpacity(itemIn * h);
                Icons.draw(Icons.CHEVRON, x(LEFT + ITEM_W - 4f) + (1f - h) * -6f * u, middle, 13f * u, 0xFFFFFFFF);
            }
        }
        RenderUtil.setOpacity(1f);
        if (pointerMode && itemAt(mouseX, mouseY) < 0) {
            pointerMode = false;
        }
    }

    private void drawAccount() {
        String name = mc.getSession().getUsername();
        AviraFont nameFont = font(Face.SEMIBOLD, 9.5f);
        AviraFont rankFont = font(Face.REGULAR, 7.5f);
        float h = 34f * u;
        float textW = Math.max(nameFont.getWidth(name, 0f), rankFont.getWidth("Premium", 0.04f));
        float w = 44f * u + textW + 16f * u;
        float x = width - 24f * u - w;
        float y = 24f * u;
        RenderUtil.shadow(x, y + 3f * u, w, h, h / 2f, 12f * u, 0x4D000000);
        RenderUtil.roundedRect(x, y, w, h, h / 2f, 0xC20E0F13);
        RenderUtil.roundedOutline(x, y, w, h, h / 2f, px(), 0x1FFFFFFF);
        float head = 22f * u;
        float headX = x + 6f * u, headY = y + (h - head) / 2f;
        RenderUtil.roundedRect(headX - px(), headY - px(), head + 2f * px(), head + 2f * px(), 6f * u, Theme.accent(0x80));
        mc.getTextureManager().bindTexture(skin);
        RenderUtil.textureRegion(headX, headY, head, head, 8f / 64f, 8f / 64f, 16f / 64f, 16f / 64f, 0xFFFFFFFF);
        RenderUtil.textureRegion(headX, headY, head, head, 40f / 64f, 8f / 64f, 48f / 64f, 16f / 64f, 0xFFFFFFFF);
        nameFont.draw(name, x + 36f * u, y + h / 2f - 5f * u, 0xFFF7F7FA, 0f, Align.LEFT);
        rankFont.draw("Premium", x + 36f * u, y + h / 2f + 6f * u, Theme.ACCENT_SOFT, 0.04f, Align.LEFT);
    }

    private void drawSocial(int mouseX, int mouseY, float delta) {
        float size = 28f * u;
        float cy = height - 30f * u;
        float youtubeX = width - 30f * u, discordX = youtubeX - size - 8f * u;
        discordHover = Widgets.approach(discordHover, overCircle(mouseX, mouseY, discordX, cy, size) ? 1f : 0f, delta, 14f);
        youtubeHover = Widgets.approach(youtubeHover, overCircle(mouseX, mouseY, youtubeX, cy, size) ? 1f : 0f, delta, 14f);
        social(Icon.DISCORD, discordX, cy, size, discordHover);
        social(Icon.YOUTUBE, youtubeX, cy, size, youtubeHover);
    }

    private void social(Icon icon, float cx, float cy, float size, float h) {
        RenderUtil.circle(cx, cy, size / 2f, RenderUtil.lerpColor(0xB30E0F13, Theme.accent(0xCC), h));
        RenderUtil.ring(cx, cy, size / 2f, 1f, RenderUtil.lerpColor(0x26FFFFFF, Theme.ACCENT, h));
        icon.draw(cx, cy, size * 0.54f, RenderUtil.lerpColor(0xFFD9DBE1, 0xFFFFFFFF, h), 1.9f);
    }

    private void drawFooter() {
        AviraFont small = font(Face.REGULAR, 7.5f);
        small.draw("Avira Client " + AviraClient.getInstance.getVersion + "  -  Not affiliated with Mojang or Microsoft",
                x(LEFT), height - 30f * u, 0xFF8A8E99, 0.02f, Align.LEFT);
    }

    private void drawNews() {
        if (releases == null || releases.isEmpty()) {
            return;
        }
        Changelog.Release release = releases.get(0);
        AviraFont caps = font(Face.SEMIBOLD, 6.5f);
        AviraFont title = font(Face.SEMIBOLD, 15f);
        AviraFont date = font(Face.REGULAR, 7f);
        AviraFont entry = font(Face.REGULAR, 8f);
        float w = CARD_W * u;
        float pad = 16f * u;
        float textX = pad + 14f * u;
        float textW = w - textX - pad;
        List<List<String>> wrapped = new ArrayList<List<String>>();
        float body = 0f;
        int shown = 0;
        for (Changelog.Entry e : release.entries) {
            if (shown >= 6) {
                break;
            }
            List<String> lines = wrap(e.text, entry, textW);
            if (lines.size() > 3) {
                lines = lines.subList(0, 3);
            }
            wrapped.add(lines);
            body += lines.size() * 11f * u + 6f * u;
            shown++;
        }
        float h = 68f * u + body + 6f * u;
        float x = width - 24f * u - w;
        float y = Math.max(76f * u, (height - h) / 2f + 10f * u);
        float lift = (1f - intro(450f, 700f)) * 10f * u;
        y += lift;
        RenderUtil.shadow(x, y + 6f * u, w, h, 16f * u, 26f * u, 0x66000000);
        RenderUtil.roundedRect(x, y, w, h, 16f * u, 0xD60D0E11);
        RenderUtil.roundedOutline(x, y, w, h, 16f * u, px(), 0x1AFFFFFF);
        caps.draw("WHAT'S NEW", x + pad, y + 20f * u, 0xFF8A8E99, 0.2f, Align.LEFT);
        String version = release.version.isEmpty() ? "" : release.version;
        if (!version.isEmpty()) {
            float chipW = caps.getWidth(version, 0.1f) + 12f * u;
            RenderUtil.roundedRect(x + w - pad - chipW, y + 13f * u, chipW, 14f * u, 7f * u, Theme.accent(0x33));
            caps.draw(version, x + w - pad - chipW / 2f, y + 20f * u, Theme.ACCENT_SOFT, 0.1f, Align.CENTER);
        }
        title.draw(version.isEmpty() ? "Latest changes" : "Avira " + version, x + pad, y + 42f * u, 0xFFF7F7FA, 0f, Align.LEFT);
        date.draw(release.date, x + pad, y + 56f * u, 0xFF8A8E99, 0.02f, Align.LEFT);
        float rowY = y + 76f * u;
        for (int i = 0; i < wrapped.size(); i++) {
            Changelog.Entry e = release.entries.get(i);
            RenderUtil.circle(x + pad + 3f * u, rowY, 2.4f * u, e.kind.color());
            for (String line : wrapped.get(i)) {
                entry.draw(line, x + textX, rowY, 0xFFD9DBE1, 0f, Align.LEFT);
                rowY += 11f * u;
            }
            rowY += 6f * u;
        }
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

    private int itemAt(int mouseX, int mouseY) {
        for (int i = 0; i < LABELS.length; i++) {
            float top = NAV_TOP + i * (ITEM_H + ITEM_GAP);
            if (Widgets.inside(mouseX, mouseY, x(LEFT - 10f), y(top), (ITEM_W + 20f) * u, ITEM_H * u)) {
                return i;
            }
        }
        return -1;
    }

    private boolean overCircle(int mouseX, int mouseY, float cx, float cy, float size) {
        float dx = mouseX - cx, dy = mouseY - cy;
        return dx * dx + dy * dy <= size * size / 4f;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton != 0 || intro(300f, 600f) < 0.5f) {
            return;
        }
        int item = itemAt(mouseX, mouseY);
        if (item >= 0) {
            focused = item;
            activate(item);
            return;
        }
        float size = 28f * u;
        float cy = height - 30f * u;
        float youtubeX = width - 30f * u, discordX = youtubeX - size - 8f * u;
        if (overCircle(mouseX, mouseY, discordX, cy, size)) {
            click();
            openLink(DISCORD_URL);
        } else if (overCircle(mouseX, mouseY, youtubeX, cy, size)) {
            click();
            openLink(YOUTUBE_URL);
        }
    }

    private void click() {
        mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.0F));
    }

    private void activate(int item) {
        click();
        switch (item) {
        case 0:
            mc.displayGuiScreen(new GuiSelectWorld(this));
            break;
        case 1:
            mc.displayGuiScreen(new GuiMultiplayer(this));
            break;
        case 2:
            mc.displayGuiScreen(new ClientMenuScreen(this, ClientMenuScreen.Page.MODULES));
            break;
        case 3:
            mc.displayGuiScreen(new ProfilesScreen(this));
            break;
        case 4:
            mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
            break;
        case 5:
            mc.shutdown();
            break;
        default:
            break;
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        switch (keyCode) {
        case Keyboard.KEY_UP:
            focused = (focused + LABELS.length - 1) % LABELS.length;
            break;
        case Keyboard.KEY_DOWN:
        case Keyboard.KEY_TAB:
            focused = (focused + 1) % LABELS.length;
            break;
        case Keyboard.KEY_RETURN:
        case Keyboard.KEY_NUMPADENTER:
        case Keyboard.KEY_SPACE:
            activate(focused);
            break;
        default:
            break;
        }
    }

    private AviraFont font(Face face, float size) {
        return Fonts.get(face, size * u, scaleFactor);
    }

    private float intro(float delay, float duration) {
        if (!playIntro) {
            return 1f;
        }
        float t = (Minecraft.getSystemTime() - openedAt - delay) / duration;
        t = t < 0f ? 0f : t > 1f ? 1f : t;
        float inverse = 1f - t;
        return 1f - inverse * inverse * inverse;
    }

    private float x(float ref) {
        return ref * u;
    }

    private float y(float ref) {
        return height / 2f + (ref - 270f) * u;
    }

    private float px() {
        return 1f / scaleFactor;
    }

    private static void openLink(String url) {
        try {
            Desktop.getDesktop().browse(new URI(url));
        } catch (Throwable t) {
            Sys.openURL(url);
        }
    }
}
