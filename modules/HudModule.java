package avira.modules;

import java.util.List;

import avira.ClientSettings;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.ui.Style;
import avira.ui.Theme;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts;
import avira.ui.font.Fonts.Face;
import avira.ui.render.RenderUtil;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;

public abstract class HudModule extends Module {

    public static final float MIN_SCALE = 0.5f;
    public static final float MAX_SCALE = 2.5f;

    protected final ModeSetting style = mode("Style", "Modern", "Vanilla");
    protected final ColorSetting textColor = color("Text color", 0xFFFFFFFF);
    protected final ColorSetting accentColor = color("Accent color", Theme.ACCENT).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return !vanilla();
        }
    });
    protected final BooleanSetting background = bool("Background", true);
    protected final NumberSetting backgroundOpacity = number("Background opacity", 0f, 100f, 5f, 60f, "%").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return background.get();
        }
    });
    protected final BooleanSetting tint = bool("Tinted background", false).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return background.get() && !vanilla();
        }
    });
    protected final NumberSetting corners = number("Corner roundness", 0f, 8f, 1f, 3f, " px").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return background.get() && !vanilla();
        }
    });
    protected final ModeSetting border = mode("Border", "Subtle", "Color", "None").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return background.get() && !vanilla();
        }
    });
    protected final ColorSetting borderColor = color("Border color", Theme.ACCENT).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return background.get() && !vanilla() && border.is("Color");
        }
    });
    protected final BooleanSetting textShadow = bool("Text shadow", true).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return vanilla();
        }
    });
    protected final BooleanSetting brackets = bool("Brackets", true).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return vanilla() && vanillaLines(true) != null;
        }
    });

    private static int frame;

    private final float defaultX, defaultY;
    private float x, y;
    private float scale = 1f;

    protected HudModule(String name, String description, boolean enabledByDefault, float defaultX, float defaultY) {
        super(name, description, enabledByDefault);
        this.defaultX = defaultX;
        this.defaultY = defaultY;
        this.x = defaultX;
        this.y = defaultY;
    }

    public static void nextFrame() {
        frame++;
    }

    protected static int frame() {
        return frame;
    }

    protected abstract float elementWidth(boolean preview);

    protected abstract float elementHeight(boolean preview);

    protected abstract void renderElement(float x, float y, float scale, boolean preview);

    protected List<String> vanillaLines(boolean preview) {
        return null;
    }

    public boolean hasLiveData() {
        return true;
    }

    protected float width(boolean preview) {
        List<String> lines = vanilla() ? vanillaLines(preview) : null;
        if (lines == null) {
            return elementWidth(preview);
        }
        float widest = 0f;
        for (String line : lines) {
            widest = Math.max(widest, mc.fontRendererObj.getStringWidth(line) * textScale());
        }
        return widest + linePad() * 2f;
    }

    protected float height(boolean preview) {
        List<String> lines = vanilla() ? vanillaLines(preview) : null;
        return lines == null ? elementHeight(preview) : lines.size() * 10f * textScale() - 1f + linePad() * 2f;
    }

    public void render(float x, float y, float scale, boolean preview) {
        List<String> lines = vanilla() ? vanillaLines(preview) : null;
        if (lines == null) {
            renderElement(x, y, scale, preview);
            return;
        }
        background(x, y, width(preview) * scale, height(preview) * scale, scale);
        float pad = linePad() * scale;
        for (int i = 0; i < lines.size(); i++) {
            drawText(lines.get(i), x + pad, y + pad + (i * 10f + 3.5f) * textScale() * scale, textColor.get(i * 0.1f), 8f, scale, false, Align.LEFT);
        }
    }

    private float linePad() {
        return background.get() ? 2f : 0f;
    }

    public float getWidth() {
        return width(!hasLiveData());
    }

    public float getHeight() {
        return height(!hasLiveData());
    }

    public void draw(int screenWidth, int screenHeight, boolean editing) {
        boolean preview = editing && !hasLiveData();
        if (!preview && !hasLiveData()) {
            return;
        }
        render(getScreenX(screenWidth), getScreenY(screenHeight), getRenderScale(), preview);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        float w = width(true);
        float h = height(true);
        float fit = Math.min(1.5f, Math.min(maxWidth / w, maxHeight / h));
        render(centerX - w * fit / 2f, centerY - h * fit / 2f, fit, true);
    }

    protected boolean vanilla() {
        return style.is("Vanilla");
    }

    protected String bracket(String text) {
        return brackets.get() ? "[" + text + "]" : text;
    }

    private static float textScale() {
        return ClientSettings.get().hudTextSize.get() / 100f;
    }

    protected float textWidth(String text, float size, float scale, boolean bold) {
        size *= textScale();
        if (vanilla()) {
            return mc.fontRendererObj.getStringWidth(text) * scale * size / 8f;
        }
        return font(bold ? Face.SEMIBOLD : Face.REGULAR, size * scale).getWidth(text, 0f);
    }

    protected float drawText(String text, float x, float centerY, int color, float size, float scale, boolean bold, Align align) {
        size *= textScale();
        if (!vanilla()) {
            AviraFont font = font(bold ? Face.SEMIBOLD : Face.REGULAR, size * scale);
            if (Style.modern() && (color >>> 24) > 0x40) {
                float offset = Math.max(1f / RenderUtil.scaleFactor(), 0.45f * scale);
                font.draw(text, x + offset, centerY + offset, RenderUtil.withAlpha(0x000000, 0.38f * (color >>> 24) / 255f), 0f, align);
            }
            return font.draw(text, x, centerY, color, 0f, align);
        }
        float k = scale * size / 8f;
        float w = mc.fontRendererObj.getStringWidth(text) * k;
        float left = align == Align.CENTER ? x - w / 2f : align == Align.RIGHT ? x - w : x;
        GlStateManager.pushMatrix();
        GlStateManager.translate(left, centerY - 3.5f * k, 0f);
        GlStateManager.scale(k, k, 1f);
        mc.fontRendererObj.drawString(text, 0f, 0f, RenderUtil.applyOpacity(color), textShadow.get());
        GlStateManager.popMatrix();
        GlStateManager.color(1f, 1f, 1f, 1f);
        return left + w;
    }

    protected void background(float x, float y, float w, float h, float scale) {
        if (!background.get()) {
            return;
        }
        float opacity = backgroundOpacity.get() / 100f;
        if (vanilla()) {
            RenderUtil.rect(x, y, x + w, y + h, RenderUtil.withAlpha(0x000000, opacity * 0.8f));
        } else {
            float radius = corners.get() * scale;
            int base = Style.modern() ? 0xFF0E0F12 : 0xFF100A16;
            int fill = tint.get() ? RenderUtil.lerpColor(base, accentColor.get(), 0.2f) & 0xFFFFFF : base & 0xFFFFFF;
            if (radius > 0f) {
                RenderUtil.roundedRect(x, y, w, h, radius, RenderUtil.withAlpha(fill, opacity));
            } else {
                RenderUtil.rect(x, y, x + w, y + h, RenderUtil.withAlpha(fill, opacity));
            }
            if (!border.is("None")) {
                int line = border.is("Color") ? RenderUtil.withAlpha(borderColor.get() & 0xFFFFFF, 0.85f) : RenderUtil.withAlpha(0xFFFFFF, (Style.modern() ? 0.075f : 0.1f) * opacity / 0.6f);
                RenderUtil.roundedOutline(x, y, w, h, Math.max(0.5f, radius), (border.is("Color") ? 1.5f : 1f) / RenderUtil.scaleFactor(), line);
            }
        }
    }

    protected static void drawItem(ItemStack stack, float x, float y, float scale) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0f);
        GlStateManager.scale(scale, scale, 1f);
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    protected static AviraFont font(Face face, float size) {
        return Fonts.get(face, size, RenderUtil.scaleFactor());
    }

    public float getRenderScale() {
        return scale * Math.min(1f, 2f / RenderUtil.scaleFactor());
    }

    public float getScreenX(int screenWidth) {
        return Math.max(0f, Math.min(x * screenWidth, screenWidth - getWidth() * getRenderScale()));
    }

    public float getScreenY(int screenHeight) {
        return Math.max(0f, Math.min(y * screenHeight, screenHeight - getHeight() * getRenderScale()));
    }

    public void setScreenPosition(float screenX, float screenY, int screenWidth, int screenHeight) {
        x = screenX / screenWidth;
        y = screenY / screenHeight;
    }

    public float getScale() {
        return scale;
    }

    public void setScale(float scale) {
        this.scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale));
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public void setPosition(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void resetLayout() {
        x = defaultX;
        y = defaultY;
        scale = 1f;
    }
}
