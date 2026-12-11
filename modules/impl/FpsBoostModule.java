package avira.modules.impl;

import java.util.Random;

import org.lwjgl.opengl.Display;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityItemFrame;

public class FpsBoostModule extends Module {

    private final NumberSetting particles = number("Particles", 0f, 100f, 10f, 50f, "%");
    private final BooleanSetting armorStands = bool("Hide armor stands", false);
    private final BooleanSetting itemFrames = bool("Hide item frames", false);
    private final NumberSetting entityDistance = number("Entity render distance", 16f, 128f, 8f, 128f, " blocks");
    private final NumberSetting tileDistance = number("Chest and sign distance", 16f, 64f, 8f, 64f, " blocks");
    private final BooleanSetting shadows = bool("Hide entity shadows", false);
    private final BooleanSetting clouds = bool("Hide clouds", false);
    private final BooleanSetting glint = bool("Hide enchant glint", false);
    private final BooleanSetting simpleItems = bool("Simple dropped items", true);
    private final NumberSetting nametagDistance = number("Name tag distance", 8f, 64f, 4f, 64f, " blocks");
    private final BooleanSetting stuckArrows = bool("Hide arrows stuck in players", false);
    private final BooleanSetting backgroundLimit = bool("Limit FPS in background", true);
    private final NumberSetting backgroundFps = number("Background FPS", 5f, 60f, 5f, 15f, "").visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return backgroundLimit.get();
        }
    });

    private final Random random = new Random();

    public FpsBoostModule() {
        super("FPS Boost", "Fewer particles, shadows and entities for smoother fights.", false);
    }

    public boolean dropParticle() {
        return random.nextFloat() * 100f >= particles.get();
    }

    public boolean hides(Entity entity) {
        if (armorStands.get() && entity instanceof EntityArmorStand && !entity.hasCustomName()) {
            return true;
        }
        if (itemFrames.get() && entity instanceof EntityItemFrame) {
            return true;
        }
        if (entityDistance.get() >= 128f || mc.getRenderViewEntity() == null || entity == mc.getRenderViewEntity()) {
            return false;
        }
        return entity.getDistanceSqToEntity(mc.getRenderViewEntity()) > entityDistance.get() * entityDistance.get();
    }

    public boolean showsTileEntity(double distanceSq) {
        return tileDistance.get() >= 64f || distanceSq <= tileDistance.get() * tileDistance.get();
    }

    public boolean hidesShadows() {
        return shadows.get();
    }

    public boolean hidesClouds() {
        return clouds.get();
    }

    public boolean hidesGlint() {
        return glint.get();
    }

    public boolean showsLabel(double distanceSq) {
        return nametagDistance.get() >= 64f || distanceSq <= nametagDistance.get() * nametagDistance.get();
    }

    public boolean hidesStuckArrows() {
        return stuckArrows.get();
    }

    public int framerateLimit(int limit) {
        if (!backgroundLimit.get() || Display.isActive()) {
            return limit;
        }
        return Math.min(limit, Math.round(backgroundFps.get()));
    }

    public int droppedItemCopies(int copies) {
        return simpleItems.get() ? 1 : copies;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.FPS_BOOST, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
