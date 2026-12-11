package avira.modules.impl;

import java.util.Locale;
import java.util.regex.Pattern;

import avira.ClientSettings;
import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.Sounds;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.ui.Theme;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;

public class MentionsModule extends Module {

    private static final long TOAST = 4000L;

    private final ModeSetting sound = mode("Sound", Sounds.NAMES);
    private final NumberSetting volume = number("Volume", 10f, 100f, 5f, 70f, "%");
    private final BooleanSetting toast = bool("Show a popup", true);
    private final NumberSetting height = number("Popup height", 5f, 60f, 5f, 12f, "%").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return toast.get();
        }
    });

    private String lastMessage;
    private long shownAt;

    public MentionsModule() {
        super("Mentions", "Pings you when someone says your name in chat.", false);
    }

    @Override
    public void onChat(String text) {
        if (mc.thePlayer == null) {
            return;
        }
        String name = mc.thePlayer.getName();
        if (!text.toLowerCase(Locale.ROOT).contains(name.toLowerCase(Locale.ROOT))) {
            return;
        }
        Pattern own = Pattern.compile("^(\\[[^\\]]*\\] ?)*" + Pattern.quote(name) + "( \\[[^\\]]*\\])?:.*", Pattern.CASE_INSENSITIVE);
        if (own.matcher(text).matches() || !text.contains(":")) {
            return;
        }
        Sounds.play(sound.get(), volume.get() / 100f, 1.2f);
        lastMessage = text.length() > 70 ? text.substring(0, 67) + "..." : text;
        shownAt = Minecraft.getSystemTime();
    }

    @Override
    public void onRender2D(int width, int screenHeight, float partialTicks) {
        if (!toast.get() || lastMessage == null || !ClientSettings.get().popups.get()) {
            return;
        }
        long age = Minecraft.getSystemTime() - shownAt;
        if (age > TOAST) {
            return;
        }
        float alpha = age < 200L ? age / 200f : age > TOAST - 500L ? (TOAST - age) / 500f : 1f;
        RenderUtil.setOpacity(alpha);
        drawToast(lastMessage, width / 2f, screenHeight * height.get() / 100f, 1f);
        RenderUtil.setOpacity(1f);
    }

    private void drawToast(String message, float centerX, float centerY, float scale) {
        AviraFont label = Fonts.get(Face.SEMIBOLD, 7f * scale, RenderUtil.scaleFactor());
        AviraFont text = Fonts.get(Face.REGULAR, 7.5f * scale, RenderUtil.scaleFactor());
        float labelWidth = label.getWidth("MENTION", 0.1f);
        float w = labelWidth + text.getWidth(message, 0f) + 26f * scale;
        float h = 18f * scale;
        float x = centerX - w / 2f;
        RenderUtil.roundedRect(x, centerY - h / 2f, w, h, h / 2f, RenderUtil.withAlpha(0x140A1E, 0.85f));
        RenderUtil.roundedOutline(x, centerY - h / 2f, w, h, h / 2f, 1f / RenderUtil.scaleFactor(), RenderUtil.withAlpha(Theme.ACCENT, 0.7f));
        RenderUtil.roundedRect(x + 4f * scale, centerY - 5f * scale, labelWidth + 10f * scale, 10f * scale, 5f * scale, Theme.ACCENT);
        label.draw("MENTION", x + 9f * scale, centerY, 0xFFFFFFFF, 0.1f, Align.LEFT);
        text.draw(message, x + labelWidth + 19f * scale, centerY, 0xFFFFFFFF, 0f, Align.LEFT);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.MENTIONS, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
