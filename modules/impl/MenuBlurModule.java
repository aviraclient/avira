package avira.modules.impl;

import avira.AviraClient;
import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.util.ResourceLocation;

public class MenuBlurModule extends Module {

    private final ModeSetting strength = mode("Strength", "Light", "Medium", "Strong");
    private final BooleanSetting chat = bool("Blur behind chat", false);

    private ShaderGroup applied;
    private int appliedLevel;
    private int failedLevel;

    public MenuBlurModule() {
        super("Menu Blur", "Blurs the world behind menus and inventories.", false);
    }

    @Override
    public void onTick() {
        EntityRenderer renderer = mc.entityRenderer;
        if (renderer == null || mc.theWorld == null || !OpenGlHelper.shadersSupported) {
            return;
        }
        ShaderGroup current = renderer.getShaderGroup();
        boolean wanted = mc.currentScreen != null && (chat.get() || !(mc.currentScreen instanceof GuiChat));
        if (!wanted) {
            if (applied != null && current == applied) {
                renderer.stopUseShader();
            }
            applied = null;
            appliedLevel = 0;
            return;
        }
        int level = strength.getIndex() + 1;
        if (current != null && current == applied && level == appliedLevel) {
            return;
        }
        if (current != null && current != applied && !motionBlurOwns(current) || level == failedLevel) {
            return;
        }
        renderer.loadClientShader(new ResourceLocation("shaders/post/avira_menu_blur_" + level + ".json"));
        applied = renderer.getShaderGroup();
        appliedLevel = level;
        failedLevel = applied == null ? level : 0;
    }

    private static boolean motionBlurOwns(ShaderGroup group) {
        MotionBlurModule blur = AviraClient.getInstance.getModuleManager.get(MotionBlurModule.class);
        return blur != null && blur.owns(group);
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
        Previews.icon(Icons.MENU_BLUR, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
