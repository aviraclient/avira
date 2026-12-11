package avira.modules.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import avira.modules.TextModule;
import avira.modules.settings.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

public class KillDeathModule extends TextModule {

    private static final long CREDIT_WINDOW = 4000L;

    private final BooleanSetting playersOnly = bool("Players only", true);
    private final BooleanSetting resetOnWorld = bool("Reset when you change server", false);
    private final BooleanSetting showRatio = bool("Show K/D ratio", true);

    private final Map<EntityLivingBase, Long> recentHits = new HashMap<EntityLivingBase, Long>();
    private int kills;
    private int deaths;
    private boolean dead;
    private World lastWorld;

    public KillDeathModule() {
        super("Kill / Death", "Counts your kills and deaths this session.", false, 0.01f, 0.72f);
    }

    @Override
    public void onAttack(Entity target) {
        if (target instanceof EntityLivingBase && (!playersOnly.get() || target instanceof EntityPlayer)) {
            recentHits.put((EntityLivingBase) target, Minecraft.getSystemTime());
        }
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null || mc.theWorld == null) {
            recentHits.clear();
            return;
        }
        if (mc.theWorld != lastWorld) {
            if (lastWorld != null && resetOnWorld.get() && mc.getCurrentServerData() != null) {
                kills = 0;
                deaths = 0;
            }
            lastWorld = mc.theWorld;
            recentHits.clear();
        }
        long now = Minecraft.getSystemTime();
        Iterator<Map.Entry<EntityLivingBase, Long>> it = recentHits.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<EntityLivingBase, Long> entry = it.next();
            EntityLivingBase entity = entry.getKey();
            if (now - entry.getValue() > CREDIT_WINDOW || entity.worldObj != mc.theWorld) {
                it.remove();
            } else if (entity.getHealth() <= 0f || entity.deathTime > 0) {
                kills++;
                it.remove();
            }
        }
        boolean nowDead = mc.thePlayer.getHealth() <= 0f;
        if (nowDead && !dead) {
            deaths++;
        }
        dead = nowDead;
    }

    @Override
    public boolean hasLiveData() {
        return mc.thePlayer != null;
    }

    @Override
    protected List<String[]> entries(boolean preview) {
        int k = preview ? 14 : kills;
        int d = preview ? 5 : deaths;
        List<String[]> entries = new ArrayList<String[]>();
        entries.add(new String[] { "Kills", String.valueOf(k) });
        entries.add(new String[] { "Deaths", String.valueOf(d) });
        if (showRatio.get()) {
            entries.add(new String[] { "K/D", String.format(Locale.ROOT, "%.2f", d == 0 ? (float) k : k / (float) d) });
        }
        return entries;
    }
}
