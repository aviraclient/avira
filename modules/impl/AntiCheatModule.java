package avira.modules.impl;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.Sounds;
import avira.modules.Toasts;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.screens.quickplay.Quickplay;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldSettings;

public class AntiCheatModule extends Module {

    private static final int HISTORY = 12;
    private static final long SWING_WINDOW_MS = 160L;
    private static final String[] LOBBY_LINES = { "achievements", "hypixel level", "loot chests", "your level", "lobby", "hub" };
    private static final Pattern REAL_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final int DEFAULT_PING = 150;
    private static final int COMBAT_TICKS = 300;
    private static final int MIN_CROWD = 60;

    private final ModeSetting sensitivity = mode("Sensitivity", "Normal", "Strict", "Relaxed");
    private final BooleanSetting reach = bool("Reach", true);
    private final BooleanSetting aura = bool("Kill Aura", true);
    private final BooleanSetting clicker = bool("Auto Clicker", true);
    private final NumberSetting maxCps = number("Max CPS", 14f, 30f, 1f, 20f, " CPS");
    private final BooleanSetting speed = bool("Speed", true);
    private final BooleanSetting fly = bool("Fly", true);
    private final BooleanSetting noSlow = bool("No Slow", true);
    private final BooleanSetting velocity = bool("Velocity", true);
    private final BooleanSetting rotations = bool("Bad Rotations", true);
    private final BooleanSetting skipLobbies = bool("Skip lobbies", true);
    private final BooleanSetting fightingOnly = bool("Only check fighters", true);
    private final BooleanSetting chat = bool("Chat alerts", true);
    private final BooleanSetting popup = bool("Popup alerts", true);
    private final ModeSetting sound = mode("Sound", Sounds.NAMES);
    private final NumberSetting cooldown = number("Alert cooldown", 0f, 60f, 5f, 15f, "s");
    private final ModeSetting reportCommand = mode("Report command", "Auto", "/report", "/wdr", "Off");

    private final Map<Integer, Tracked> players = new HashMap<Integer, Tracked>();
    private final List<Pending> pending = new ArrayList<Pending>();
    private final List<Hit> hits = new ArrayList<Hit>();
    private final Map<Integer, Long> lastHurt = new HashMap<Integer, Long>();
    private int tick;
    private int lobbyCheckTick = -100;
    private boolean lobby;
    private long localAttackAt;
    private int localTarget = -1;
    private final float[] speedSamples = new float[400];
    private int speedCount, speedIndex;
    private float crowdSpeed;
    private final float[] knockSamples = new float[64];
    private int knockCount, knockIndex;
    private float crowdKnock;

    public AntiCheatModule() {
        super("Anticheat", "Flags other players who look like they are cheating.", false);
    }

    private static final class Sample {
        final double x, y, z;
        final boolean ground;
        final int tick;

        Sample(double x, double y, double z, boolean ground, int tick) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.ground = ground;
            this.tick = tick;
        }
    }

    private static final class Tracked {
        final String name;
        final ArrayDeque<Sample> history = new ArrayDeque<Sample>();
        final ArrayDeque<Long> swings = new ArrayDeque<Long>();
        final ArrayDeque<Long> swingTimes = new ArrayDeque<Long>();
        final Map<String, Float> violations = new HashMap<String, Float>();
        final Map<String, Long> alerted = new HashMap<String, Long>();
        int lastVictim = -1;
        long lastHitAt;
        int seenTick;
        int hurtTick = -1000;
        int combatTick = -10000;
        int teleportTick = -1000;
        int slipperyTick = -1000;
        int airTicks;
        int usingTicks;
        int pitchTicks;

        Tracked(String name) {
            this.name = name;
        }

        Sample latest() {
            return history.peekLast();
        }

        Sample ago(int samples) {
            if (history.size() <= samples) {
                return null;
            }
            Iterator<Sample> it = history.descendingIterator();
            Sample s = null;
            for (int i = 0; i <= samples; i++) {
                s = it.next();
            }
            return s;
        }
    }

    private static final class Shot {
        final int attacker;
        final double distance, allowed, dx, dz;
        final float yawOff;
        final boolean blocked;

        Shot(int attacker, double distance, double allowed, float yawOff, boolean blocked, double dx, double dz) {
            this.attacker = attacker;
            this.distance = distance;
            this.allowed = allowed;
            this.yawOff = yawOff;
            this.blocked = blocked;
            this.dx = dx;
            this.dz = dz;
        }
    }

    private static final class Hit {
        final int victim;
        final String victimName;
        final long at;
        final int tick;
        final List<Shot> shots;
        final double victimX, victimZ;
        final boolean victimGround;

        Hit(int victim, String victimName, long at, int tick, List<Shot> shots, double victimX, double victimZ, boolean victimGround) {
            this.victim = victim;
            this.victimName = victimName;
            this.at = at;
            this.tick = tick;
            this.shots = shots;
            this.victimX = victimX;
            this.victimZ = victimZ;
            this.victimGround = victimGround;
        }
    }

    private static final class Pending {
        final int victim;
        final double x, z, dirX, dirZ;
        final int tick;
        final String attacker;

        Pending(int victim, double x, double z, double dirX, double dirZ, int tick, String attacker) {
            this.victim = victim;
            this.x = x;
            this.z = z;
            this.dirX = dirX;
            this.dirZ = dirZ;
            this.tick = tick;
            this.attacker = attacker;
        }
    }

    @Override
    protected void onDisable() {
        players.clear();
        pending.clear();
        hits.clear();
        lastHurt.clear();
    }

    private float threshold() {
        return sensitivity.is("Strict") ? 3f : sensitivity.is("Relaxed") ? 8f : 5f;
    }

    private float reachMargin() {
        return sensitivity.is("Strict") ? 0.3f : sensitivity.is("Relaxed") ? 0.8f : 0.5f;
    }

    private float fovLimit() {
        return sensitivity.is("Strict") ? 75f : sensitivity.is("Relaxed") ? 110f : 90f;
    }

    private static double serverX(Entity e) {
        return e instanceof EntityOtherPlayerMP ? e.serverPosX / 32.0 : e.posX;
    }

    private static double serverY(Entity e) {
        return e instanceof EntityOtherPlayerMP ? e.serverPosY / 32.0 : e.posY;
    }

    private static double serverZ(Entity e) {
        return e instanceof EntityOtherPlayerMP ? e.serverPosZ / 32.0 : e.posZ;
    }

    private static NetworkPlayerInfo info(EntityPlayer player) {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.getNetHandler() == null ? null : mc.getNetHandler().getPlayerInfo(player.getUniqueID());
    }

    private static boolean checkable(EntityPlayer player) {
        if (!(player instanceof EntityOtherPlayerMP) || player.isInvisible() || player.isDead || player.ridingEntity != null) {
            return false;
        }
        if (!REAL_NAME.matcher(player.getName()).matches()) {
            return false;
        }
        UUID id = player.getUniqueID();
        if (id != null && id.version() == 2) {
            return false;
        }
        NetworkPlayerInfo info = info(player);
        if (info == null || info.getGameType() == null) {
            return true;
        }
        WorldSettings.GameType type = info.getGameType();
        return type != WorldSettings.GameType.CREATIVE && type != WorldSettings.GameType.SPECTATOR;
    }

    @Override
    public void onTick() {
        if (mc.theWorld == null || mc.thePlayer == null) {
            players.clear();
            pending.clear();
            hits.clear();
            lastHurt.clear();
            return;
        }
        tick++;
        if (lastHurt.size() > 256) {
            lastHurt.clear();
        }
        if (tick - lobbyCheckTick >= 40) {
            lobbyCheckTick = tick;
            lobby = inLobby();
            crowdSpeed = speedCount >= MIN_CROWD ? percentile(speedSamples, speedCount, 0.9f) : 0f;
            crowdKnock = knockCount >= 8 ? percentile(knockSamples, knockCount, 0.5f) : 0f;
        }
        for (EntityPlayer player : new ArrayList<EntityPlayer>(mc.theWorld.playerEntities)) {
            if (!checkable(player)) {
                continue;
            }
            Tracked data = track(player);
            data.seenTick = tick;
            update(player, data);
        }
        Iterator<Map.Entry<Integer, Tracked>> it = players.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Tracked> entry = it.next();
            Tracked data = entry.getValue();
            if (tick - data.seenTick > 200) {
                it.remove();
                continue;
            }
            for (Map.Entry<String, Float> vl : data.violations.entrySet()) {
                vl.setValue(Math.max(0f, vl.getValue() - 0.01f));
            }
        }
        resolveHits();
        checkPending();
    }

    private Tracked track(EntityPlayer player) {
        Tracked data = players.get(player.getEntityId());
        if (data == null || !data.name.equals(player.getName())) {
            data = new Tracked(player.getName());
            players.put(player.getEntityId(), data);
        }
        return data;
    }

    private void update(EntityPlayer player, Tracked data) {
        double x = serverX(player), y = serverY(player), z = serverZ(player);
        Sample last = data.latest();
        if (last != null && (Math.abs(x - last.x) > 4.0 || Math.abs(y - last.y) > 4.0 || Math.abs(z - last.z) > 4.0)) {
            data.history.clear();
            data.teleportTick = tick;
            data.airTicks = 0;
        }
        AxisAlignedBB box = new AxisAlignedBB(x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3);
        boolean grounded = !mc.theWorld.getCollidingBoundingBoxes(player, box.offset(0.0, -0.6, 0.0).expand(0.05, 0.0, 0.05)).isEmpty();
        boolean liquid = mc.theWorld.isAnyLiquid(box.expand(0.1, 0.1, 0.1));
        boolean climbing = isClimbable(new BlockPos(x, y, z)) || isClimbable(new BlockPos(x, y + 1.0, z));
        boolean web = mc.theWorld.isMaterialInBB(box.expand(0.1, 0.1, 0.1), Material.web);
        Block under = mc.theWorld.getBlockState(new BlockPos(x, y - 0.6, z)).getBlock();
        if (under == Blocks.ice || under == Blocks.packed_ice || under == Blocks.slime_block || liquid || web) {
            data.slipperyTick = tick;
        }
        data.history.addLast(new Sample(x, y, z, grounded, tick));
        while (data.history.size() > HISTORY) {
            data.history.removeFirst();
        }
        data.airTicks = grounded || liquid || climbing || web ? 0 : data.airTicks + 1;
        if (player.hurtTime > 0 && player.hurtTime >= player.maxHurtTime - 1) {
            data.hurtTick = Math.max(data.hurtTick, tick);
        }
        long time = Minecraft.getSystemTime();
        while (!data.swingTimes.isEmpty() && time - data.swingTimes.peekFirst() > 2000L) {
            data.swingTimes.removeFirst();
        }
        boolean calm = tick - data.hurtTick > 15 && tick - data.teleportTick > 40;
        Sample then = data.ago(10);
        if (calm && then != null && tick - data.slipperyTick > 30) {
            double perTick = horizontal(data.latest(), then) / (data.latest().tick - then.tick);
            if (perTick > 0.05) {
                speedSamples[speedIndex] = (float) perTick;
                speedIndex = (speedIndex + 1) % speedSamples.length;
                speedCount = Math.min(speedSamples.length, speedCount + 1);
            }
        }
        boolean fighting = !fightingOnly.get() || tick - data.combatTick < COMBAT_TICKS;
        boolean moveChecks = calm && fighting && !(lobby && skipLobbies.get());

        if (speed.get() && moveChecks && tick - data.slipperyTick > 30) {
            checkSpeed(player, data);
        }
        if (fly.get() && moveChecks && !liquid && !climbing && !web) {
            checkFly(data);
        }
        if (noSlow.get() && moveChecks) {
            checkNoSlow(player, data);
        } else {
            data.usingTicks = 0;
        }
        if (rotations.get()) {
            data.pitchTicks = Math.abs(player.rotationPitch) > 90.5f ? data.pitchTicks + 1 : 0;
            if (data.pitchTicks == 3) {
                flag(data, "Bad Rotations", String.format(Locale.ROOT, "pitch %.0f", player.rotationPitch), 2f);
            }
        }
        if (clicker.get()) {
            checkClicks(player, data);
        }
    }

    private boolean isClimbable(BlockPos pos) {
        Block block = mc.theWorld.getBlockState(pos).getBlock();
        return block == Blocks.ladder || block == Blocks.vine;
    }

    private static boolean hasEffects(EntityPlayer player) {
        return player.getDataWatcher().getWatchableObjectInt(7) != 0;
    }

    private static double horizontal(Sample a, Sample b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private void checkSpeed(EntityPlayer player, Tracked data) {
        Sample now = data.latest(), then = data.ago(10);
        if (then == null) {
            return;
        }
        double perTick = horizontal(now, then) / (now.tick - then.tick);
        double base = crowdSpeed > 0f ? 0.36 : 0.4;
        double limit = Math.max(base * (hasEffects(player) ? 1.45 : 1.0), crowdSpeed * 1.3) * (sensitivity.is("Relaxed") ? 1.1 : 1.0);
        if (perTick > limit) {
            flag(data, "Speed", String.format(Locale.ROOT, "%.1f b/s", perTick * 20.0), 1f + (float) ((perTick - limit) * 8.0));
        }
    }

    private void checkFly(Tracked data) {
        if (data.airTicks < 40) {
            return;
        }
        Sample now = data.latest(), then = data.ago(10);
        if (then == null) {
            return;
        }
        double fall = now.y - then.y;
        if (fall > -0.5) {
            flag(data, "Fly", String.format(Locale.ROOT, "%d ticks in the air", data.airTicks), 1f);
        }
    }

    private void checkNoSlow(EntityPlayer player, Tracked data) {
        Sample now = data.latest(), then = data.ago(8);
        if (!player.isUsingItem() || then == null || !now.ground) {
            data.usingTicks = 0;
            return;
        }
        data.usingTicks++;
        if (data.usingTicks < 10) {
            return;
        }
        double perTick = horizontal(now, then) / (now.tick - then.tick);
        double limit = 0.2 * (hasEffects(player) ? 1.45 : 1.0);
        if (perTick > limit) {
            flag(data, "No Slow", String.format(Locale.ROOT, "%.1f b/s while using an item", perTick * 20.0), 0.6f);
        }
    }

    private void checkClicks(EntityPlayer player, Tracked data) {
        long now = Minecraft.getSystemTime();
        while (!data.swings.isEmpty() && now - data.swings.peekFirst() > 1000L) {
            data.swings.removeFirst();
        }
        int cps = data.swings.size();
        if (cps > maxCps.get() && nearOtherPlayer(player)) {
            flag(data, "Auto Clicker", cps + " CPS", 1f);
            data.swings.clear();
        }
    }

    private boolean nearOtherPlayer(EntityPlayer player) {
        for (EntityPlayer other : mc.theWorld.playerEntities) {
            if (other != player && other.getDistanceSqToEntity(player) < 36.0) {
                return true;
            }
        }
        return false;
    }

    public void onSwingPacket(Entity entity) {
        if (entity == mc.thePlayer || !(entity instanceof EntityPlayer) || !checkable((EntityPlayer) entity)) {
            return;
        }
        Tracked data = track((EntityPlayer) entity);
        if (mc.theWorld != null && nearOtherPlayer((EntityPlayer) entity)) {
            data.combatTick = tick;
        }
        long now = Minecraft.getSystemTime();
        data.swings.addLast(now);
        data.swingTimes.addLast(now);
    }

    @Override
    public void onAttack(Entity target) {
        localAttackAt = Minecraft.getSystemTime();
        localTarget = target == null ? -1 : target.getEntityId();
    }

    public void onHurtPacket(Entity entity) {
        if (!(entity instanceof EntityLivingBase) || mc.theWorld == null || mc.thePlayer == null) {
            return;
        }
        long now = Minecraft.getSystemTime();
        Long previous = lastHurt.get(entity.getEntityId());
        if (previous != null && now - previous < 150L) {
            return;
        }
        lastHurt.put(entity.getEntityId(), now);
        EntityLivingBase victim = (EntityLivingBase) entity;
        Tracked victimData = victim instanceof EntityPlayer && checkable((EntityPlayer) victim) ? track((EntityPlayer) victim) : null;
        if (victimData != null) {
            victimData.hurtTick = tick;
            victimData.combatTick = tick;
        }
        List<Shot> shots = new ArrayList<Shot>();
        for (EntityPlayer player : mc.theWorld.playerEntities) {
            if (player == victim || !checkable(player) || rangedItem(player.getHeldItem())) {
                continue;
            }
            double distance = reachDistance(player, victim);
            if (distance > 8.0) {
                continue;
            }
            double dx = serverX(victim) - serverX(player), dz = serverZ(victim) - serverZ(player);
            float yawTo = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90f;
            float off = Math.abs(MathHelper.wrapAngleTo180_float(player.rotationYawHead - yawTo));
            shots.add(new Shot(player.getEntityId(), distance, 3.0 + reachMargin() + lagAllowance(player, victim), off, throughWall(player, victim), dx, dz));
        }
        if (shots.isEmpty()) {
            return;
        }
        Sample spot = victimData == null ? null : victimData.latest();
        hits.add(new Hit(victim.getEntityId(), victim.getName(), now, tick, shots, serverX(victim), serverZ(victim),
                victim instanceof EntityOtherPlayerMP && spot != null && spot.ground));
    }

    private void resolveHits() {
        long now = Minecraft.getSystemTime();
        Iterator<Hit> it = hits.iterator();
        while (it.hasNext()) {
            Hit hit = it.next();
            if (now - hit.at < SWING_WINDOW_MS) {
                continue;
            }
            it.remove();
            if (hit.victim == localTarget && Math.abs(hit.at - localAttackAt) < 300L) {
                continue;
            }
            Shot best = null;
            for (Shot shot : hit.shots) {
                Tracked data = players.get(shot.attacker);
                if (data != null && swungNear(data, hit.at) && (best == null || shot.distance < best.distance)) {
                    best = shot;
                }
            }
            if (best != null) {
                judge(hit, best);
            }
        }
    }

    private static boolean swungNear(Tracked data, long at) {
        for (Long swing : data.swingTimes) {
            if (Math.abs(swing - at) <= SWING_WINDOW_MS) {
                return true;
            }
        }
        return false;
    }

    private void judge(Hit hit, Shot shot) {
        Tracked data = players.get(shot.attacker);
        data.combatTick = tick;
        if (reach.get() && shot.distance > shot.allowed) {
            flag(data, "Reach", String.format(Locale.ROOT, "%.2f blocks on %s", shot.distance, hit.victimName),
                    1f + (float) (shot.distance - shot.allowed) * 2f);
        }
        if (aura.get()) {
            if (shot.distance > 1.5 && shot.yawOff > fovLimit()) {
                flag(data, "Kill Aura", String.format(Locale.ROOT, "hit %s while looking %.0f degrees away", hit.victimName, shot.yawOff), 1f);
            }
            if (shot.blocked) {
                flag(data, "Kill Aura", "hit " + hit.victimName + " through a wall", 1.5f);
            }
            if (data.lastVictim != hit.victim && data.lastVictim != -1 && hit.at - data.lastHitAt < 100L) {
                flag(data, "Kill Aura", String.format(Locale.ROOT, "hit 2 players %dms apart", hit.at - data.lastHitAt), 1f);
            }
            data.lastVictim = hit.victim;
            data.lastHitAt = hit.at;
        }
        if (velocity.get() && hit.victimGround) {
            double len = Math.sqrt(shot.dx * shot.dx + shot.dz * shot.dz);
            if (len > 0.1) {
                Entity attacker = mc.theWorld.getEntityByID(shot.attacker);
                pending.add(new Pending(hit.victim, hit.victimX, hit.victimZ, shot.dx / len, shot.dz / len, hit.tick,
                        attacker == null ? "someone" : attacker.getName()));
            }
        }
    }

    private boolean throughWall(EntityPlayer attacker, Entity victim) {
        Vec3 eye = new Vec3(serverX(attacker), serverY(attacker) + (attacker.isSneaking() ? 1.54 : 1.62), serverZ(attacker));
        double vx = serverX(victim), vy = serverY(victim), vz = serverZ(victim);
        double half = victim.width / 2.0;
        double[][] points = { { vx, vy + victim.height * 0.5, vz }, { vx, vy + victim.height - 0.1, vz }, { vx, vy + 0.2, vz },
                { clamp(eye.xCoord, vx - half, vx + half), clamp(eye.yCoord, vy, vy + victim.height), clamp(eye.zCoord, vz - half, vz + half) } };
        for (double[] point : points) {
            if (mc.theWorld.rayTraceBlocks(eye, new Vec3(point[0], point[1], point[2]), false, true, false) == null) {
                return false;
            }
        }
        return true;
    }

    private static boolean rangedItem(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        Item item = stack.getItem();
        return item == Items.bow || item == Items.fishing_rod || item == Items.snowball || item == Items.egg || item == Items.ender_pearl
                || item == Items.potionitem;
    }

    private static double reachDistance(EntityPlayer attacker, Entity victim) {
        double eyeX = serverX(attacker), eyeY = serverY(attacker) + (attacker.isSneaking() ? 1.54 : 1.62), eyeZ = serverZ(attacker);
        double half = victim.width / 2.0 + 0.1;
        double vx = serverX(victim), vy = serverY(victim), vz = serverZ(victim);
        double cx = clamp(eyeX, vx - half, vx + half);
        double cy = clamp(eyeY, vy - 0.1, vy + victim.height + 0.1);
        double cz = clamp(eyeZ, vz - half, vz + half);
        double dx = eyeX - cx, dy = eyeY - cy, dz = eyeZ - cz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double clamp(double v, double min, double max) {
        return v < min ? min : v > max ? max : v;
    }

    private double lagAllowance(EntityPlayer attacker, Entity victim) {
        int ping = ping(attacker);
        if (victim == mc.thePlayer) {
            ping += ping(mc.thePlayer);
        }
        double dx = serverX(victim) - serverX(attacker), dz = serverZ(victim) - serverZ(attacker);
        double len = Math.max(0.001, Math.sqrt(dx * dx + dz * dz));
        double[] v = velocityOf(victim), a = velocityOf(attacker);
        double away = (v[0] * dx + v[1] * dz) / len, toward = (a[0] * dx + a[1] * dz) / len;
        double lagTicks = ping / 100.0;
        return Math.min(1.2, Math.max(0.0, away) * (lagTicks + 3.0) + Math.max(0.0, toward) * (lagTicks + 1.0) + 0.15);
    }

    private static int ping(EntityPlayer player) {
        NetworkPlayerInfo info = info(player);
        int ping = info == null ? 0 : info.getResponseTime();
        return ping <= 1 || ping > 1000 ? DEFAULT_PING : Math.min(400, ping);
    }

    private static float percentile(float[] samples, int count, float fraction) {
        float[] sorted = new float[count];
        System.arraycopy(samples, 0, sorted, 0, count);
        Arrays.sort(sorted);
        return sorted[Math.min(count - 1, (int) (count * fraction))];
    }

    private double[] velocityOf(Entity entity) {
        Tracked data = entity instanceof EntityOtherPlayerMP ? players.get(entity.getEntityId()) : null;
        if (data != null) {
            Sample now = data.latest(), then = data.ago(4);
            if (now != null && then != null && now.tick > then.tick) {
                int ticks = now.tick - then.tick;
                return new double[] { (now.x - then.x) / ticks, (now.z - then.z) / ticks };
            }
        }
        return new double[] { entity.posX - entity.prevPosX, entity.posZ - entity.prevPosZ };
    }

    private void checkPending() {
        Iterator<Pending> it = pending.iterator();
        while (it.hasNext()) {
            Pending p = it.next();
            if (tick - p.tick < 8) {
                continue;
            }
            it.remove();
            Entity entity = mc.theWorld.getEntityByID(p.victim);
            Tracked data = players.get(p.victim);
            if (!(entity instanceof EntityPlayer) || data == null || tick - data.teleportTick < 20) {
                continue;
            }
            double x = serverX(entity), y = serverY(entity), z = serverZ(entity);
            AxisAlignedBB behind = new AxisAlignedBB(p.x - 0.3, y + 0.1, p.z - 0.3, p.x + 0.3, y + 1.7, p.z + 0.3).offset(p.dirX * 0.7, 0.0, p.dirZ * 0.7);
            if (!mc.theWorld.getCollidingBoundingBoxes(entity, behind).isEmpty()) {
                continue;
            }
            if (mc.theWorld.isMaterialInBB(behind.expand(0.3, 0.3, 0.3), Material.web) || mc.theWorld.isAnyLiquid(behind.expand(0.3, 0.3, 0.3))) {
                continue;
            }
            double moved = Math.sqrt((x - p.x) * (x - p.x) + (z - p.z) * (z - p.z));
            knockSamples[knockIndex] = (float) moved;
            knockIndex = (knockIndex + 1) % knockSamples.length;
            knockCount = Math.min(knockSamples.length, knockCount + 1);
            if (moved < 0.08 && crowdKnock >= 0.3f) {
                flag(data, "Velocity", String.format(Locale.ROOT, "took no knockback from %s", p.attacker), 1f);
            }
        }
    }

    private void flag(Tracked data, String check, String detail, float weight) {
        Float current = data.violations.get(check);
        float vl = (current == null ? 0f : current) + weight;
        data.violations.put(check, vl);
        float limit = threshold();
        if (vl < limit) {
            return;
        }
        long now = Minecraft.getSystemTime();
        Long last = data.alerted.get(check);
        if (last != null && now - last < (long) (cooldown.get() * 1000f)) {
            return;
        }
        data.alerted.put(check, now);
        data.violations.put(check, limit / 2f);
        alert(data.name, check, detail, Math.round(vl));
    }

    private void alert(String name, String check, String detail, int vl) {
        if (chat.get() && mc.thePlayer != null) {
            IChatComponent line = text("[Avira AC] ", EnumChatFormatting.LIGHT_PURPLE);
            line.appendSibling(text(name, EnumChatFormatting.WHITE));
            line.appendSibling(text(" failed ", EnumChatFormatting.GRAY));
            line.appendSibling(text(check, EnumChatFormatting.RED));
            line.appendSibling(text(" (" + detail + ", VL " + vl + ") ", EnumChatFormatting.GRAY));
            String command = reportCommand();
            if (command != null) {
                IChatComponent report = text("[Report]", EnumChatFormatting.DARK_RED);
                report.getChatStyle().setChatClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command + " " + name + " "));
                report.getChatStyle().setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        text("Puts " + command + " " + name + " in your chat box so you can report them", EnumChatFormatting.GRAY)));
                line.appendSibling(report);
            }
            mc.thePlayer.addChatMessage(line);
        }
        if (popup.get()) {
            Toasts.show("ANTICHEAT", name + " failed " + check + " (" + detail + ")", 0xFFFF5A6E, 4500L);
        }
        Sounds.play(sound.get(), 0.7f, 0.8f);
    }

    private String reportCommand() {
        if (reportCommand.is("Off")) {
            return null;
        }
        if (reportCommand.is("Auto")) {
            return Quickplay.onHypixel() ? "/wdr" : "/report";
        }
        return reportCommand.get();
    }

    private static IChatComponent text(String value, EnumChatFormatting color) {
        IChatComponent component = new ChatComponentText(value);
        component.setChatStyle(new ChatStyle().setColor(color));
        return component;
    }

    private boolean inLobby() {
        Scoreboard board = mc.theWorld.getScoreboard();
        ScoreObjective objective = board.getObjectiveInDisplaySlot(1);
        if (objective == null) {
            return false;
        }
        Collection<Score> scores = board.getSortedScores(objective);
        for (Score score : scores) {
            String line = EnumChatFormatting.getTextWithoutFormattingCodes(
                    ScorePlayerTeam.formatPlayerName(board.getPlayersTeam(score.getPlayerName()), score.getPlayerName())).toLowerCase(Locale.ROOT);
            for (String token : LOBBY_LINES) {
                if (line.contains(token)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.ANTICHEAT, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
