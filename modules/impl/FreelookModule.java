package avira.modules.impl;

import avira.modules.KeyActivation;
import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.Toasts;
import avira.modules.settings.ModeSetting;
import avira.screens.quickplay.Quickplay;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.entity.Entity;

public class FreelookModule extends Module {

    private final ModeSetting activation = mode("Activation", "Hold", "Toggle");
    private final ModeSetting perspective = mode("Camera", "Behind", "Front");

    private final KeyActivation key = new KeyActivation();
    private boolean active;
    private int previousView;
    private float yaw, pitch;

    private boolean swapped;
    private boolean warned;
    private float realYaw, realPrevYaw, realPitch, realPrevPitch;

    public FreelookModule() {
        super("Freelook", "Hold Left Alt to look around without turning.", false);
    }

    @Override
    public void onTick() {
        boolean wanted = mc.thePlayer != null && key.isActive(mc.gameSettings.keyBindFreelook, activation.is("Toggle"));
        if (wanted && Quickplay.onHypixel()) {
            if (!warned) {
                warned = true;
                Toasts.show("BLOCKED", "Freelook is not allowed on Hypixel", 0xFFFFB347, 3000L);
            }
            key.reset();
            wanted = false;
        } else if (!wanted) {
            warned = false;
        }
        if (wanted == active) {
            return;
        }
        active = wanted;
        if (active) {
            yaw = mc.thePlayer.rotationYaw;
            pitch = mc.thePlayer.rotationPitch;
            previousView = mc.gameSettings.thirdPersonView;
            mc.gameSettings.thirdPersonView = perspective.is("Front") ? 2 : 1;
        } else {
            mc.gameSettings.thirdPersonView = previousView;
        }
    }

    @Override
    protected void onDisable() {
        if (active) {
            mc.gameSettings.thirdPersonView = previousView;
        }
        active = false;
        key.reset();
    }

    public boolean turn(float deltaYaw, float deltaPitch) {
        if (!active) {
            return false;
        }
        yaw += deltaYaw * 0.15f;
        pitch = Math.max(-90f, Math.min(90f, pitch - deltaPitch * 0.15f));
        return true;
    }

    public void beginCamera(Entity viewer) {
        if (!active || viewer != mc.thePlayer || swapped) {
            return;
        }
        swapped = true;
        realYaw = viewer.rotationYaw;
        realPrevYaw = viewer.prevRotationYaw;
        realPitch = viewer.rotationPitch;
        realPrevPitch = viewer.prevRotationPitch;
        viewer.rotationYaw = viewer.prevRotationYaw = yaw;
        viewer.rotationPitch = viewer.prevRotationPitch = pitch;
    }

    public void endCamera(Entity viewer) {
        if (!swapped || viewer != mc.thePlayer) {
            return;
        }
        swapped = false;
        viewer.rotationYaw = realYaw;
        viewer.prevRotationYaw = realPrevYaw;
        viewer.rotationPitch = realPitch;
        viewer.prevRotationPitch = realPrevPitch;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.FREELOOK, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
