package avira.modules.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.music.Lyrics;
import avira.ui.Theme;
import avira.ui.font.AviraFont.Align;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;

public class ItemPickupsModule extends HudModule {

    private static final float ROW = 14f;
    private static final float PAD = 3f;
    private static final long MERGE = 1500L;

    private static final class Change {
        final ItemStack icon;
        final String name;
        int amount;
        long time;

        Change(ItemStack icon, String name, int amount, long time) {
            this.icon = icon;
            this.name = name;
            this.amount = amount;
            this.time = time;
        }
    }

    private final BooleanSetting showLosses = bool("Show items you lose", false);
    private final NumberSetting duration = number("Show for", 1f, 8f, 0.5f, 3f, " s");
    private final NumberSetting maxRows = number("Max rows", 1f, 8f, 1f, 5f, "");

    private final Map<String, Integer> counts = new HashMap<String, Integer>();
    private final Map<String, ItemStack> samples = new HashMap<String, ItemStack>();
    private final List<Change> changes = new ArrayList<Change>();
    private Object world;

    public ItemPickupsModule() {
        super("Item Pickups", "Shows +3 Iron Ingot style popups when you pick things up.", false, 0.78f, 0.7f);
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null || mc.theWorld != world) {
            world = mc.theWorld;
            counts.clear();
            changes.clear();
            if (mc.thePlayer == null) {
                return;
            }
            snapshot(counts);
            return;
        }
        Map<String, Integer> now = new HashMap<String, Integer>();
        snapshot(now);
        long time = Minecraft.getSystemTime();
        for (Map.Entry<String, Integer> entry : now.entrySet()) {
            Integer before = counts.get(entry.getKey());
            int change = entry.getValue() - (before == null ? 0 : before);
            if (change > 0) {
                record(entry.getKey(), change, time);
            }
        }
        if (showLosses.get()) {
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                Integer after = now.get(entry.getKey());
                int change = (after == null ? 0 : after) - entry.getValue();
                if (change < 0) {
                    record(entry.getKey(), change, time);
                }
            }
        }
        counts.clear();
        counts.putAll(now);
        Iterator<Change> it = changes.iterator();
        while (it.hasNext()) {
            if (time - it.next().time > duration.get() * 1000f) {
                it.remove();
            }
        }
    }

    private void snapshot(Map<String, Integer> into) {
        for (ItemStack stack : mc.thePlayer.inventory.mainInventory) {
            if (stack == null) {
                continue;
            }
            String key = Item.getIdFromItem(stack.getItem()) + ":" + stack.getMetadata();
            Integer before = into.get(key);
            into.put(key, (before == null ? 0 : before) + stack.stackSize);
            if (!samples.containsKey(key)) {
                ItemStack sample = stack.copy();
                sample.stackSize = 1;
                samples.put(key, sample);
            }
        }
    }

    private void record(String key, int amount, long time) {
        for (Change change : changes) {
            if (change.name.equals(key) && time - change.time < MERGE && (change.amount > 0) == (amount > 0)) {
                change.amount += amount;
                change.time = time;
                return;
            }
        }
        changes.add(0, new Change(samples.get(key), key, amount, time));
        while (changes.size() > (int) maxRows.get()) {
            changes.remove(changes.size() - 1);
        }
    }

    private static String label(ItemStack stack) {
        return stack == null ? "Item" : Lyrics.clean(EnumChatFormatting.getTextWithoutFormattingCodes(stack.getDisplayName()));
    }

    private List<Object[]> rows(boolean preview) {
        List<Object[]> rows = new ArrayList<Object[]>();
        if (preview) {
            rows.add(new Object[] { new ItemStack(Items.iron_ingot), "+12 Iron Ingot", Theme.GOOD });
            rows.add(new Object[] { new ItemStack(Items.gold_ingot), "+3 Gold Ingot", Theme.GOOD });
            rows.add(new Object[] { new ItemStack(Items.diamond), "+1 Diamond", Theme.GOOD });
            return rows;
        }
        for (Change change : changes) {
            String text = (change.amount > 0 ? "+" : "") + change.amount + " " + label(change.icon);
            rows.add(new Object[] { change.icon, text, change.amount > 0 ? Theme.GOOD : Theme.BAD });
        }
        return rows;
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && !changes.isEmpty();
    }

    @Override
    protected float elementWidth(boolean preview) {
        float widest = 0f;
        for (Object[] row : rows(preview)) {
            widest = Math.max(widest, textWidth((String) row[1], 7f, 1f, false));
        }
        return PAD * 2f + 14f + widest;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return PAD * 2f + Math.max(1, rows(preview).size()) * ROW;
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        List<Object[]> rows = rows(preview);
        background(x, y, elementWidth(preview) * scale, elementHeight(preview) * scale, scale);
        long time = Minecraft.getSystemTime();
        for (int i = 0; i < rows.size(); i++) {
            Object[] row = rows.get(i);
            float alpha = 1f;
            if (!preview) {
                Change change = changes.get(i);
                float left = duration.get() * 1000f - (time - change.time);
                alpha = Math.max(0f, Math.min(1f, left / 400f));
            }
            float rowY = y + (PAD + i * ROW) * scale;
            if (row[0] != null) {
                drawItem((ItemStack) row[0], x + PAD * scale, rowY + 0.5f * scale, scale * 0.75f);
            }
            drawText((String) row[1], x + (PAD + 14f) * scale, rowY + ROW / 2f * scale, RenderUtil.withAlpha((Integer) row[2], alpha), 7f, scale, false,
                    Align.LEFT);
        }
    }
}
