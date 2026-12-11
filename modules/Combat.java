package avira.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

public final class Combat {

    private static EntityLivingBase target;
    private static long lastAttack;

    private Combat() {
    }

    static void attacked(Entity entity) {
        if (entity instanceof EntityLivingBase) {
            target = (EntityLivingBase) entity;
            lastAttack = Minecraft.getSystemTime();
        }
    }

    public static EntityLivingBase target(long timeoutMs) {
        Minecraft mc = Minecraft.getMinecraft();
        if (target == null || mc.theWorld == null || mc.thePlayer == null || target.worldObj != mc.theWorld
                || target.isDead || target.getHealth() <= 0f || Minecraft.getSystemTime() - lastAttack > timeoutMs) {
            return null;
        }
        return target;
    }
}
