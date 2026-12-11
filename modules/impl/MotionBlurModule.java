package avira.modules.impl;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.util.ResourceLocation;

public class MotionBlurModule extends Module {

    private final NumberSetting strength = number("Strength", 1f, 5f, 1f, 3f, "");

    private ShaderGroup applied;
    private int appliedLevel;
    private int failedLevel;

    public MotionBlurModule() {
        super("Motion Blur", "Smooths fast camera turns with a light blur.", false);
    }

    @Override
    public void onTick() {
        EntityRenderer renderer = mc.entityRenderer;
        if (renderer == null || mc.theWorld == null || !OpenGlHelper.shadersSupported) {
            return;
        }
        int level = Math.round(strength.get());
        ShaderGroup current = renderer.getShaderGroup();
        if (current != null && current != applied) {
            return;
        }
        if ((current == null || level != appliedLevel) && level != failedLevel) {
            renderer.loadClientShader(new ResourceLocation("shaders/post/avira_motion_blur_" + level + ".json"));
            applied = renderer.getShaderGroup();
            appliedLevel = level;
            failedLevel = applied == null ? level : 0;
        }
    }

    public boolean owns(ShaderGroup group) {
        return group != null && group == applied;
    }

    @Override
    protected void onDisable() {
        EntityRenderer renderer = mc.entityRenderer;
        if (renderer != null && applied != null && renderer.getShaderGroup() == applied) {
            renderer.stopUseShader();
        }
        applied = null;
        appliedLevel = 0;
        failedLevel = 0;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.MOTION_BLUR, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
