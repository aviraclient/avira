package avira.modules.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

import avira.modules.Module;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.ui.Theme;
import avira.ui.font.AviraFont;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts;
import avira.ui.font.Fonts.Face;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;

public class DamageIndicatorsModule extends Module {

    private static final long LIFE = 1100L;
    private static final float GLYPH = 48f;

    private static final class Popup {
        final double x, y, z;
        final String text;
        final int color;
        final long born;

        Popup(double x, double y, double z, String text, int color, long born) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.text = text;
            this.color = color;
            this.born = born;
        }
    }

    private final ModeSetting targets = mode("Show for", "Players", "Mobs");
    private final ModeSetting unit = mode("Unit", "Health", "Hearts");
    private final ColorSetting damageColor = color("Damage color", Theme.BAD);
    private final BooleanSetting healing = bool("Show healing", false);
    private final ColorSetting healingColor = color("Healing color", Theme.GOOD).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return healing.get();
        }
    });
    private final NumberSetting size = number("Size", 0.5f, 2f, 0.1f, 1f, "x");
    private final NumberSetting range = number("Range", 8f, 48f, 4f, 24f, " blocks");

    private static final long HIT_WINDOW = 3000L;

    private final Map<Integer, Float> lastHealth = new HashMap<Integer, Float>();
    private final Map<Integer, Long> hitAt = new HashMap<Integer, Long>();
    private final List<Popup> popups = new ArrayList<Popup>();
    private final Random random = new Random();
    private Object lastWorld;

    public DamageIndicatorsModule() {
        super("Damage Indicators", "Floating numbers show the damage you deal to your target.", false);
    }

    @Override
    protected void onDisable() {
        lastHealth.clear();
        hitAt.clear();
        popups.clear();
    }

    @Override
    public void onAttack(Entity target) {
        hitAt.put(target.getEntityId(), Minecraft.getSystemTime());
    }

    @Override
    public void onTick() {
        if (mc.theWorld == null || mc.thePlayer == null) {
            onDisable();
            return;
        }
        if (mc.theWorld != lastWorld) {
            lastWorld = mc.theWorld;
            onDisable();
        }
        long now = Minecraft.getSystemTime();
        Map<Integer, Float> seen = new HashMap<Integer, Float>();
        double maxSq = range.get() * range.get();
        for (Entity entity : mc.theWorld.loadedEntityList) {
            if (!(entity instanceof EntityLivingBase) || entity == mc.thePlayer || entity instanceof EntityArmorStand) {
                continue;
            }
            if (targets.is("Players") && !(entity instanceof EntityPlayer)) {
                continue;
            }
            if (entity.getDistanceSqToEntity(mc.thePlayer) > maxSq) {
                continue;
            }
            Long hit = hitAt.get(entity.getEntityId());
            if (hit == null || now - hit > HIT_WINDOW) {
                continue;
            }
            float health = ((EntityLivingBase) entity).getHealth();
            seen.put(entity.getEntityId(), health);
            Float before = lastHealth.get(entity.getEntityId());
            if (before == null) {
                continue;
            }
            float change = health - before;
            if (change < -0.05f || healing.get() && change > 0.05f) {
                double x = entity.posX + (random.nextDouble() - 0.5) * entity.width;
                double y = entity.posY + entity.height + 0.15 + random.nextDouble() * 0.35;
                double z = entity.posZ + (random.nextDouble() - 0.5) * entity.width;
                popups.add(new Popup(x, y, z, format(change), change < 0f ? damageColor.get() : healingColor.get(), now));
            }
        }
        lastHealth.clear();
        lastHealth.putAll(seen);
    }

    private String format(float change) {
        float amount = Math.abs(change) / (unit.is("Hearts") ? 2f : 1f);
        String number = String.format(Locale.ROOT, "%.1f", amount);
        if (number.endsWith(".0")) {
            number = number.substring(0, number.length() - 2);
        }
        return (change < 0f ? "-" : "+") + number;
    }

    @Override
    public void onRender3D(float partialTicks) {
        if (popups.isEmpty()) {
            return;
        }
        RenderManager renderManager = mc.getRenderManager();
        AviraFont font = Fonts.get(Face.SEMIBOLD, GLYPH, 1);
        long now = Minecraft.getSystemTime();
        GlStateManager.pushMatrix();
        mc.entityRenderer.disableLightmap();
        GlStateManager.disableLighting();
        GlStateManager.disableFog();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);
        Iterator<Popup> it = popups.iterator();
        while (it.hasNext()) {
            Popup popup = it.next();
            float t = (now - popup.born) / (float) LIFE;
            if (t >= 1f) {
                it.remove();
                continue;
            }
            float pop = t < 0.15f ? 0.6f + t / 0.15f * 0.6f : 1.2f - Math.min(0.2f, (t - 0.15f) * 0.5f);
            float alpha = t < 0.65f ? 1f : 1f - (t - 0.65f) / 0.35f;
            float rise = (float) (1.0 - Math.pow(1.0 - t, 2.0)) * 0.7f;
            float k = 0.45f * size.get() * pop / GLYPH;
            GlStateManager.pushMatrix();
            GlStateManager.translate(popup.x - renderManager.viewerPosX, popup.y + rise - renderManager.viewerPosY, popup.z - renderManager.viewerPosZ);
            GlStateManager.rotate(-renderManager.playerViewY, 0f, 1f, 0f);
            GlStateManager.rotate(renderManager.playerViewX, 1f, 0f, 0f);
            GlStateManager.scale(-k, -k, k);
            font.draw(popup.text, GLYPH * 0.05f, GLYPH * 0.05f, RenderUtil.withAlpha(0x000000, 0.5f * alpha), 0f, Align.CENTER);
            font.draw(popup.text, 0f, 0f, RenderUtil.withAlpha(popup.color, alpha), 0f, Align.CENTER);
            GlStateManager.popMatrix();
        }
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        float glyph = maxHeight * 0.32f;
        AviraFont font = Fonts.get(Face.SEMIBOLD, glyph, RenderUtil.scaleFactor());
        String big = unit.is("Hearts") ? "-3.5" : "-7";
        String small = unit.is("Hearts") ? "-1" : "-2";
        font.draw(big, centerX - maxHeight * 0.2f, centerY - maxHeight * 0.05f, damageColor.get(), 0f, Align.CENTER);
        AviraFont smallFont = Fonts.get(Face.SEMIBOLD, glyph * 0.65f, RenderUtil.scaleFactor());
        smallFont.draw(small, centerX + maxHeight * 0.38f, centerY - maxHeight * 0.28f, RenderUtil.withAlpha(damageColor.get(), 0.6f), 0f, Align.CENTER);
        if (healing.get()) {
            smallFont.draw("+2", centerX + maxHeight * 0.3f, centerY + maxHeight * 0.25f, healingColor.get(), 0f, Align.CENTER);
        }
    }
}
