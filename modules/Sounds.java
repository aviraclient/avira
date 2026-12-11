package avira.modules;

import avira.ClientSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;

public final class Sounds {

    public static final String[] NAMES = { "Ding", "Pling", "Click", "Pop", "Bass" };
    private static final String[] IDS = { "random.orb", "note.pling", "random.click", "random.pop", "note.bass" };

    private Sounds() {
    }

    public static void play(String name, float volume, float pitch) {
        String id = IDS[0];
        for (int i = 0; i < NAMES.length; i++) {
            if (NAMES[i].equals(name)) {
                id = IDS[i];
            }
        }
        playId(id, volume, pitch);
    }

    public static void playId(String id, float volume, float pitch) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.getSoundHandler() == null || !ClientSettings.get().sounds.get()) {
            return;
        }
        mc.getSoundHandler().playSound(new PositionedSoundRecord(new ResourceLocation(id), volume, pitch,
                (float) mc.thePlayer.posX, (float) mc.thePlayer.posY, (float) mc.thePlayer.posZ));
    }
}
