package avira.modules.impl;

import java.util.Locale;

import avira.modules.Combat;
import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.NumberSetting;
import avira.ui.Theme;
import net.minecraft.entity.EntityLivingBase;

public class TargetDistanceModule extends TextModule {

    private final NumberSetting forgetAfter = number("Forget target after", 2f, 15f, 1f, 5f, " s");
    private final BooleanSetting colorByRange = bool("Color by range", true);

    public TargetDistanceModule() {
        super("Target Distance", "Live distance to the player you're fighting, for spacing.", false, 0.53f, 0.47f);
    }

    private EntityLivingBase target() {
        return Combat.target((long) (forgetAfter.get() * 1000f));
    }

    private double distance(boolean preview) {
        if (preview) {
            return 2.84;
        }
        EntityLivingBase target = target();
        return target == null ? 0.0 : mc.thePlayer.getDistanceToEntity(target);
    }

    @Override
    public boolean hasLiveData() {
        return target() != null;
    }

    @Override
    protected String label() {
        return "Range";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        return String.format(Locale.ROOT, "%.2f", distance(preview));
    }

    @Override
    protected int valueColor(boolean preview) {
        if (!colorByRange.get()) {
            return accentColor.get();
        }
        double d = distance(preview);
        return d <= 3.0 ? Theme.GOOD : d <= 4.5 ? Theme.WARN : Theme.BAD;
    }
}
