package avira.modules.impl;

import java.util.Random;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.Sounds;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumParticleTypes;

public class KillEffectsModule extends Module {

    private static final long WINDOW = 5000L;

    private final ModeSetting effect = mode("Effect", "Lightning", "Blood", "Flames", "Hearts");
    private final BooleanSetting playersOnly = bool("Players only", true);
    private final BooleanSetting sound = bool("Play a sound", true);

    private final Random random = new Random();
    private EntityLivingBase target;
    private long hitAt;

    public KillEffectsModule() {
        super("Kill Effects", "A lightning strike or burst when you kill someone.", false);
    }

    @Override
    public void onAttack(Entity entity) {
        if (entity instanceof EntityLivingBase && (!playersOnly.get() || entity instanceof EntityPlayer)) {
            target = (EntityLivingBase) entity;
            hitAt = Minecraft.getSystemTime();
        }
    }

    @Override
    public void onTick() {
        if (target == null || mc.theWorld == null) {
            target = null;
            return;
        }
        if (Minecraft.getSystemTime() - hitAt > WINDOW) {
            target = null;
            return;
        }
        if (target.getHealth() <= 0f || target.isDead) {
            play(target.posX, target.posY, target.posZ, target.height);
            target = null;
        }
    }

    private void play(double x, double y, double z, float height) {
        if (effect.is("Lightning")) {
            mc.theWorld.addWeatherEffect(new EntityLightningBolt(mc.theWorld, x, y, z));
            if (sound.get()) {
                Sounds.playId("ambient.weather.thunder", 0.8f, 0.9f + random.nextFloat() * 0.2f);
            }
            return;
        }
        int count = effect.is("Hearts") ? 12 : 40;
        for (int i = 0; i < count; i++) {
            double px = x + (random.nextDouble() - 0.5) * 0.8;
            double py = y + random.nextDouble() * height;
            double pz = z + (random.nextDouble() - 0.5) * 0.8;
            double vx = (random.nextDouble() - 0.5) * 0.3;
            double vy = random.nextDouble() * 0.3;
            double vz = (random.nextDouble() - 0.5) * 0.3;
            if (effect.is("Blood")) {
                mc.theWorld.spawnParticle(EnumParticleTypes.BLOCK_CRACK, px, py, pz, vx, vy, vz, Block.getStateId(Blocks.redstone_block.getDefaultState()));
            } else if (effect.is("Flames")) {
                mc.theWorld.spawnParticle(EnumParticleTypes.FLAME, px, py, pz, vx * 0.3, vy * 0.3, vz * 0.3);
            } else {
                mc.theWorld.spawnParticle(EnumParticleTypes.HEART, px, py + 0.5, pz, vx, vy, vz);
            }
        }
        if (sound.get()) {
            Sounds.playId(effect.is("Blood") ? "dig.stone" : effect.is("Flames") ? "mob.ghast.fireball" : "random.levelup", 0.7f, 1f);
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.KILL_EFFECTS, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
