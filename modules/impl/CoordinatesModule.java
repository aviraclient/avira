package avira.modules.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import net.minecraft.util.BlockPos;

public class CoordinatesModule extends TextModule {

    private final ModeSetting precision = mode("Precision", "Whole", "1 decimal");
    private final BooleanSetting showFacing = bool("Show facing", true);
    private final BooleanSetting showBiome = bool("Show biome", false);
    private final BooleanSetting showOtherDimension = bool("Show Nether / Overworld coords", false);
    private final BooleanSetting arrow = bool("Show direction arrow", false);

    public CoordinatesModule() {
        super("Coordinates", "Shows your position, facing and biome.", false, 0.01f, 0.445f);
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null && mc.theWorld != null;
    }

    @Override
    protected List<String[]> entries(boolean preview) {
        List<String[]> entries = new ArrayList<String[]>();
        double x = preview ? 128.4 : mc.thePlayer.posX;
        double y = preview ? 64 : mc.thePlayer.posY;
        double z = preview ? -341.7 : mc.thePlayer.posZ;
        entries.add(new String[] { "X", format(x) });
        entries.add(new String[] { "Y", format(y) });
        entries.add(new String[] { "Z", format(z) });
        if (showFacing.get()) {
            String facing = preview ? "North" : capitalise(mc.thePlayer.getHorizontalFacing().getName());
            if (arrow.get()) {
                facing += " " + axis(preview ? "north" : mc.thePlayer.getHorizontalFacing().getName());
            }
            entries.add(new String[] { "Facing", facing });
        }
        if (showOtherDimension.get()) {
            boolean nether = !preview && mc.thePlayer.dimension == -1;
            double factor = nether ? 8.0 : 1.0 / 8.0;
            entries.add(new String[] { nether ? "Overworld" : "Nether", format(x * factor) + ", " + format(z * factor) });
        }
        if (showBiome.get()) {
            String biome = preview ? "Cherry Grove" : mc.theWorld.getBiomeGenForCoords(new BlockPos(mc.thePlayer)).biomeName;
            entries.add(new String[] { "Biome", biome });
        }
        return entries;
    }

    private String format(double value) {
        return precision.is("Whole") ? String.valueOf((int) Math.floor(value)) : String.format(Locale.ROOT, "%.1f", value);
    }

    private static String axis(String facing) {
        if (facing.equals("north")) {
            return "(-Z)";
        }
        if (facing.equals("south")) {
            return "(+Z)";
        }
        return facing.equals("east") ? "(+X)" : "(-X)";
    }

    private static String capitalise(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
