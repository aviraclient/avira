package avira.modules.impl;

import java.util.Locale;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.Sounds;
import avira.modules.Toasts;
import avira.modules.settings.BooleanSetting;
import avira.ui.Theme;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;

public class BedAlertsModule extends Module {

    private static final int RED = Theme.BAD;
    private static final long TITLE = 3500L;

    private final BooleanSetting ownBed = bool("Your bed destroyed", true);
    private final BooleanSetting enemyBeds = bool("Enemy beds destroyed", true);
    private final BooleanSetting traps = bool("Trap set off", true);
    private final BooleanSetting sound = bool("Play a sound", true);

    private long ownBedAt;

    public BedAlertsModule() {
        super("Bed Alerts", "Big warnings when your bed breaks or a trap goes off.", false);
    }

    @Override
    public void onChat(String text) {
        String t = text.trim();
        if (t.startsWith("BED DESTRUCTION")) {
            if (t.contains("Your Bed")) {
                if (ownBed.get()) {
                    ownBedAt = Minecraft.getSystemTime();
                    if (sound.get()) {
                        Sounds.playId("mob.wither.death", 0.6f, 1.2f);
                    }
                }
            } else if (enemyBeds.get()) {
                int arrow = t.indexOf('>');
                Toasts.show("BED", arrow >= 0 ? t.substring(arrow + 1).trim() : t, 0xFFFFB347, 3000L);
                if (sound.get()) {
                    Sounds.play("Pling", 0.6f, 1.2f);
                }
            }
            return;
        }
        if (traps.get() && t.toLowerCase(Locale.ROOT).contains("trap was set off")) {
            Toasts.show("TRAP", t, RED, 3500L);
            if (sound.get()) {
                Sounds.play("Bass", 0.9f, 0.6f);
            }
        }
    }

    @Override
    public void onRender2D(int width, int height, float partialTicks) {
        long age = Minecraft.getSystemTime() - ownBedAt;
        if (ownBedAt == 0L || age > TITLE) {
            return;
        }
        float alpha = age < 150L ? age / 150f : age > TITLE - 600L ? (TITLE - age) / 600f : 1f;
        float scale = age < 200L ? 1.3f - age / 200f * 0.3f : 1f;
        int sf = RenderUtil.scaleFactor();
        RenderUtil.setOpacity(alpha);
        Fonts.get(Face.SEMIBOLD, 20f * scale, sf).draw("BED DESTROYED", width / 2f, height * 0.32f, RED, 0.08f, Align.CENTER);
        Fonts.get(Face.REGULAR, 8f, sf).draw("You will not respawn!", width / 2f, height * 0.32f + 18f, 0xFFFFFFFF, 0f, Align.CENTER);
        RenderUtil.setOpacity(1f);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.QP_BEDWARS, centerX, centerY, maxHeight, RED);
    }
}
