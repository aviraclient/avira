package avira.modules.impl;

import java.text.SimpleDateFormat;
import java.util.Date;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.Setting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

public class BetterChatModule extends Module {

    private static final int FIRST_ID = 0x41560000;

    private final BooleanSetting compact = bool("Stack repeated messages", true);
    private final BooleanSetting timestamps = bool("Timestamps", false);
    private final ModeSetting timeFormat = mode("Time format", "24 hour", "12 hour").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return timestamps.get();
        }
    });

    private String lastText;
    private int lastId;
    private int repeats;
    private int nextId = FIRST_ID;

    public BetterChatModule() {
        super("Better Chat", "Stacks repeated messages and adds timestamps.", false);
    }

    public boolean print(IChatComponent message) {
        if (!compact.get() && !timestamps.get() || mc.ingameGUI == null) {
            return false;
        }
        String text = message.getUnformattedText();
        int id;
        if (compact.get() && text.equals(lastText)) {
            repeats++;
            id = lastId;
        } else {
            repeats = 1;
            lastText = text;
            id = compact.get() ? nextId++ : 0;
            lastId = id;
            if (nextId > FIRST_ID + 100000) {
                nextId = FIRST_ID;
            }
        }
        IChatComponent line = message.createCopy();
        if (timestamps.get()) {
            String pattern = timeFormat.is("12 hour") ? "h:mm a" : "HH:mm";
            IChatComponent stamp = new ChatComponentText("[" + new SimpleDateFormat(pattern).format(new Date()) + "] ");
            stamp.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.DARK_GRAY));
            line = stamp.appendSibling(line);
        }
        if (repeats > 1) {
            IChatComponent count = new ChatComponentText(" (x" + repeats + ")");
            count.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GRAY));
            line.appendSibling(count);
        }
        mc.ingameGUI.getChatGUI().printChatMessageWithOptionalDeletion(line, id);
        return true;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.BETTER_CHAT, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
