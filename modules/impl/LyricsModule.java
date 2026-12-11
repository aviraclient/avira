package avira.modules.impl;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.music.Lyrics;
import avira.music.LyricsLibrary;
import avira.music.NowPlaying;
import avira.ui.Theme;
import avira.ui.Widgets;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;

public class LyricsModule extends HudModule {

    private static final float HEIGHT = 18f;
    private static final float PAD = 6f;
    private static final float ICON = 12f;
    private static final float BARS = 9f;
    private static final float GLYPH = 96f;
    private static final float ROW_WIDTH = 10f;
    private static final long FADE_IN = 280L;
    private static final long FADE_OUT = 700L;
    private static final long LINGER = 1500L;
    private static final long MAX_LINE = 8000L;
    private static final String SAMPLE_TITLE = "We Found Love";
    private static final String SAMPLE_ARTIST = "Rihanna";
    private static final String SAMPLE_LINE = "Yellow diamonds in the light";

    private final Setting.Condition inWorld = new Setting.Condition() {
        @Override
        public boolean test() {
            return showInWorld.get();
        }
    };

    private final BooleanSetting showInWorld = bool("Show lyrics in the world", true);
    private final ModeSetting placement = mode("Placement", "Sky", "Around you", "Follow view").visibleWhen(inWorld);
    private final Setting.Condition aroundYou = new Setting.Condition() {
        @Override
        public boolean test() {
            return showInWorld.get() && placement.is("Around you");
        }
    };
    private final ModeSetting arrangement = mode("Arrangement", "Phrase", "Scattered").visibleWhen(aroundYou);
    private final BooleanSetting floating = bool("Floating", true).visibleWhen(aroundYou);
    private final BooleanSetting lead = bool("Spawn ahead when moving", true).visibleWhen(aroundYou);
    private final ModeSetting worldFont = mode("Font", "Handwritten", "Clean").visibleWhen(inWorld);
    private final ModeSetting animation = mode("Word animation", "Fade", "Rise", "Pop").visibleWhen(inWorld);
    private final BooleanSetting allCaps = bool("All caps", false).visibleWhen(inWorld);
    private final ModeSetting colorStyle = mode("Color style", "Solid", "Gradient").visibleWhen(inWorld);
    private final ColorSetting lyricsColor = color("Lyrics color", 0xFFFFFFFF).visibleWhen(inWorld);
    private final ColorSetting gradientEnd = color("Gradient end", 0xFF6EA8FE).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return showInWorld.get() && colorStyle.is("Gradient");
        }
    });
    private final BooleanSetting glow = bool("Neon glow", false).visibleWhen(inWorld);
    private final ColorSetting glowColor = color("Glow color", Theme.ACCENT).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return showInWorld.get() && glow.get();
        }
    });
    private final NumberSetting lyricsSize = number("Lyrics size", 0.5f, 2f, 0.1f, 1f, "x").visibleWhen(inWorld);
    private final NumberSetting variety = number("Size variety", 0f, 100f, 10f, 60f, "%").visibleWhen(inWorld);
    private final NumberSetting tilt = number("Tilt", 0f, 100f, 10f, 50f, "%").visibleWhen(inWorld);
    private final NumberSetting opacity = number("Opacity", 10f, 100f, 5f, 100f, "%").visibleWhen(inWorld);
    private final NumberSetting distance = number("Distance", 8f, 40f, 1f, 18f, " blocks").visibleWhen(inWorld);
    private final NumberSetting skyHeight = number("Height", 0f, 60f, 5f, 25f, "").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return showInWorld.get() && !placement.is("Follow view");
        }
    });
    private final BooleanSetting showBar = bool("Show song bar", true);
    private final BooleanSetting highlight = bool("Highlight the sung word", true).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return showBar.get();
        }
    });
    private final BooleanSetting hideWhenPaused = bool("Hide when paused", false);
    private final NumberSetting offset = number("Timing offset", -2000f, 2000f, 100f, 0f, " ms");

    private static final class Shown {
        final int index;
        final String[] words;
        final long[] starts;
        final long end;
        final float yaw;
        final float pitch;
        long fadeStart = -1L;
        float[] layout;
        String layoutKey;
        double[] anchors;
        float[] anchorScale;
        double[] center;

        Shown(int index, Lyrics.Line line, long end, float yaw, float pitch) {
            this.index = index;
            this.words = line.getText().split(" ");
            this.end = end;
            this.yaw = yaw;
            this.pitch = pitch;
            this.starts = new long[words.length];
            int total = line.getText().length();
            long span = (long) (Math.min(end - line.getTime(), MAX_LINE) * 0.8);
            int before = 0;
            for (int i = 0; i < words.length; i++) {
                starts[i] = line.getTime() + (total == 0 ? 0L : span * before / total);
                before += words[i].length() + 1;
            }
        }

        int wordAt(long position) {
            int found = -1;
            for (int i = 0; i < starts.length; i++) {
                if (starts[i] <= position) {
                    found = i;
                }
            }
            return found;
        }
    }

    private String trackKey;
    private Lyrics lyrics;
    private NowPlaying.Track track;
    private long position;
    private Shown current;
    private Shown previous;
    private float followYaw;
    private float followPitch;
    private boolean following;
    private float highlightX;
    private float highlightW;
    private final long[] lastFrame = new long[2];

    public LyricsModule() {
        super("Lyrics", "Shows the lyrics of the song you're playing in the sky.", false, 0.34f, 0.015f);
    }

    @Override
    protected void onEnable() {
        NowPlaying.get().start();
    }

    @Override
    protected void onDisable() {
        NowPlaying.get().stop();
        trackKey = null;
        current = previous = null;
    }

    @Override
    public void onTick() {
        NowPlaying.get().ensureRunning();
    }

    private boolean paused() {
        return track != null && !track.isPlaying();
    }

    private void update() {
        long now = System.currentTimeMillis();
        track = NowPlaying.get().current();
        if (track == null) {
            trackKey = null;
            lyrics = null;
            fadeCurrent(now);
            return;
        }
        if (!track.key().equals(trackKey)) {
            trackKey = track.key();
            lyrics = null;
            fadeCurrent(now);
        }
        lyrics = LyricsLibrary.get().lookup(track);
        position = track.positionAt(now) + (long) offset.get();
        int index = lyrics == null || lyrics.isEmpty() ? -1 : lyrics.indexAt(position);
        if (index >= 0 && lyrics.getLines().get(index).getText().isEmpty()) {
            index = -1;
        }
        if (index != (current == null ? -1 : current.index)) {
            fadeCurrent(now);
            if (index >= 0) {
                Entity viewer = mc.getRenderViewEntity();
                float yaw = viewer == null ? 0f : viewer.rotationYaw;
                current = new Shown(index, lyrics.getLines().get(index), lyrics.endOf(index, track.getDuration()), yaw, -skyHeight.get());
            }
        } else if (current != null && current.fadeStart < 0L && position > current.end + LINGER) {
            current.fadeStart = now;
        }
        if (previous != null && previous.fadeStart >= 0L && now - previous.fadeStart > FADE_OUT) {
            previous = null;
        }
    }

    private float frameDelta(int clock) {
        long frame = System.nanoTime();
        float delta = lastFrame[clock] == 0L ? 0f : Math.min(0.1f, (frame - lastFrame[clock]) / 1.0E9f);
        lastFrame[clock] = frame;
        return delta;
    }

    private void fadeCurrent(long now) {
        if (current != null) {
            if (current.fadeStart < 0L) {
                current.fadeStart = now;
            }
            previous = current;
            current = null;
        }
    }

    @Override
    public void onRender3D(float partialTicks) {
        update();
        Entity viewer = mc.getRenderViewEntity();
        if (!showInWorld.get() || viewer == null || current == null && previous == null || hideWhenPaused.get() && paused()) {
            return;
        }
        float viewYaw = viewer.prevRotationYaw + (viewer.rotationYaw - viewer.prevRotationYaw) * partialTicks;
        float viewPitch = viewer.prevRotationPitch + (viewer.rotationPitch - viewer.prevRotationPitch) * partialTicks;
        if (!following) {
            followYaw = viewYaw;
            followPitch = viewPitch;
            following = true;
        }
        float delta = frameDelta(0);
        followYaw = Widgets.approach(followYaw, viewYaw, delta, 4f);
        followPitch = Widgets.approach(followPitch, viewPitch, delta, 4f);

        AviraFont font = Fonts.get(worldFont.is("Clean") ? Face.SEMIBOLD : Face.HANDWRITTEN, GLYPH, 1);
        long now = System.currentTimeMillis();
        GlStateManager.pushMatrix();
        mc.entityRenderer.disableLightmap();
        GlStateManager.disableLighting();
        GlStateManager.disableFog();
        GlStateManager.disableCull();
        GlStateManager.enableDepth();
        GlStateManager.depthMask(false);
        drawInWorld(previous, font, viewer.getEyeHeight(), now);
        drawInWorld(current, font, viewer.getEyeHeight(), now);
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    private void drawInWorld(Shown shown, AviraFont font, float eyeHeight, long now) {
        if (shown == null) {
            return;
        }
        float lineAlpha = shown.fadeStart < 0L ? 1f : 1f - (now - shown.fadeStart) / (float) FADE_OUT;
        if (lineAlpha <= 0f) {
            return;
        }
        float[] l = layout(shown, font, GLYPH);
        float k = 1.5f * lyricsSize.get() / GLYPH;
        float lift = (1f - lineAlpha) * GLYPH * 0.6f;
        if (placement.is("Around you")) {
            if (shown.anchors == null) {
                anchor(shown, eyeHeight, l);
            }
            drawAround(shown, font, l, lineAlpha, lift, now);
            return;
        }
        boolean follow = placement.is("Follow view");
        place(follow ? followYaw : shown.yaw, follow ? followPitch - 12f : shown.pitch, distance.get(), eyeHeight, k);
        GlStateManager.translate(0f, -lift, 0f);
        for (int i = 0; i < shown.words.length; i++) {
            drawWord(shown, i, font, GLYPH, l[i * 4], l[i * 4 + 1], l[i * 4 + 3], l[i * 4 + 2], lineAlpha);
        }
        GlStateManager.popMatrix();
    }

    private void drawAround(Shown shown, AviraFont font, float[] l, float lineAlpha, float lift, long now) {
        RenderManager renderManager = mc.getRenderManager();
        double time = now / 1000.0;
        double reach = aroundReach();
        int sung = shown.wordAt(position);
        double cameraX = renderManager.viewerPosX, cameraY = renderManager.viewerPosY + mc.getRenderViewEntity().getEyeHeight();
        double cameraZ = renderManager.viewerPosZ;
        for (int i = 0; i < shown.words.length; i++) {
            double ax = shown.anchors[i * 3], ay = shown.anchors[i * 3 + 1], az = shown.anchors[i * 3 + 2];
            double away = Math.sqrt((ax - cameraX) * (ax - cameraX) + (az - cameraZ) * (az - cameraZ));
            float distanceFade = (float) Math.max(0.0, Math.min(1.0, 1.0 - (away - reach * 2.5) / (reach * 2.0)));
            if (distanceFade <= 0f) {
                continue;
            }
            double faceX = ax - shown.center[0], faceY = ay - shown.center[1], faceZ = az - shown.center[2];
            double toCameraX = cameraX - ax, toCameraZ = cameraZ - az;
            boolean behind = faceX * toCameraX + faceZ * toCameraZ > 0.0;
            float yaw = (float) Math.toDegrees(Math.atan2(-faceX, faceZ)) + (behind ? 180f : 0f);
            float pitch = (float) -Math.toDegrees(Math.atan2(faceY, Math.sqrt(faceX * faceX + faceZ * faceZ))) * (behind ? -1f : 1f);
            float bob = floating.get() ? (float) Math.sin(time * 1.3 + i * 1.7) * 0.15f : 0f;
            float sway = floating.get() ? (float) Math.sin(time * 0.9 + i * 2.3) * 3f : 0f;
            boolean current = i == sung && shown.fadeStart < 0L;
            float emphasis = current ? 1.12f : 1f;
            float dim = i < sung ? 0.75f : 1f;
            float scale = shown.anchorScale[i];
            GlStateManager.pushMatrix();
            GlStateManager.translate(ax - renderManager.viewerPosX, ay + bob - renderManager.viewerPosY, az - renderManager.viewerPosZ);
            GlStateManager.rotate(-yaw, 0f, 1f, 0f);
            GlStateManager.rotate(pitch, 1f, 0f, 0f);
            GlStateManager.scale(-scale, -scale, scale);
            GlStateManager.translate(0f, -lift, 0f);
            drawWord(shown, i, font, GLYPH, 0f, 0f, l[i * 4 + 3] + sway, emphasis, lineAlpha * dim * distanceFade);
            GlStateManager.popMatrix();
        }
    }

    private double aroundReach() {
        return Math.max(3.0, distance.get() * 0.35);
    }

    private void anchor(Shown shown, float eyeHeight, float[] layout) {
        Entity viewer = mc.getRenderViewEntity();
        int count = shown.words.length;
        double[] anchors = new double[count * 3];
        float[] scales = new float[count];
        double centerX = viewer.posX, centerY = viewer.posY + eyeHeight, centerZ = viewer.posZ;
        if (lead.get()) {
            double motionX = viewer.posX - viewer.prevPosX, motionZ = viewer.posZ - viewer.prevPosZ;
            double speed = Math.sqrt(motionX * motionX + motionZ * motionZ);
            double ahead = Math.min(6.0, speed * 20.0);
            if (ahead > 0.5) {
                centerX += motionX / speed * ahead;
                centerZ += motionZ / speed * ahead;
            }
        }
        double reach = aroundReach();
        double unit = 1.35 * lyricsSize.get() / GLYPH;
        double rise = reach * Math.tan(Math.toRadians(skyHeight.get() * 0.35));
        boolean phrase = arrangement.is("Phrase");
        for (int i = 0; i < count; i++) {
            String word = shown.words[i];
            double radius = reach + (hash(word, i, 6) - 0.5) * (phrase ? 1.6 : 4.0) * variety.get() / 100f;
            double angle;
            double height;
            if (phrase) {
                angle = Math.toRadians(shown.yaw) + layout[i * 4] * unit / reach;
                height = rise - layout[i * 4 + 1] * unit;
                scales[i] = (float) unit * layout[i * 4 + 2];
            } else {
                angle = Math.toRadians(shown.yaw + (hash(word, i, 4) - 0.5f) * 140f);
                height = rise * (0.2 + hash(word, i, 5) * 1.6) - 0.5;
                scales[i] = (float) unit * (1.1f + 0.7f * hash(word, i, 7) * variety.get() / 100f);
            }
            anchors[i * 3] = centerX - Math.sin(angle) * radius;
            anchors[i * 3 + 1] = centerY + height;
            anchors[i * 3 + 2] = centerZ + Math.cos(angle) * radius;
        }
        shown.center = new double[] { centerX, centerY, centerZ };
        shown.anchorScale = scales;
        shown.anchors = anchors;
    }

    private void place(float yaw, float pitch, float reach, float eyeHeight, float scale) {
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);
        double x = -Math.sin(yawRad) * Math.cos(pitchRad) * reach;
        double y = eyeHeight - Math.sin(pitchRad) * reach;
        double z = Math.cos(yawRad) * Math.cos(pitchRad) * reach;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-yaw, 0f, 1f, 0f);
        GlStateManager.rotate(pitch, 1f, 0f, 0f);
        GlStateManager.scale(-scale, -scale, scale);
    }

    private String display(String word) {
        return allCaps.get() ? word.toUpperCase(Locale.ROOT) : word;
    }

    private int wordColor(int index, int count) {
        if (colorStyle.is("Gradient") && count > 1) {
            return RenderUtil.lerpColor(lyricsColor.get(), gradientEnd.get(), index / (float) (count - 1));
        }
        return lyricsColor.get(index * 0.08f);
    }

    private void drawWord(Shown shown, int i, AviraFont font, float glyph, float x, float y, float rotation, float size, float lineAlpha) {
        float appear = Math.max(0f, Math.min(1f, (position - shown.starts[i]) / (float) FADE_IN));
        float alpha = appear * lineAlpha * opacity.get() / 100f;
        if (alpha <= 0.01f) {
            return;
        }
        float scale = size;
        float rise = 0f;
        if (animation.is("Rise")) {
            rise = (1f - appear) * glyph * 0.35f;
            scale *= 0.88f + 0.12f * appear;
        } else if (animation.is("Pop")) {
            scale *= appear < 0.6f ? 0.4f + appear / 0.6f * 0.75f : 1.15f - (appear - 0.6f) / 0.4f * 0.15f;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + rise, 0f);
        GlStateManager.rotate(rotation, 0f, 0f, 1f);
        GlStateManager.scale(scale, scale, 1f);
        String text = display(shown.words[i]);
        int color = wordColor(i, shown.words.length);
        if (glow.get()) {
            int glowRgb = glowColor.get();
            for (int ring = 1; ring <= 2; ring++) {
                float r = glyph * 0.035f * ring;
                for (int step = 0; step < 8; step++) {
                    double angle = Math.PI * 2.0 * step / 8.0;
                    font.draw(text, (float) Math.cos(angle) * r, (float) Math.sin(angle) * r,
                            RenderUtil.withAlpha(glowRgb, alpha * (ring == 1 ? 0.22f : 0.1f)), 0f, Align.CENTER);
                }
            }
        } else {
            float shadow = glyph * 0.035f;
            font.draw(text, shadow, shadow, RenderUtil.withAlpha(0x000000, 0.35f * alpha), 0f, Align.CENTER);
        }
        font.draw(text, 0f, 0f, RenderUtil.withAlpha(color, alpha * (color >>> 24) / 255f), 0f, Align.CENTER);
        GlStateManager.popMatrix();
    }

    private float[] layout(Shown shown, AviraFont font, float glyph) {
        String key = font.hashCode() + "|" + allCaps.get() + "|" + variety.get() + "|" + tilt.get();
        if (shown.layout == null || !key.equals(shown.layoutKey)) {
            String[] words = new String[shown.words.length];
            for (int i = 0; i < words.length; i++) {
                words[i] = display(shown.words[i]);
            }
            shown.layout = layout(words, font, glyph, variety.get() / 100f, tilt.get() / 100f);
            shown.layoutKey = key;
        }
        return shown.layout;
    }

    private static float[] layout(String[] words, AviraFont font, float glyph, float variety, float tilt) {
        float[] out = new float[words.length * 4];
        float[] widths = new float[words.length];
        int[] rows = new int[words.length];
        float maxRow = glyph * ROW_WIDTH;
        float space = glyph * 0.32f;
        float rowX = 0f;
        int row = 0;
        for (int i = 0; i < words.length; i++) {
            float h1 = hash(words[i], i, 1);
            float base = Math.max(0.78f, Math.min(1.3f, 0.72f + 0.055f * words[i].length())) * (0.92f + 0.16f * h1);
            float size = 1f + (base - 1f) * variety / 0.6f;
            widths[i] = font.getWidth(words[i], 0f) * size;
            if (rowX > 0f && rowX + widths[i] > maxRow) {
                row++;
                rowX = 0f;
            }
            rows[i] = row;
            out[i * 4 + 2] = size;
            out[i * 4 + 3] = (hash(words[i], i, 2) - 0.5f) * 24f * tilt;
            out[i * 4] = rowX + widths[i] / 2f;
            rowX += widths[i] + space;
        }
        float[] rowWidth = new float[row + 1];
        for (int i = 0; i < words.length; i++) {
            rowWidth[rows[i]] = Math.max(rowWidth[rows[i]], out[i * 4] + widths[i] / 2f);
        }
        for (int i = 0; i < words.length; i++) {
            int r = rows[i];
            float indent = r * glyph * 0.8f;
            float block = rowWidth[r] + indent;
            float x = out[i * 4];
            float rise = rowWidth[r] <= 0f ? 0f : x / rowWidth[r];
            out[i * 4] = x + indent - block / 2f;
            out[i * 4 + 1] = (r - row / 2f) * glyph * 1.25f - rise * glyph * 0.7f * tilt + (hash(words[i], i, 3) - 0.5f) * glyph * 0.27f * variety;
        }
        return out;
    }

    private static float hash(String word, int index, int salt) {
        int h = word.hashCode() * 31 + index * 977 + salt * 7919;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return (h & 0xFFFF) / 65535f;
    }

    @Override
    public boolean hasLiveData() {
        return showBar.get() && NowPlaying.get().current() != null && !(hideWhenPaused.get() && !NowPlaying.get().current().isPlaying());
    }

    private boolean lineShown(boolean preview) {
        return preview || current != null && current.fadeStart < 0L;
    }

    private String barText(boolean preview) {
        if (lineShown(preview)) {
            return preview ? SAMPLE_LINE : join(current.words, 0, current.words.length);
        }
        String title = Lyrics.clean(track == null ? "" : track.getTitle());
        String artist = subtitle();
        return artist.isEmpty() ? title : title + " - " + artist;
    }

    private String subtitle() {
        if (track == null) {
            return "";
        }
        switch (LyricsLibrary.get().status(track)) {
        case SEARCHING:
            return "finding lyrics...";
        case NOT_FOUND:
            return "no synced lyrics";
        case OFFLINE:
            return "can't reach lrclib.net";
        default:
            return Lyrics.clean(track.getArtist());
        }
    }

    private static String join(String[] words, int from, int to) {
        StringBuilder out = new StringBuilder();
        for (int i = from; i < to; i++) {
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(words[i]);
        }
        return out.toString();
    }

    @Override
    protected List<String> vanillaLines(boolean preview) {
        if (!preview) {
            update();
        }
        return Collections.singletonList(bracket(barText(preview)));
    }

    @Override
    protected float elementWidth(boolean preview) {
        return PAD + ICON + 5f + textWidth(barText(preview), 7.5f, 1f, false) + 7f + BARS + PAD;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return HEIGHT;
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        if (!preview) {
            update();
        }
        float w = elementWidth(preview) * scale;
        float h = HEIGHT * scale;
        float middle = y + h / 2f;
        if (background.get()) {
            float bgOpacity = backgroundOpacity.get() / 100f;
            RenderUtil.roundedRect(x, y, w, h, h / 2f, RenderUtil.withAlpha(0x140A1E, bgOpacity));
            RenderUtil.roundedOutline(x, y, w, h, h / 2f, 1f / RenderUtil.scaleFactor(), RenderUtil.withAlpha(accentColor.get(), 0.35f * bgOpacity / 0.6f));
        }
        float iconX = x + (PAD + ICON / 2f) * scale;
        RenderUtil.circle(iconX, middle, ICON / 2f * scale, accentColor.get());
        Icons.draw(Icons.MUSIC, iconX, middle, ICON * 0.7f * scale, 0xFFFFFFFF);

        float textX = x + (PAD + ICON + 5f) * scale;
        float delta = preview ? 0f : frameDelta(1);
        if (lineShown(preview)) {
            String[] words = preview ? SAMPLE_LINE.split(" ") : current.words;
            int word = preview ? 1 : current.wordAt(position);
            if (word >= 0 && highlight.get()) {
                String before = join(words, 0, word);
                float targetX = before.isEmpty() ? 0f : textWidth(before + " ", 7.5f, scale, false);
                float targetW = textWidth(words[word], 7.5f, scale, false);
                boolean jump = preview || highlightW <= 0f;
                highlightX = jump ? targetX : Widgets.approach(highlightX, targetX, delta, 14f);
                highlightW = jump ? targetW : Widgets.approach(highlightW, targetW, delta, 14f);
                RenderUtil.roundedRect(textX + highlightX - 2f * scale, y + 3.5f * scale, highlightW + 4f * scale, h - 7f * scale,
                        3f * scale, RenderUtil.withAlpha(accentColor.get(), 0.75f));
            } else {
                highlightW = 0f;
            }
            String sung = join(words, 0, word + 1);
            String rest = join(words, word + 1, words.length);
            float end = sung.isEmpty() ? textX : drawText(sung, textX, middle, textColor.get(), 7.5f, scale, false, Align.LEFT);
            if (!rest.isEmpty()) {
                float restX = sung.isEmpty() ? textX : end + textWidth(" ", 7.5f, scale, false);
                drawText(rest, restX, middle, RenderUtil.withAlpha(textColor.get(), 0.55f), 7.5f, scale, false, Align.LEFT);
            }
        } else {
            highlightW = 0f;
            String title = preview ? SAMPLE_TITLE : Lyrics.clean(track == null ? "" : track.getTitle());
            String artist = preview ? SAMPLE_ARTIST : subtitle();
            float end = drawText(title, textX, middle, textColor.get(), 7.5f, scale, false, Align.LEFT);
            if (!artist.isEmpty()) {
                drawText(" - " + artist, end, middle, RenderUtil.withAlpha(textColor.get(), 0.55f), 7.5f, scale, false, Align.LEFT);
            }
        }

        boolean playing = preview || track != null && track.isPlaying();
        float barsX = x + w - (PAD + BARS) * scale;
        double t = System.currentTimeMillis() / 1000.0;
        for (int i = 0; i < 4; i++) {
            float level = playing ? 0.35f + 0.65f * (float) Math.abs(Math.sin(t * (5.0 + i * 1.7) + i * 1.3)) : 0.25f;
            float barH = 9f * scale * level;
            RenderUtil.roundedRect(barsX + i * 2.4f * scale, middle - barH / 2f, 1.4f * scale, barH, 0.7f * scale, textColor.get());
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        float glyph = Math.min(maxHeight * 0.2f, maxWidth / 9.5f);
        AviraFont font = Fonts.get(worldFont.is("Clean") ? Face.SEMIBOLD : Face.HANDWRITTEN, glyph, RenderUtil.scaleFactor());
        Shown sample = new Shown(-1, Lyrics.parse("[00:00.00]" + SAMPLE_LINE).getLines().get(0), 4000L, 0f, 0f);
        float[] l = layout(sample, font, glyph);
        long saved = position;
        position = sample.starts[sample.starts.length - 1] + FADE_IN;
        GlStateManager.pushMatrix();
        GlStateManager.translate(centerX, centerY - maxHeight * 0.18f, 0f);
        for (int i = 0; i < sample.words.length; i++) {
            drawWord(sample, i, font, glyph, l[i * 4], l[i * 4 + 1], l[i * 4 + 3], l[i * 4 + 2], 1f);
        }
        GlStateManager.popMatrix();
        position = saved;
        float w = width(true);
        float fit = Math.min(1f, Math.min(maxWidth / w, maxHeight * 0.32f / HEIGHT));
        render(centerX - w * fit / 2f, centerY + maxHeight * 0.48f - HEIGHT * fit, fit, true);
    }
}
