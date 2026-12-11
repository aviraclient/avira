package avira.modules.impl;

import java.util.Locale;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;

public class SpeedModule extends TextModule {

    private final ModeSetting unit = mode("Unit", "Blocks/s", "km/h");
    private final BooleanSetting includeVertical = bool("Include vertical movement", false);

    private double lastX, lastY, lastZ;
    private boolean tracking;
    private double blocksPerSecond;

    public SpeedModule() {
        super("Speed", "Shows how fast you are moving.", false, 0.86f, 0.08f);
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null) {
            tracking = false;
            return;
        }
        double x = mc.thePlayer.posX, y = mc.thePlayer.posY, z = mc.thePlayer.posZ;
        if (tracking) {
            double dx = x - lastX, dz = z - lastZ;
            double dy = includeVertical.get() ? y - lastY : 0.0;
            blocksPerSecond = Math.sqrt(dx * dx + dy * dy + dz * dz) * 20.0;
        }
        lastX = x;
        lastY = y;
        lastZ = z;
        tracking = true;
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null;
    }

    @Override
    protected String label() {
        return unit.is("km/h") ? "km/h" : "b/s";
    }

    @Override
    protected String value(boolean preview) {
        double speed = preview ? 5.61 : blocksPerSecond;
        if (unit.is("km/h")) {
            speed *= 3.6;
        }
        return String.format(Locale.ROOT, "%.2f", speed);
    }
}
