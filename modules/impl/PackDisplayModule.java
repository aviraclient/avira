package avira.modules.impl;

import java.util.List;
import java.util.Locale;

import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.music.Lyrics;
import avira.ui.font.AviraFont.Align;
import avira.ui.render.RenderUtil;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.util.EnumChatFormatting;

public class PackDisplayModule extends HudModule {

    private static final float PAD = 4f;
    private static final float ICON = 16f;

    private final BooleanSetting showIcon = bool("Show pack icon", true);
    private final BooleanSetting showCount = bool("Show how many packs", false);

    public PackDisplayModule() {
        super("Pack Display", "Shows the resource pack you're using.", false, 0.01f, 0.88f);
    }

    private ResourcePackRepository.Entry top() {
        List<ResourcePackRepository.Entry> entries = mc.getResourcePackRepository().getRepositoryEntries();
        return entries.isEmpty() ? null : entries.get(0);
    }

    private String name(boolean preview) {
        if (preview) {
            return "Avira 16x";
        }
        ResourcePackRepository.Entry entry = top();
        if (entry == null) {
            return "Default";
        }
        String name = Lyrics.clean(EnumChatFormatting.getTextWithoutFormattingCodes(entry.getResourcePackName()));
        if (name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            name = name.substring(0, name.length() - 4);
        }
        int count = mc.getResourcePackRepository().getRepositoryEntries().size();
        return showCount.get() && count > 1 ? name + " +" + (count - 1) : name;
    }

    private boolean icon(boolean preview) {
        return showIcon.get() && (preview || top() != null);
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null;
    }

    @Override
    protected float elementWidth(boolean preview) {
        return PAD * 2f + (icon(preview) ? ICON + 5f : 0f) + textWidth(name(preview), 7.5f, 1f, false);
    }

    @Override
    protected float elementHeight(boolean preview) {
        return PAD * 2f + (icon(preview) ? ICON : 10f);
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        float w = elementWidth(preview) * scale;
        float h = elementHeight(preview) * scale;
        background(x, y, w, h, scale);
        float textX = x + PAD * scale;
        if (icon(preview)) {
            float size = ICON * scale;
            if (preview) {
                RenderUtil.roundedRect(textX, y + PAD * scale, size, size, 2f * scale, accentColor.get());
            } else {
                top().bindTexturePackIcon(mc.getTextureManager());
                RenderUtil.textureRegion(textX, y + PAD * scale, size, size, 0f, 0f, 1f, 1f, 0xFFFFFFFF);
            }
            textX += (ICON + 5f) * scale;
        }
        drawText(name(preview), textX, y + h / 2f, textColor.get(), 7.5f, scale, false, Align.LEFT);
    }
}
