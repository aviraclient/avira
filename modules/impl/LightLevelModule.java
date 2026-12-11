package avira.modules.impl;

import java.util.ArrayList;
import java.util.List;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import avira.ui.Theme;
import net.minecraft.util.BlockPos;
import net.minecraft.world.EnumSkyBlock;

public class LightLevelModule extends TextModule {

    private final BooleanSetting showSky = bool("Show sky light", false);
    private final BooleanSetting warnColor = bool("Red when mobs can spawn", true);

    public LightLevelModule() {
        super("Light Level", "The block light where you stand. Mobs spawn at 7 or less.", false, 0.01f, 0.48f);
    }

    private BlockPos feet() {
        return new BlockPos(mc.thePlayer.posX, mc.thePlayer.getEntityBoundingBox().minY, mc.thePlayer.posZ);
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && mc.theWorld != null && mc.theWorld.isBlockLoaded(feet());
    }

    private int block(boolean preview) {
        return preview ? 5 : mc.theWorld.getLightFor(EnumSkyBlock.BLOCK, feet());
    }

    private int sky(boolean preview) {
        return preview ? 15 : mc.theWorld.getLightFor(EnumSkyBlock.SKY, feet());
    }

    @Override
    protected String label() {
        return "Light";
    }

    @Override
    protected boolean labelFirst() {
        return true;
    }

    @Override
    protected String value(boolean preview) {
        return String.valueOf(block(preview));
    }

    @Override
    protected List<String[]> entries(boolean preview) {
        if (!showSky.get()) {
            return super.entries(preview);
        }
        List<String[]> entries = new ArrayList<String[]>();
        entries.add(new String[] { "Block", value(preview) });
        entries.add(new String[] { "Sky", String.valueOf(sky(preview)) });
        return entries;
    }

    @Override
    protected int valueColor(boolean preview) {
        if (warnColor.get() && block(preview) <= 7) {
            return Theme.BAD;
        }
        return accentColor.get();
    }
}
