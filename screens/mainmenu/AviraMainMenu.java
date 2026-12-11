package avira.screens.mainmenu;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.lwjgl.Sys;
import org.lwjgl.input.Keyboard;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;

import avira.screens.profiles.ProfilesScreen;
import avira.ui.Theme;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icon;
import avira.ui.render.ImageTexture;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.util.ResourceLocation;

public class AviraMainMenu extends GuiScreen {

    private static final ResourceLocation BACKGROUND = new ResourceLocation("aviraclient/images/mainmenu_bg.png");
    private static final ResourceLocation LOGO = new ResourceLocation("aviraclient/images/logo.png");
    private static final ResourceLocation CHANGELOG = new ResourceLocation("aviraclient/changelog.txt");

    private static final int[] LOGO_AREA = { 223, 300, 790, 640 };
    private static final float LOGO_SCALE = 0.234f;

    private static final String RANK = "Premium";
    private static final String DISCORD_URL = "https://discord.gg/eXpBwZJzem";
    private static final String YOUTUBE_URL = "https://www.youtube.com/@aviraclient";

    static final int WHITE = 0xFFF6F1FA;
    static final int MUTED = 0xFFB3A9BF;
    private static final int SHADE = 0x0A0512;

    private static final int PETAL_COUNT = 48;
    private static final int[] PETAL_COLORS = { 0xFFFFC6E3, 0xFFFF9CD2, 0xFFF77CC2, 0xFFFFE3F1 };

    private static final int SINGLEPLAYER = 0, MULTIPLAYER = 1, SETTINGS = 2, PROFILES = 3, QUIT = 4;
    private static final int DISCORD = 20, YOUTUBE = 21;

    private static ImageTexture background;
    private static ImageTexture logo;
    private static List<Changelog.Release> releases;
    private static ResourceLocation skin;
    private static boolean imagesLoaded;
    private static boolean introPlayed;

    private final List<MenuButton> menuButtons = new ArrayList<MenuButton>();
    private final List<IconButton> iconButtons = new ArrayList<IconButton>();
    private final List<Petal> petals = new ArrayList<Petal>();
    private final Random random = new Random();

    private int focused;
    private int lastMouseX = -1, lastMouseY = -1;

    private long openedAt;
    private boolean playIntro;
    private long lastFrame;
    private float parallaxX, parallaxY;

    private float u;
    private int scaleFactor;

    private AviraFont nameFont, rankFont, titleFont, subtitleFont, buttonFont, tooltipFont;
    private AviraFont headerFont, badgeFont, releaseFont, dateFont, chipFont, entryFont;

    @Override
    public void initGui() {
        scaleFactor = new ScaledResolution(mc).getScaleFactor();
        u = Math.min(width / 960f, height / 540f);

        if (openedAt == 0L) {
            openedAt = Minecraft.getSystemTime();
            playIntro = !introPlayed;
            introPlayed = true;
        }
        if (!imagesLoaded) {
            background = ImageTexture.load(BACKGROUND);
            ImageTexture sheet = ImageTexture.load(LOGO);
            if (sheet != null) {
                logo = sheet.crop(LOGO_AREA[0], LOGO_AREA[1], LOGO_AREA[2], LOGO_AREA[3]);
            }
            Icons.load();
            releases = Changelog.load(CHANGELOG);
            loadSkin();
            imagesLoaded = true;
        }

        nameFont = font(Face.SEMIBOLD, 10.5f);
        rankFont = font(Face.REGULAR, 8.5f);
        subtitleFont = font(Face.REGULAR, 10.5f);
        buttonFont = font(Face.REGULAR, 11f);
        tooltipFont = font(Face.REGULAR, 7.5f);
        headerFont = font(Face.SEMIBOLD, 8f);
        badgeFont = font(Face.SEMIBOLD, 6.5f);
        releaseFont = font(Face.SEMIBOLD, 8.5f);
        dateFont = font(Face.REGULAR, 6.5f);
        chipFont = font(Face.SEMIBOLD, 5.5f);
        entryFont = font(Face.REGULAR, 7.5f);
        titleFont = logo == null ? font(Face.LIGHT, 30f) : null;

        buttonList.clear();
        menuButtons.clear();
        iconButtons.clear();

        String[] labels = { "Singleplayer", "Multiplayer", "Settings", "Profiles", "Quit" };
        ImageTexture[] icons = { Icons.SINGLEPLAYER, Icons.MULTIPLAYER, Icons.SETTINGS, Icons.PROFILES, Icons.QUIT };
        float buttonWidth = 224.5f * u;
        for (int i = 0; i < labels.length; i++) {
            MenuButton button = new MenuButton(i, labels[i], icons[i], cx(480f) - buttonWidth / 2f,
                    cy(247.4f + i * 41.3f), buttonWidth, 35.6f * u, u);
            menuButtons.add(button);
            buttonList.add(button);
        }

        addIconButton(DISCORD, Icon.DISCORD, rx(70f), by(504.6f), "Discord");
        addIconButton(YOUTUBE, Icon.YOUTUBE, rx(38f), by(504.6f), "YouTube");

        if (petals.isEmpty()) {
            for (int i = 0; i < PETAL_COUNT; i++) {
                Petal petal = new Petal();
                spawnPetal(petal, true);
                petals.add(petal);
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        long now = Minecraft.getSystemTime();
        float delta = lastFrame == 0L ? 0f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;

        if (mouseX != lastMouseX || mouseY != lastMouseY) {
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            for (int i = 0; i < menuButtons.size(); i++) {
                if (menuButtons.get(i).isMouseInside(mouseX, mouseY)) {
                    focused = i;
                }
            }
        }

        float follow = Math.min(1f, delta * 2.5f);
        parallaxX += (mouseX / (float) width - 0.5f - parallaxX) * follow;
        parallaxY += (mouseY / (float) height - 0.5f - parallaxY) * follow;

        RenderUtil.setOpacity(intro(0f, 900f));
        drawBackground();
        drawPetals(delta);

        float chrome = intro(550f, 700f);
        RenderUtil.setOpacity(chrome);
        drawProfile();
        drawChangelog();

        drawLockup();
        RenderUtil.setOpacity(1f);

        for (int i = 0; i < menuButtons.size(); i++) {
            MenuButton button = menuButtons.get(i);
            button.font = buttonFont;
            button.focused = i == focused;
            button.reveal = intro(450f + i * 70f, 550f);
        }
        for (IconButton button : iconButtons) {
            button.reveal = chrome;
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
        drawTooltip(mouseX, mouseY);
    }

    private void drawBackground() {
        if (background != null) {
            float cover = Math.max(width / (float) background.getWidth(), height / (float) background.getHeight()) * 1.05f;
            float w = background.getWidth() * cover;
            float h = background.getHeight() * cover;
            float x = (width - w) / 2f - parallaxX * (w - width) * 0.6f;
            float y = (height - h) / 2f - parallaxY * (h - height) * 0.6f;
            background.draw(x, y, w, h, 0xFFFFFFFF);
        } else {
            RenderUtil.gradientV(0, 0, width, height * 0.5f, 0xFF0C0919, 0xFF3B1342);
            RenderUtil.gradientV(0, height * 0.5f, width, height * 0.64f, 0xFF3B1342, 0xFF8C2A6C);
            RenderUtil.gradientV(0, height * 0.64f, width, height, 0xFF2A0C2D, 0xFF07050C);
            RenderUtil.glow(width * 0.74f, height * 0.6f, width * 0.32f, 0x80FF5DB5);
        }

        RenderUtil.rect(0, 0, width, height, shade(0.38f));
        RenderUtil.gradientH(0, 0, width * 0.55f, height, shade(0.9f), shade(0f));
        RenderUtil.gradientV(0, 0, width, height * 0.25f, shade(0.55f), shade(0f));
        RenderUtil.gradientV(0, height * 0.5f, width, height, shade(0f), shade(0.85f));
        RenderUtil.glow(cx(480f), cy(255f), 340f * u, shade(0.55f));
    }

    private void drawPetals(float delta) {
        float viewWidth = width / u;
        float viewHeight = height / u;
        float time = Minecraft.getSystemTime() / 1000f;
        float[] xy = new float[petals.size() * 12];
        int[] colors = new int[petals.size() * 6];
        int n = 0;

        for (Petal petal : petals) {
            petal.x += (8f + 14f * petal.depth) * delta;
            petal.y += (10f + 24f * petal.depth) * delta;
            petal.angle += petal.spin * delta;
            if (petal.x > viewWidth + 20f || petal.y > viewHeight + 20f) {
                spawnPetal(petal, false);
            }

            float px = (petal.x + (float) Math.sin(time * 1.2f + petal.phase) * petal.sway - parallaxX * 24f * petal.depth) * u;
            float py = (petal.y - parallaxY * 14f * petal.depth) * u;
            double angle = Math.toRadians(petal.angle);
            float cos = (float) Math.cos(angle) * petal.size * u;
            float sin = (float) Math.sin(angle) * petal.size * u;

            float tipX = px + sin, tipY = py - cos;
            float rightX = px + 0.55f * cos - 0.15f * sin, rightY = py + 0.55f * sin + 0.15f * cos;
            float tailX = px - 0.8f * sin, tailY = py + 0.8f * cos;
            float leftX = px - 0.55f * cos - 0.15f * sin, leftY = py - 0.55f * sin + 0.15f * cos;

            int body = RenderUtil.withAlpha(petal.color, 0.3f + 0.45f * petal.depth);
            int tail = RenderUtil.withAlpha(petal.color, (0.3f + 0.45f * petal.depth) * 0.5f);
            n = putVertex(xy, colors, n, tipX, tipY, body);
            n = putVertex(xy, colors, n, rightX, rightY, body);
            n = putVertex(xy, colors, n, tailX, tailY, tail);
            n = putVertex(xy, colors, n, tipX, tipY, body);
            n = putVertex(xy, colors, n, tailX, tailY, tail);
            n = putVertex(xy, colors, n, leftX, leftY, body);
        }
        RenderUtil.triangles(xy, colors, n);
    }

    private static int putVertex(float[] xy, int[] colors, int index, float x, float y, int color) {
        xy[index * 2] = x;
        xy[index * 2 + 1] = y;
        colors[index] = color;
        return index + 1;
    }

    private void spawnPetal(Petal petal, boolean anywhere) {
        float viewWidth = width / u;
        float viewHeight = height / u;
        petal.depth = 0.35f + random.nextFloat() * 0.65f;
        petal.size = (2.4f + random.nextFloat() * 2f) * (0.6f + petal.depth);
        petal.angle = random.nextFloat() * 360f;
        petal.spin = (random.nextFloat() - 0.5f) * 120f;
        petal.phase = random.nextFloat() * 6.2832f;
        petal.sway = 4f + random.nextFloat() * 8f;
        petal.color = PETAL_COLORS[random.nextInt(PETAL_COLORS.length)];
        if (anywhere) {
            petal.x = random.nextFloat() * viewWidth;
            petal.y = random.nextFloat() * viewHeight;
        } else if (random.nextFloat() < viewWidth / (viewWidth + viewHeight)) {
            petal.x = random.nextFloat() * viewWidth - 60f;
            petal.y = -10f;
        } else {
            petal.x = -10f;
            petal.y = random.nextFloat() * viewHeight - 30f;
        }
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

    private void drawProfile() {
        String name = mc.getSession().getUsername();
        float cardHeight = 40f * u;
        float textWidth = Math.max(nameFont.getWidth(name, 0f), rankFont.getWidth(RANK, 0.04f));
        float cardWidth = 44f * u + textWidth + 16f * u;
        float cardX = rx(28f) - cardWidth;
        float cardY = y(16f);
        float textX = cardX + 44f * u;

        RenderUtil.roundedRectGradient(cardX, cardY, cardWidth, cardHeight, cardHeight / 2f,
                0xA6180C22, 0x73140A1C, 0x73140A1C, 0xA6180C22);
        RenderUtil.roundedOutline(cardX, cardY, cardWidth, cardHeight, cardHeight / 2f, px(), 0x24FFFFFF);

        float avatarX = cardX + cardHeight / 2f;
        float avatarY = cardY + cardHeight / 2f;
        float frame = 27f * u;
        float head = 22f * u;
        RenderUtil.glow(avatarX, avatarY, frame, Theme.accent(0x33));
        RenderUtil.roundedRect(avatarX - frame / 2f, avatarY - frame / 2f, frame, frame, 5f * u, 0xE0120A1C);
        RenderUtil.roundedOutline(avatarX - frame / 2f, avatarY - frame / 2f, frame, frame, 5f * u,
                RenderUtil.snap(0.8f * u), 0xD9F7B8E0);
        drawHead(avatarX - head / 2f, avatarY - head / 2f, head);

        nameFont.draw(name, textX, avatarY - 5.6f * u, WHITE, 0f, Align.LEFT);
        rankFont.draw(RANK, textX, avatarY + 6.8f * u, Theme.ACCENT, 0.04f, Align.LEFT);
    }

    private void drawHead(float x, float y, float size) {
        mc.getTextureManager().bindTexture(skin);
        RenderUtil.textureRegion(x, y, size, size, 8f / 64f, 8f / 64f, 16f / 64f, 16f / 64f, 0xFFFFFFFF);
        RenderUtil.textureRegion(x, y, size, size, 40f / 64f, 8f / 64f, 48f / 64f, 16f / 64f, 0xFFFFFFFF);
    }

    private void drawChangelog() {
        float cardX = x(28f);
        float cardWidth = 212f * u;
        float maxHeight = 258f * u;
        float cardHeight = Math.min(maxHeight, changelogEntries(cardX, 0f, cardWidth, maxHeight, false));
        float cardY = cy(267f) - cardHeight / 2f;

        RenderUtil.roundedRectGradient(cardX, cardY, cardWidth, cardHeight, 8f * u,
                0xA6180C22, 0x73140A1C, 0x8C0B0612, 0xBF0B0612);
        RenderUtil.roundedOutline(cardX, cardY, cardWidth, cardHeight, 8f * u, px(), 0x24FFFFFF);
        RenderUtil.gradientH(cardX + 8f * u, cardY + px(), cardX + cardWidth - 8f * u, cardY + px() * 2f, 0x33FFFFFF, 0x00FFFFFF);

        float pad = 12f * u;
        float right = cardX + cardWidth - pad;
        float headerY = cardY + 17f * u;
        float iconX = cardX + pad + 6f * u;
        RenderUtil.glow(iconX, headerY, 13f * u, Theme.accent(0x40));
        Icons.draw(Icons.CHANGELOG, iconX, headerY, 13f * u, Theme.ACCENT);
        headerFont.draw("CHANGELOG", cardX + pad + 17f * u, headerY, WHITE, 0.18f, Align.LEFT);
        if (!releases.isEmpty() && !releases.get(0).version.isEmpty()) {
            String latest = releases.get(0).version;
            float badgeWidth = badgeFont.getWidth(latest, 0.06f) + 11f * u;
            float badgeHeight = 12f * u;
            float badgeX = right - badgeWidth;
            float badgeY = headerY - badgeHeight / 2f;
            RenderUtil.roundedRect(badgeX, badgeY, badgeWidth, badgeHeight, badgeHeight / 2f, Theme.accent(0x33));
            RenderUtil.roundedOutline(badgeX, badgeY, badgeWidth, badgeHeight, badgeHeight / 2f, px(), Theme.accent(0x80));
            badgeFont.draw(latest, badgeX + badgeWidth / 2f, headerY, Theme.ACCENT_SOFT, 0.06f, Align.CENTER);
        }
        float ruleY = cardY + 31f * u;
        RenderUtil.gradientH(cardX + pad, ruleY, right, ruleY + px(), Theme.accent(0x59), Theme.accent(0x00));

        changelogEntries(cardX, cardY, cardWidth, cardHeight, true);
    }

    private float changelogEntries(float cardX, float cardY, float cardWidth, float cardHeight, boolean draw) {
        float pad = 12f * u;
        float right = cardX + cardWidth - pad;
        float bottom = cardY + cardHeight - pad;
        float chipX = cardX + pad;
        float chipWidth = chipFont.getWidth("IMPROVED", 0.08f) + 8f * u;
        float chipHeight = 10f * u;
        float textX = chipX + chipWidth + 7f * u;
        float lineHeight = 10.5f * u;
        float y = cardY + 45f * u;
        float end = y;

        for (Changelog.Release release : releases) {
            if (y + lineHeight > bottom) {
                break;
            }
            if (!release.version.isEmpty()) {
                if (draw) {
                    RenderUtil.circle(chipX + 2f * u, y, 2f * u, Theme.ACCENT);
                    releaseFont.draw(release.version, chipX + 8f * u, y, WHITE, 0.02f, Align.LEFT);
                    dateFont.draw(release.date, right, y, MUTED, 0.04f, Align.RIGHT);
                }
                end = y + lineHeight / 2f;
                y += 15f * u;
            }
            for (Changelog.Entry entry : release.entries) {
                List<String> lines = wrap(entry.text, entryFont, right - textX);
                if (y + (lines.size() - 1) * lineHeight > bottom) {
                    return end - cardY + pad;
                }
                if (draw) {
                    float chipY = y - chipHeight / 2f;
                    RenderUtil.roundedRect(chipX, chipY, chipWidth, chipHeight, 2.5f * u, RenderUtil.withAlpha(entry.kind.color(), 0.16f));
                    RenderUtil.roundedOutline(chipX, chipY, chipWidth, chipHeight, 2.5f * u, px(), RenderUtil.withAlpha(entry.kind.color(), 0.45f));
                    chipFont.draw(entry.kind.label, chipX + chipWidth / 2f, y, entry.kind.color(), 0.08f, Align.CENTER);
                }
                for (String line : lines) {
                    if (draw) {
                        entryFont.draw(line, textX, y, 0xFFE3DAEB, 0f, Align.LEFT);
                    }
                    end = y + lineHeight / 2f;
                    y += lineHeight;
                }
                y += 4.5f * u;
            }
            y += 6f * u;
        }
        return end - cardY + pad;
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

    private void drawLockup() {
        float logoIn = intro(150f, 900f);
        RenderUtil.setOpacity(logoIn);
        float lift = (1f - logoIn) * 10f * u;
        float breathe = 0.9f + 0.1f * (float) Math.sin(Minecraft.getSystemTime() / 1100.0);
        RenderUtil.glow(cx(480f), cy(119f) + lift, 120f * u * breathe, 0x59FF4FC8);
        if (logo != null) {
            float logoWidth = LOGO_AREA[2] * LOGO_SCALE * u;
            float logoHeight = LOGO_AREA[3] * LOGO_SCALE * u;
            logo.draw(cx(480f) - logoWidth / 2f, cy(65.4f) + lift, logoWidth, logoHeight, 0xFFFFFFFF);
        } else {
            titleFont.drawFitted("AVIRA", cx(480f) - 78.9f * u, cy(182.6f) + lift, WHITE, 157.8f * u);
        }

        float textIn = intro(350f, 800f);
        RenderUtil.setOpacity(textIn);
        float centerY = cy(212.4f) + (1f - textIn) * 6f * u;
        float halfText = subtitleFont.getWidth("CLIENT", 0.62f) / 2f;
        float gap = 10f * u;
        float ruleLength = 36f * u;
        float thickness = RenderUtil.snap(0.6f * u);
        float ruleTop = centerY - thickness / 2f;
        float leftEnd = cx(480f) - halfText - gap;
        float rightStart = cx(480f) + halfText + gap;
        RenderUtil.gradientH(leftEnd - ruleLength, ruleTop, leftEnd, ruleTop + thickness, Theme.ACCENT & 0xFFFFFF, Theme.accent(0xCC));
        RenderUtil.gradientH(rightStart, ruleTop, rightStart + ruleLength, ruleTop + thickness, Theme.accent(0xCC), Theme.ACCENT & 0xFFFFFF);
        subtitleFont.draw("CLIENT", cx(480f), centerY, Theme.ACCENT, 0.62f, Align.CENTER);
    }

    private void drawTooltip(int mouseX, int mouseY) {
        for (IconButton button : iconButtons) {
            if (button.tooltip == null || !button.isMouseInside(mouseX, mouseY)) {
                continue;
            }
            float boxWidth = tooltipFont.getWidth(button.tooltip, 0.02f) + 12f * u;
            float boxHeight = 15f * u;
            float boxX = Math.min(button.centerX - boxWidth / 2f, width - boxWidth - 4f * u);
            float boxY = button.centerY - button.diameter / 2f - boxHeight - 5f * u;
            RenderUtil.roundedRect(boxX, boxY, boxWidth, boxHeight, 3f * u, 0xE6120A1C);
            RenderUtil.roundedOutline(boxX, boxY, boxWidth, boxHeight, 3f * u, px(), Theme.accent(0x40));
            tooltipFont.draw(button.tooltip, boxX + boxWidth / 2f, boxY + boxHeight / 2f, WHITE, 0.02f, Align.CENTER);
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
        case SINGLEPLAYER:
            mc.displayGuiScreen(new GuiSelectWorld(this));
            break;
        case MULTIPLAYER:
            mc.displayGuiScreen(new GuiMultiplayer(this));
            break;
        case SETTINGS:
            mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
            break;
        case PROFILES:
            mc.displayGuiScreen(new ProfilesScreen(this));
            break;
        case QUIT:
            mc.shutdown();
            break;
        case DISCORD:
            openLink(DISCORD_URL);
            break;
        case YOUTUBE:
            openLink(YOUTUBE_URL);
            break;
        default:
            break;
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        switch (keyCode) {
        case Keyboard.KEY_UP:
            focused = (focused + menuButtons.size() - 1) % menuButtons.size();
            break;
        case Keyboard.KEY_DOWN:
        case Keyboard.KEY_TAB:
            focused = (focused + 1) % menuButtons.size();
            break;
        case Keyboard.KEY_RETURN:
        case Keyboard.KEY_NUMPADENTER:
        case Keyboard.KEY_SPACE: {
            MenuButton button = menuButtons.get(focused);
            button.playPressSound(mc.getSoundHandler());
            actionPerformed(button);
            break;
        }
        default:
            break;
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private void addIconButton(int id, Icon icon, float x, float y, String tooltip) {
        IconButton button = new IconButton(id, icon, x, y, 26f * u, tooltip);
        iconButtons.add(button);
        buttonList.add(button);
    }

    private AviraFont font(Face face, float size) {
        return Fonts.get(face, size * u, scaleFactor);
    }

    private static int shade(float alpha) {
        return RenderUtil.withAlpha(SHADE, alpha);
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

    private float rx(float fromRight) {
        return width - fromRight * u;
    }

    private float y(float ref) {
        return ref * u;
    }

    private float by(float ref) {
        return height - (540f - ref) * u;
    }

    private float cx(float ref) {
        return width / 2f + (ref - 480f) * u;
    }

    private float cy(float ref) {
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

    private static final class Petal {
        float x, y, depth, size, angle, spin, phase, sway;
        int color;
    }
}
