package avira.modules;

import java.util.ArrayList;
import java.util.List;

import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.ui.font.AviraFont.Align;
import net.minecraft.item.ItemStack;

public abstract class ItemCounterModule extends HudModule {

    protected interface Matcher {
        boolean matches(ItemStack stack);
    }

    protected final class Entry {
        final String name;
        final ItemStack icon;
        final Matcher matcher;
        final int sample;
        final BooleanSetting shown;

        Entry(String name, ItemStack icon, Matcher matcher, int sample) {
            this.name = name;
            this.icon = icon;
            this.matcher = matcher;
            this.sample = sample;
            this.shown = bool("Show " + name.toLowerCase(), true);
        }
    }

    private static final float PAD = 3f;
    private static final float ITEM = 16f;

    private final List<Entry> entries = new ArrayList<Entry>();
    protected final ModeSetting layout = mode("Layout", "Vertical", "Horizontal");
    protected final BooleanSetting hideEmpty = bool("Hide items you have none of", false);

    protected ItemCounterModule(String name, String description, boolean enabledByDefault, float defaultX, float defaultY) {
        super(name, description, enabledByDefault, defaultX, defaultY);
    }

    protected void count(String name, ItemStack icon, Matcher matcher, int sample) {
        entries.add(new Entry(name, icon, matcher, sample));
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && !visible(false).isEmpty();
    }

    private List<Object[]> visible(boolean preview) {
        List<Object[]> rows = new ArrayList<Object[]>();
        for (Entry entry : entries) {
            if (!entry.shown.get()) {
                continue;
            }
            int count = preview ? entry.sample : total(entry.matcher);
            if (count > 0 || !hideEmpty.get() || preview) {
                rows.add(new Object[] { entry, count });
            }
        }
        return rows;
    }

    private int total(Matcher matcher) {
        if (mc.thePlayer == null) {
            return 0;
        }
        int total = 0;
        for (ItemStack stack : mc.thePlayer.inventory.mainInventory) {
            if (stack != null && matcher.matches(stack)) {
                total += stack.stackSize;
            }
        }
        return total;
    }

    private boolean horizontal() {
        return layout.is("Horizontal");
    }

    private float textWidest(List<Object[]> rows, float scale) {
        float widest = textWidth("00", 8f, scale, true);
        for (Object[] row : rows) {
            widest = Math.max(widest, textWidth(String.valueOf(row[1]), 8f, scale, true));
        }
        return widest;
    }

    @Override
    protected float elementWidth(boolean preview) {
        List<Object[]> rows = visible(preview);
        if (horizontal()) {
            return PAD * 2f + Math.max(1, rows.size()) * (ITEM + 4f + textWidest(rows, 1f) + 6f) - 6f;
        }
        return PAD * 2f + ITEM + 4f + textWidest(rows, 1f) + 2f;
    }

    @Override
    protected float elementHeight(boolean preview) {
        int count = Math.max(1, visible(preview).size());
        return horizontal() ? PAD * 2f + ITEM : PAD * 2f + count * (ITEM + 2f) - 2f;
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        List<Object[]> rows = visible(preview);
        background(x, y, elementWidth(preview) * scale, elementHeight(preview) * scale, scale);
        float cell = (ITEM + 4f + 6f) * scale + textWidest(rows, scale);
        for (int i = 0; i < rows.size(); i++) {
            Entry entry = (Entry) rows.get(i)[0];
            int count = (Integer) rows.get(i)[1];
            float itemX = x + PAD * scale + (horizontal() ? i * cell : 0f);
            float itemY = y + PAD * scale + (horizontal() ? 0f : i * (ITEM + 2f) * scale);
            drawItem(entry.icon, itemX, itemY, scale);
            int color = count == 0 ? 0xFF8A8494 : textColor.get(i * 0.1f);
            drawText(String.valueOf(count), itemX + (ITEM + 4f) * scale, itemY + ITEM * scale / 2f, color, 8f, scale, true, Align.LEFT);
        }
    }
}
