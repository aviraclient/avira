package avira.cosmetics;

import java.awt.image.BufferedImage;
import java.nio.FloatBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import avira.ui.Theme;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

public class Aura extends Cosmetic {

    public enum Style {
        HELIX, EMBERS, FROST, VOID, STARS
    }

    private static final float FEET = 24f;
    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);
    private static int glowTexture = -1;
    private static int starTexture = -1;

    private final Style style;
    private final int color;
    private final int secondColor;
    private final boolean themed;

    private float rightX, rightY, rightZ, upX, upY, upZ;

    public Aura(String id, String name, Style style, int color, int secondColor, boolean themed) {
        super(id, name, Type.AURA);
        this.style = style;
        this.color = color;
        this.secondColor = secondColor;
        this.themed = themed;
    }

    private static float hash(int i) {
        double v = Math.sin(i * 12.9898 + 78.233) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }

    private static int mix(int a, int b, float t) {
        t = t < 0f ? 0f : t > 1f ? 1f : t;
        int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
        int g = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
        int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    private static int texture(boolean star) {
        if (star ? starTexture == -1 : glowTexture == -1) {
            int size = 64;
            BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    float dx = (x + 0.5f) / size * 2f - 1f, dy = (y + 0.5f) / size * 2f - 1f;
                    float d2 = dx * dx + dy * dy;
                    float a;
                    if (star) {
                        float arms = (float) (Math.exp(-dx * dx * 180f) + Math.exp(-dy * dy * 180f)) * (float) Math.exp(-d2 * 2.2f);
                        a = Math.min(1f, arms * 0.9f + (float) Math.exp(-d2 * 30f));
                    } else {
                        a = (float) Math.exp(-d2 * 4.5f) * 0.75f + (float) Math.exp(-d2 * 26f) * 0.25f;
                    }
                    a *= Math.max(0f, 1f - d2);
                    image.setRGB(x, y, Math.round(Math.min(1f, a) * 255f) << 24 | 0xFFFFFF);
                }
            }
            int id = TextureUtil.glGenTextures();
            TextureUtil.uploadTextureImageAllocate(id, image, true, true);
            if (star) {
                starTexture = id;
            } else {
                glowTexture = id;
            }
        }
        return star ? starTexture : glowTexture;
    }

    @Override
    public void render(float age) {
        int first = themed ? Theme.ACCENT : color;
        int second = themed ? Theme.ACCENT_SOFT : secondColor;
        captureBillboard();
        boolean lightmap = disableLightmap();
        GlStateManager.enableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.depthMask(false);
        GlStateManager.disableCull();

        if (style == Style.VOID) {
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.bindTexture(texture(false));
            begin();
            ground(28f, second, 0.7f);
            for (int i = 0; i < 14; i++) {
                float s = hash(i * 7 + 3);
                float t = frac(age / 70f + s);
                float ang = hash(i * 13 + 5) * 6.283f - t * 9.4f - age * 0.02f;
                float r = 13f * (1f - t) + 2f;
                sprite((float) Math.cos(ang) * r, 2f + t * 21f + hash(i + 40) * 3f, (float) Math.sin(ang) * r, 4.5f * (1f - t * 0.4f),
                        second, (float) Math.sin(Math.PI * t) * 0.55f);
            }
            draw();
        }

        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        GlStateManager.bindTexture(texture(false));
        begin();
        switch (style) {
            case HELIX:
                helix(age, first, second);
                break;
            case EMBERS:
                embers(age, first, second);
                break;
            case FROST:
                frost(age, first, second, false);
                break;
            case VOID:
                voidWisps(age, first);
                break;
            case STARS:
                stars(age, first, second, false);
                break;
        }
        draw();
        if (style == Style.FROST || style == Style.STARS) {
            GlStateManager.bindTexture(texture(true));
            begin();
            if (style == Style.FROST) {
                frost(age, first, second, true);
            } else {
                stars(age, first, second, true);
            }
            draw();
        }

        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(true);
        GlStateManager.enableAlpha();
        GlStateManager.disableTexture2D();
        restoreLightmap(lightmap);
    }

    private void helix(float age, int first, int second) {
        ground(22f, first, 0.42f + 0.08f * (float) Math.sin(age * 0.08f));
        int n = 26;
        for (int strand = 0; strand < 2; strand++) {
            for (int k = 0; k < n; k++) {
                float t = frac(k / (float) n + age * 0.006f);
                float ang = t * 12.566f + age * 0.045f + strand * 3.1416f;
                float r = 10f - 3.5f * t;
                float fade = (float) Math.sin(Math.PI * t);
                sprite((float) Math.cos(ang) * r, FEET - t * 34f, (float) Math.sin(ang) * r, 3.2f * fade + 0.6f, mix(first, second, t), fade * 0.85f);
            }
        }
    }

    private void embers(float age, int first, int second) {
        float flicker = 0.85f + 0.15f * (float) Math.sin(age * 0.6f) * (float) Math.sin(age * 0.37f);
        ground(24f, first, 0.5f * flicker);
        for (int i = 0; i < 44; i++) {
            float s = hash(i);
            float life = 40f + 30f * hash(i + 3);
            float t = frac((age + s * life) / life);
            float ang = s * 6.283f + age * 0.012f;
            float r = 3.5f + 7.5f * hash(i + 7);
            float sway = (float) Math.sin(age * 0.15f + s * 20f) * 1.4f;
            float x = (float) Math.cos(ang) * r + sway;
            float z = (float) Math.sin(ang) * r;
            float y = FEET + 1f - t * (26f + 8f * hash(i + 11));
            float fade = Math.min(1f, t * 8f) * (1f - t);
            float size = (2.6f + 2.4f * hash(i + 5)) * (1f - t * 0.55f);
            sprite(x, y, z, size, mix(second, first, t * 1.2f), fade * 0.95f);
            if (i % 2 == 0) {
                sprite(x, y, z, size * 2.6f, first, fade * 0.2f);
            }
        }
    }

    private void frost(float age, int first, int second, boolean sparkles) {
        if (!sparkles) {
            ground(22f, first, 0.4f);
        }
        for (int i = 0; i < 24; i++) {
            if ((i % 2 == 0) != sparkles) {
                continue;
            }
            float s = hash(i * 3 + 1);
            float ang = s * 6.283f + age * 0.018f * (0.6f + 0.4f * hash(i + 9));
            float r = 6f + 8f * hash(i + 4);
            float y = FEET - 2f - 28f * hash(i + 2) + (float) Math.sin(age * 0.05f + s * 9f) * 2f;
            float twinkle = 0.3f + 0.7f * (0.5f + 0.5f * (float) Math.sin(age * 0.22f + s * 30f));
            float size = sparkles ? 2.6f + 1.6f * hash(i + 6) : 2f + 1.4f * hash(i + 6);
            sprite((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r, size, sparkles ? second : first, twinkle * (sparkles ? 1f : 0.7f));
        }
        if (!sparkles) {
            for (int i = 0; i < 10; i++) {
                float s = hash(i + 200);
                float t = frac(age / 90f + s);
                float ang = s * 6.283f;
                float r = 4f + 9f * hash(i + 210);
                sprite((float) Math.cos(ang) * r, -6f + t * 30f, (float) Math.sin(ang) * r, 1.4f, second, (float) Math.sin(Math.PI * t) * 0.6f);
            }
        }
    }

    private void voidWisps(float age, int first) {
        ground(18f, first, 0.45f + 0.1f * (float) Math.sin(age * 0.07f));
        for (int i = 0; i < 30; i++) {
            float s = hash(i + 60);
            float t = frac(age / 60f + s);
            float ang = hash(i * 17 + 9) * 6.283f - t * 9.4f - age * 0.02f;
            float r = 14f * (1f - t) + 1.5f;
            float fade = (float) Math.sin(Math.PI * t);
            sprite((float) Math.cos(ang) * r, 2f + t * 21f + hash(i + 70) * 3f, (float) Math.sin(ang) * r, 2.6f * (1f - t * 0.5f) + 0.5f, first, fade * 0.8f);
        }
    }

    private void stars(float age, int first, int second, boolean sparkles) {
        if (!sparkles) {
            ground(22f, first, 0.35f);
        }
        for (int i = 0; i < 20; i++) {
            float s = hash(i * 5 + 17);
            float ang = s * 6.283f + age * 0.01f * (hash(i + 30) > 0.5f ? 1f : -1f);
            float r = 7f + 7f * hash(i + 31);
            float y = FEET - 4f - 30f * hash(i + 32) + (float) Math.sin(age * 0.04f + s * 7f) * 1.5f;
            float twinkle = (float) Math.pow(0.5f + 0.5f * Math.sin(age * 0.18f + s * 40f), 2.0);
            float x = (float) Math.cos(ang) * r, z = (float) Math.sin(ang) * r;
            if (sparkles) {
                sprite(x, y, z, 2.2f + 2.4f * twinkle, mix(second, 0xFFFFFFFF, 0.4f), 0.4f + 0.6f * twinkle);
            } else {
                sprite(x, y, z, 5f, first, 0.12f + 0.2f * twinkle);
            }
        }
        if (!sparkles) {
            for (int i = 0; i < 12; i++) {
                float s = hash(i + 300);
                float t = frac(age / 80f + s);
                float ang = s * 6.283f + t * 3f;
                float r = 3f + 8f * hash(i + 310);
                sprite((float) Math.cos(ang) * r, FEET - t * 32f, (float) Math.sin(ang) * r, 1.2f, second, (float) Math.sin(Math.PI * t) * 0.7f);
            }
        }
    }

    private void captureBillboard() {
        MATRIX.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MATRIX);
        rightX = MATRIX.get(0);
        rightY = MATRIX.get(4);
        rightZ = MATRIX.get(8);
        upX = MATRIX.get(1);
        upY = MATRIX.get(5);
        upZ = MATRIX.get(9);
        float rl = (float) Math.sqrt(rightX * rightX + rightY * rightY + rightZ * rightZ);
        float ul = (float) Math.sqrt(upX * upX + upY * upY + upZ * upZ);
        if (rl < 1.0e-6f || ul < 1.0e-6f) {
            rightX = 1f;
            rightY = rightZ = 0f;
            upY = -1f;
            upX = upZ = 0f;
            return;
        }
        rightX /= rl;
        rightY /= rl;
        rightZ /= rl;
        upX /= ul;
        upY /= ul;
        upZ /= ul;
    }

    private static boolean disableLightmap() {
        boolean enabled = GlStateManager.isTexture2DEnabled(OpenGlHelper.lightmapTexUnit - OpenGlHelper.defaultTexUnit);
        OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        return enabled;
    }

    private static void restoreLightmap(boolean enabled) {
        if (enabled) {
            OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GlStateManager.enableTexture2D();
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        }
    }

    private static void begin() {
        Tessellator.getInstance().getWorldRenderer().begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
    }

    private static void draw() {
        Tessellator.getInstance().draw();
    }

    private void sprite(float x, float y, float z, float size, int c, float alpha) {
        if (alpha <= 0.01f || size <= 0f) {
            return;
        }
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
        float h = size;
        float ax = (rightX + upX) * h, ay = (rightY + upY) * h, az = (rightZ + upZ) * h;
        float bx = (rightX - upX) * h, by = (rightY - upY) * h, bz = (rightZ - upZ) * h;
        wr.pos(x - ax, y - ay, z - az).tex(0, 0).color(r, g, b, alpha).endVertex();
        wr.pos(x + bx, y + by, z + bz).tex(1, 0).color(r, g, b, alpha).endVertex();
        wr.pos(x + ax, y + ay, z + az).tex(1, 1).color(r, g, b, alpha).endVertex();
        wr.pos(x - bx, y - by, z - bz).tex(0, 1).color(r, g, b, alpha).endVertex();
    }

    private static void ground(float radius, int c, float alpha) {
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
        float y = FEET - 0.2f;
        wr.pos(-radius, y, -radius).tex(0, 0).color(r, g, b, alpha).endVertex();
        wr.pos(radius, y, -radius).tex(1, 0).color(r, g, b, alpha).endVertex();
        wr.pos(radius, y, radius).tex(1, 1).color(r, g, b, alpha).endVertex();
        wr.pos(-radius, y, radius).tex(0, 1).color(r, g, b, alpha).endVertex();
    }

    @Override
    public float previewCenterY() {
        return 9f;
    }

    @Override
    public float previewSize() {
        return 40f;
    }
}
