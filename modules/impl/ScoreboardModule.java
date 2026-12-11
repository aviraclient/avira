package avira.modules.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import avira.modules.HudModule;
import avira.modules.settings.BooleanSetting;
import avira.ui.render.RenderUtil;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;

public class ScoreboardModule extends HudModule {

    private static final float PAD = 3f;
    private static final float LINE = 9f;
    private static final float TITLE = 11f;
    private static final int NUMBER_COLOR = 0xFFFF5555;

    private static final String[] SAMPLE = { "\u00A77Server 12A", "", "Diamond II in \u00A7a4:21", "",
            "\u00A7cR \u00A7fRed: \u00A7a\u2714", "\u00A79B \u00A7fBlue: \u00A7a\u2714", "\u00A7aG \u00A7fGreen: \u00A77YOU",
            "\u00A7eY \u00A7fYellow: \u00A7c\u2718", "", "Kills: \u00A7a3", "Final Kills: \u00A7a1", "", "\u00A7eplay.example.net" };

    private final BooleanSetting hideNumbers = bool("Hide red numbers", true);
    private final BooleanSetting titleBar = bool("Title bar", true);

    private ScoreObjective objective;

    public ScoreboardModule() {
        super("Scoreboard", "Move, resize and restyle the sidebar scoreboard.", false, 1f, 0.3f);
    }

    public void setObjective(ScoreObjective objective) {
        this.objective = objective;
    }

    @Override
    public boolean hasLiveData() {
        return objective != null && mc.theWorld != null;
    }

    private String title(boolean preview) {
        return preview ? "\u00A7e\u00A7lBED WARS" : objective.getDisplayName();
    }

    private List<String[]> lines(boolean preview) {
        List<String[]> lines = new ArrayList<String[]>();
        if (preview) {
            for (int i = 0; i < SAMPLE.length; i++) {
                lines.add(new String[] { SAMPLE[i], String.valueOf(SAMPLE.length - i) });
            }
            return lines;
        }
        Scoreboard scoreboard = objective.getScoreboard();
        Collection<Score> scores = scoreboard.getSortedScores(objective);
        List<Score> shown = new ArrayList<Score>();
        for (Score score : scores) {
            if (score.getPlayerName() != null && !score.getPlayerName().startsWith("#")) {
                shown.add(score);
            }
        }
        if (shown.size() > 15) {
            shown = shown.subList(shown.size() - 15, shown.size());
        }
        for (int i = shown.size() - 1; i >= 0; i--) {
            Score score = shown.get(i);
            String name = ScorePlayerTeam.formatPlayerName(scoreboard.getPlayersTeam(score.getPlayerName()), score.getPlayerName());
            lines.add(new String[] { name, String.valueOf(score.getScorePoints()) });
        }
        return lines;
    }

    private float lineWidth(String[] line) {
        float width = mc.fontRendererObj.getStringWidth(line[0]);
        return hideNumbers.get() ? width : width + 6f + mc.fontRendererObj.getStringWidth(line[1]);
    }

    @Override
    protected float elementWidth(boolean preview) {
        float widest = mc.fontRendererObj.getStringWidth(title(preview));
        for (String[] line : lines(preview)) {
            widest = Math.max(widest, lineWidth(line));
        }
        return widest + PAD * 2f;
    }

    @Override
    protected float elementHeight(boolean preview) {
        return TITLE + lines(preview).size() * LINE + PAD;
    }

    @Override
    protected void renderElement(float x, float y, float scale, boolean preview) {
        float w = elementWidth(preview) * scale;
        float h = elementHeight(preview) * scale;
        List<String[]> lines = lines(preview);
        background(x, y, w, h, scale);
        if (titleBar.get()) {
            if (vanilla()) {
                RenderUtil.rect(x, y, x + w, y + TITLE * scale, RenderUtil.withAlpha(0x000000, 0.25f));
            } else {
                RenderUtil.rect(x + 3f * scale, y + TITLE * scale, x + w - 3f * scale, y + TITLE * scale + Math.max(0.5f, 0.5f * scale),
                        RenderUtil.withAlpha(accentColor.get(), 0.7f));
            }
        }
        String title = title(preview);
        drawLine(title, x + (w - mc.fontRendererObj.getStringWidth(title) * scale) / 2f, y + 1.5f * scale, scale, textColor.get());
        float lineY = y + (TITLE + 1f) * scale;
        for (String[] line : lines) {
            drawLine(line[0], x + PAD * scale, lineY, scale, textColor.get());
            if (!hideNumbers.get()) {
                drawLine(line[1], x + w - (PAD + mc.fontRendererObj.getStringWidth(line[1])) * scale, lineY, scale, NUMBER_COLOR);
            }
            lineY += LINE * scale;
        }
    }

    private void drawLine(String text, float x, float y, float scale, int color) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0f);
        GlStateManager.scale(scale, scale, 1f);
        mc.fontRendererObj.drawString(text, 0f, 0f, RenderUtil.applyOpacity(color), vanilla() && textShadow.get());
        GlStateManager.popMatrix();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }
}
