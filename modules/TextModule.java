package avira.modules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import avira.modules.settings.BooleanSetting;
import avira.ui.font.AviraFont.Align;

public abstract class TextModule extends HudModule {

    private static final float PAD = 6f;
    private static final float PILL_HEIGHT = 18f;
    private static final float ROW = 11f;

    protected final BooleanSetting showLabel = bool("Show label", true);

    private List<String[]> rows;
    private int rowsFrame = -1;
    private boolean rowsPreview;

    protected TextModule(String name, String description, boolean enabledByDefault, float defaultX, float defaultY) {
        super(name, description, enabledByDefault, defaultX, defaultY);
    }

    protected List<String[]> entries(boolean preview) {
        return Collections.singletonList(new String[] { label(), value(preview) });
    }

    protected String label() {
        return "";
    }

    protected String value(boolean preview) {
        return "";
    }

    protected boolean labelFirst() {
        return false;
    }

    protected int valueColor(boolean preview) {
        return accentColor.get();
    }

    private List<String[]> rows(boolean preview) {
        if (rows == null || rowsFrame != frame() || rowsPreview != preview) {
            rows = entries(preview);
            rowsFrame = frame();
            rowsPreview = preview;
        }
        return rows;
    }

    private boolean labelShown(String[] entry) {
        return showLabel.get() && !entry[0].isEmpty();
    }

    @Override
    protected List<String> vanillaLines(boolean preview) {
        List<String> lines = new ArrayList<String>();
        for (String[] entry : rows(preview)) {
            lines.add(bracket(labelShown(entry) ? entry[0] + ": " + entry[1] : entry[1]));
        }
        return lines;
    }

    @Override
    protected float elementWidth(boolean preview) {
        List<String[]> entries = rows(preview);
        if (entries.size() == 1) {
            return pillLayout(entries.get(0), 1f)[2];
        }
        return PAD * 2f + labelColumn(entries, 1f) + valueColumn(entries, 1f);
    }

    @Override
    protected float elementHeight(boolean preview) {
        List<String[]> entries = rows(preview);
        return entries.size() == 1 ? PILL_HEIGHT : PAD + entries.size() * ROW + 1f;
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        List<String[]> entries = rows(preview);
        background(x, y, elementWidth(preview) * scale, elementHeight(preview) * scale, scale);
        if (entries.size() == 1) {
            String[] entry = entries.get(0);
            float[] l = pillLayout(entry, scale);
            float middle = y + PILL_HEIGHT * scale / 2f;
            boolean first = labelFirst();
            if (labelShown(entry)) {
                drawText(entry[0], x + (first ? PAD * scale : l[1]), middle, textColor.get(), 7.5f, scale, false, Align.LEFT);
            }
            drawText(entry[1], x + (first && labelShown(entry) ? l[1] : PAD * scale), middle, valueColor(preview), 10f, scale, true, Align.LEFT);
            return;
        }
        float labels = labelColumn(entries, scale);
        float rowY = y + (PAD / 2f + ROW / 2f + 0.5f) * scale;
        for (int i = 0; i < entries.size(); i++) {
            String[] entry = entries.get(i);
            if (labelShown(entry)) {
                drawText(entry[0], x + PAD * scale, rowY, accentColor.get(i * 0.1f), 7.5f, scale, true, Align.LEFT);
            }
            drawText(entry[1], x + PAD * scale + labels, rowY, textColor.get(i * 0.1f), 7.5f, scale, false, Align.LEFT);
            rowY += ROW * scale;
        }
    }

    private float[] pillLayout(String[] entry, float scale) {
        boolean label = labelShown(entry);
        float labelWidth = label ? textWidth(entry[0], 7.5f, scale, false) : 0f;
        float valueWidth = textWidth(entry[1], 10f, scale, true);
        float firstWidth = labelFirst() && label ? labelWidth : valueWidth;
        float secondWidth = labelFirst() && label ? valueWidth : labelWidth;
        float second = PAD * scale + firstWidth + (label ? 3f * scale : 0f);
        return new float[] { 0f, second, second + secondWidth + PAD * scale };
    }

    private float labelColumn(List<String[]> entries, float scale) {
        float widest = 0f;
        for (String[] entry : entries) {
            if (labelShown(entry)) {
                widest = Math.max(widest, textWidth(entry[0], 7.5f, scale, true) + 5f * scale);
            }
        }
        return widest;
    }

    private float valueColumn(List<String[]> entries, float scale) {
        float widest = 0f;
        for (String[] entry : entries) {
            widest = Math.max(widest, textWidth(entry[1], 7.5f, scale, false));
        }
        return widest;
    }
}
