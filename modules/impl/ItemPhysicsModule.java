package avira.modules.impl;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.item.EntityItem;

public class ItemPhysicsModule extends Module {

    private static final float SETTLE_SPEED = 540f;

    private final BooleanSetting tumble = bool("Tumble while falling", true);
    private final NumberSetting tumbleSpeed = number("Tumble speed", 0.25f, 2f, 0.25f, 1f, "x");
    private final BooleanSetting faceDown = bool("Random landing side", true);

    private final Map<Integer, float[]> states = new HashMap<Integer, float[]>();
    private final long base = System.nanoTime();

    public ItemPhysicsModule() {
        super("Item Physics", "Dropped items tumble through the air and land flat.", false);
    }

    @Override
    protected void onDisable() {
        states.clear();
    }

    @Override
    public void onTick() {
        if (mc.theWorld == null) {
            states.clear();
            return;
        }
        if (states.size() > 64) {
            Iterator<Integer> it = states.keySet().iterator();
            while (it.hasNext()) {
                if (mc.theWorld.getEntityByID(it.next()) == null) {
                    it.remove();
                }
            }
        }
    }

    public void transform(EntityItem item, double x, double y, double z, float partialTicks, IBakedModel model, boolean block) {
        float now = (System.nanoTime() - base) / 1.0e9f;
        float[] s = states.get(item.getEntityId());
        if (s == null) {
            float heading = (float) Math.toDegrees(Math.atan2(item.motionX, item.motionZ));
            boolean moving = item.motionX * item.motionX + item.motionZ * item.motionZ > 1.0e-4;
            s = new float[] { moving ? heading : item.getEntityId() * 47 % 360, block ? 0f : 90f, 0f, (item.getEntityId() & 1) == 0 ? 1f : -1f, now };
            states.put(item.getEntityId(), s);
        }
        float dt = Math.max(0f, Math.min(0.05f, now - s[4]));
        s[4] = now;
        double horizontal = Math.sqrt(item.motionX * item.motionX + item.motionZ * item.motionZ);
        double speed = horizontal + Math.abs(item.motionY) * 0.6;
        if (!item.onGround && tumble.get() && speed > 0.02) {
            float spin = (float) (220.0 + speed * 1600.0) * tumbleSpeed.get() * dt;
            s[1] += spin * s[3];
            s[2] += spin * 0.35f;
        } else {
            float pitchTarget = block ? Math.round(s[1] / 90f) * 90f : flatPitch(s[1]);
            float rollTarget = Math.round(s[2] / 90f) * 90f;
            if (!block) {
                rollTarget = Math.round(s[2] / 180f) * 180f;
            }
            s[1] = approach(s[1], pitchTarget, SETTLE_SPEED * dt);
            s[2] = approach(s[2], rollTarget, SETTLE_SPEED * dt);
        }
        float groundScale = model.getItemCameraTransforms().getTransform(ItemCameraTransforms.TransformType.GROUND).scale.y;
        float lift = item.onGround ? (block ? 0.25f * groundScale : 0.02f) : 0.25f * groundScale;
        GlStateManager.translate((float) x, (float) y + lift, (float) z);
        GlStateManager.rotate(s[0], 0f, 1f, 0f);
        GlStateManager.rotate(s[1], 1f, 0f, 0f);
        GlStateManager.rotate(s[2], 0f, 0f, 1f);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private float flatPitch(float pitch) {
        if (!faceDown.get()) {
            return 90f + Math.round((pitch - 90f) / 360f) * 360f;
        }
        return 90f + Math.round((pitch - 90f) / 180f) * 180f;
    }

    private static float approach(float value, float target, float step) {
        if (value < target) {
            return Math.min(target, value + step);
        }
        return Math.max(target, value - step);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.ITEM_PHYSICS, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
