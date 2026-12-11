package avira.emotes;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import avira.ClientSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;

public final class EmoteManager {

    public static final int WHEEL_SLOTS = 8;

    private static final float POSE_RATE = 24f;
    private static final float WEIGHT_RATE = 8f;
    private static final float PREVIEW_GAP = 18f;
    private static final float CAMERA_IN = 0.75f;
    private static final float CAMERA_OUT = 0.6f;
    private static final float CAMERA_PITCH = 14f;
    private static final float CAMERA_START = 0.25f;
    private static final float PIXEL = 0.9375f / 16f;
    private static final float RAD = (float) Math.PI / 180f;
    private static final String[] DEFAULT_WHEEL = { "wave", "dab", "clap", "tpose", "floss", "groove", "sit", "cheer" };

    private static final class Anim {
        final float[] value = new float[Pose.FIELDS];
        float weight;
        long last;
        boolean ready;
    }

    private static final Anim WORLD = new Anim();
    private static final Anim PREVIEW = new Anim();
    private static final Pose TARGET = new Pose();
    private static final Pose SHOWN = new Pose();
    private static final float[] SCRATCH = new float[Pose.FIELDS];
    private static final List<Emote> wheel = new ArrayList<Emote>();

    private static Emote active;
    private static long startedAt;
    private static boolean stopping;
    private static boolean fastStop;
    private static final boolean[] heldAtStart = new boolean[8];
    private static long stoppedAt;

    private static int cameraPhase;
    private static boolean cameraFront;
    private static long cameraAt;
    private static float cameraFromOrbit, cameraFromDistance, cameraFromPitch;
    private static float cameraOrbit, cameraDistance = 1f, cameraPitch;
    private static int savedView = -1;
    private static boolean swapped;
    private static float realYaw, realPrevYaw, realPitch, realPrevPitch;

    private static Emote preview;
    private static long previewAt;
    private static boolean previewing;

    private static boolean loaded;

    private EmoteManager() {
    }

    public static Emote getActive() {
        return stopping ? null : active;
    }

    public static void play(Emote emote) {
        Minecraft mc = Minecraft.getMinecraft();
        if (emote == null || mc.thePlayer == null) {
            return;
        }
        active = emote;
        startedAt = System.nanoTime();
        stopping = false;
        fastStop = false;
        KeyBinding[] keys = cancelKeys(mc.gameSettings);
        for (int i = 0; i < keys.length; i++) {
            heldAtStart[i] = keys[i].isKeyDown();
        }
        String camera = ClientSettings.get().emoteCamera.get();
        if (camera.equals("Don't change")) {
            return;
        }
        if (cameraPhase == 0) {
            savedView = mc.gameSettings.thirdPersonView;
            cameraOrbit = 0f;
            cameraDistance = CAMERA_START;
            cameraPitch = mc.thePlayer.rotationPitch;
        }
        cameraFront = camera.equals("Front");
        cameraFromOrbit = cameraOrbit;
        cameraFromDistance = cameraPhase == 0 && savedView != 0 ? 1f : cameraDistance;
        cameraFromPitch = cameraPitch;
        cameraAt = System.nanoTime();
        cameraPhase = 1;
        mc.gameSettings.thirdPersonView = 1;
    }

    public static void stop() {
        stop(false);
    }

    private static void stop(boolean instant) {
        if (active == null || stopping) {
            return;
        }
        stopping = true;
        fastStop = instant;
        if (instant && cameraPhase != 0) {
            cameraPhase = 0;
            Minecraft mc = Minecraft.getMinecraft();
            if (savedView >= 0 && mc.gameSettings.thirdPersonView == 1) {
                mc.gameSettings.thirdPersonView = savedView;
            }
        }
        stoppedAt = System.nanoTime();
        if (cameraPhase == 1) {
            cameraPhase = 2;
            cameraAt = System.nanoTime();
            cameraFromOrbit = cameraOrbit;
            cameraFromDistance = cameraDistance;
            cameraFromPitch = cameraPitch;
        }
    }

    private static float secondsSince(long time) {
        return (System.nanoTime() - time) / 1.0e9f;
    }

    private static float ticksSince(long time) {
        return (System.nanoTime() - time) / 5.0e7f;
    }

    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.thePlayer;
        if (player == null || mc.theWorld == null) {
            active = null;
            stopping = false;
            cameraPhase = 0;
            WORLD.ready = false;
            WORLD.weight = 0f;
            return;
        }
        if (cameraPhase != 0 && mc.gameSettings.thirdPersonView != 1) {
            cameraPhase = 0;
        }
        if (cameraPhase == 2 && secondsSince(cameraAt) >= CAMERA_OUT) {
            cameraPhase = 0;
            if (savedView >= 0) {
                mc.gameSettings.thirdPersonView = savedView;
            }
        }
        if (active == null) {
            return;
        }
        if (stopping) {
            if (WORLD.weight < 0.005f || secondsSince(stoppedAt) > 0.8f) {
                active = null;
                stopping = false;
                WORLD.ready = false;
                WORLD.weight = 0f;
            }
            return;
        }
        float t = ticksSince(startedAt);
        if (!active.holds() && t >= active.getDuration()) {
            stop();
            return;
        }
        if (mc.currentScreen == null) {
            int pressed = freshPress(mc.gameSettings);
            if (pressed >= 0) {
                stop(pressed >= 6);
                return;
            }
        }
        if (player.isDead || player.isRiding() || player.isPlayerSleeping() || player.hurtTime > 0 && t > 2f) {
            stop(true);
        }
    }

    private static KeyBinding[] cancelKeys(GameSettings s) {
        return new KeyBinding[] { s.keyBindForward, s.keyBindBack, s.keyBindLeft, s.keyBindRight, s.keyBindJump, s.keyBindSneak,
                s.keyBindAttack, s.keyBindUseItem };
    }

    private static int freshPress(GameSettings s) {
        KeyBinding[] keys = cancelKeys(s);
        for (int i = 0; i < keys.length; i++) {
            boolean down = keys[i].isKeyDown();
            if (!down) {
                heldAtStart[i] = false;
            } else if (!heldAtStart[i]) {
                return i;
            }
        }
        return -1;
    }

    public static void preview(Emote emote) {
        preview = emote;
        previewAt = System.nanoTime();
    }

    public static Emote getPreview() {
        return preview;
    }

    public static void setPreviewing(boolean value) {
        previewing = value;
    }

    private static float easeInOut(float x) {
        x = x < 0f ? 0f : x > 1f ? 1f : x;
        return x < 0.5f ? 4f * x * x * x : 1f - (float) Math.pow(-2f * x + 2f, 3) / 2f;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static boolean beginCamera(Entity viewer) {
        Minecraft mc = Minecraft.getMinecraft();
        if (cameraPhase == 0 || viewer != mc.thePlayer || swapped || mc.gameSettings.thirdPersonView != 1) {
            return false;
        }
        float playerPitch = mc.thePlayer.rotationPitch;
        if (cameraPhase == 1) {
            float p = easeInOut(secondsSince(cameraAt) / CAMERA_IN);
            cameraOrbit = lerp(cameraFromOrbit, cameraFront ? 180f : 0f, p);
            cameraDistance = lerp(cameraFromDistance, 1f, p);
            cameraPitch = lerp(cameraFromPitch, cameraFront ? CAMERA_PITCH : playerPitch, p);
        } else {
            float p = easeInOut(secondsSince(cameraAt) / CAMERA_OUT);
            cameraOrbit = lerp(cameraFromOrbit, 0f, p);
            cameraDistance = lerp(cameraFromDistance, savedView == 0 ? 0.05f : 1f, p);
            cameraPitch = lerp(cameraFromPitch, playerPitch, p);
        }
        swapped = true;
        realYaw = viewer.rotationYaw;
        realPrevYaw = viewer.prevRotationYaw;
        realPitch = viewer.rotationPitch;
        realPrevPitch = viewer.prevRotationPitch;
        float yaw = realYaw + cameraOrbit;
        viewer.rotationYaw = viewer.prevRotationYaw = yaw;
        viewer.rotationPitch = viewer.prevRotationPitch = cameraPitch;
        return true;
    }

    public static void endCamera(Entity viewer) {
        if (!swapped) {
            return;
        }
        swapped = false;
        viewer.rotationYaw = realYaw;
        viewer.prevRotationYaw = realPrevYaw;
        viewer.rotationPitch = realPitch;
        viewer.prevRotationPitch = realPrevPitch;
    }

    public static float cameraDistanceScale() {
        return swapped ? cameraDistance : 1f;
    }

    private static float current(Entity entity) {
        Minecraft mc = Minecraft.getMinecraft();
        if (entity == null || entity != mc.thePlayer) {
            return 0f;
        }
        Anim anim;
        boolean hasTarget;
        float targetWeight;
        float t;
        if (previewing && preview != null) {
            anim = PREVIEW;
            hasTarget = true;
            t = ticksSince(previewAt);
            if (preview.holds()) {
                targetWeight = 1f;
            } else {
                float cycle = preview.getDuration() + PREVIEW_GAP;
                float local = t % cycle;
                targetWeight = local < preview.getDuration() - 4f ? 1f : 0f;
                t = Math.min(local, preview.getDuration());
            }
            TARGET.reset();
            preview.pose(TARGET, t);
            ground(TARGET, preview);
        } else {
            anim = WORLD;
            hasTarget = active != null;
            targetWeight = active != null && !stopping ? 1f : 0f;
            t = active == null ? 0f : ticksSince(startedAt);
            if (hasTarget) {
                TARGET.reset();
                active.pose(TARGET, active.holds() ? t : Math.min(t, active.getDuration()));
                ground(TARGET, active);
            }
        }
        if (hasTarget) {
            breathe(TARGET, t);
        }
        long now = System.nanoTime();
        float dt = anim.last == 0L ? 0f : Math.min(0.1f, (now - anim.last) / 1.0e9f);
        if (!anim.ready && hasTarget) {
            TARGET.write(anim.value);
            anim.ready = true;
            anim.last = now;
        } else if (dt > 0.0015f) {
            anim.last = now;
            float k = 1f - (float) Math.exp(-dt * POSE_RATE);
            if (hasTarget) {
                TARGET.write(SCRATCH);
                for (int i = 0; i < Pose.FIELDS; i++) {
                    anim.value[i] += (SCRATCH[i] - anim.value[i]) * k;
                }
            }
            float kw = 1f - (float) Math.exp(-dt * (anim == WORLD && fastStop ? WEIGHT_RATE * 3f : WEIGHT_RATE));
            anim.weight += (targetWeight - anim.weight) * kw;
            if (Math.abs(targetWeight - anim.weight) < 0.002f) {
                anim.weight = targetWeight;
            }
        } else if (anim.last == 0L) {
            anim.last = now;
        }
        if (!anim.ready || anim.weight <= 0.001f) {
            if (anim.weight <= 0.001f && !hasTarget) {
                anim.ready = false;
            }
            return 0f;
        }
        SHOWN.read(anim.value);
        float w = anim.weight;
        return w * w * (3f - 2f * w);
    }

    private static void ground(Pose p, Emote emote) {
        if (emote.grounded() && p.tilt == 0f && p.pivot == 12f) {
            p.rootY -= p.footDrop();
        }
    }

    private static void breathe(Pose p, float t) {
        float breath = (float) Math.sin(t * 0.1f);
        p.bodyX += 0.8f * breath;
        p.rightArmZ += 1.2f * breath;
        p.leftArmZ -= 1.2f * breath;
        p.headX += 1.2f * (float) Math.sin(t * 0.07f);
    }

    public static void transformRoot(Entity entity) {
        float w = current(entity);
        if (w <= 0f) {
            return;
        }
        Pose p = SHOWN;
        GlStateManager.translate(-p.rootX * PIXEL * w, p.rootY * PIXEL * w, 0f);
        GlStateManager.rotate(p.rootYaw * w, 0f, 1f, 0f);
        GlStateManager.translate(0f, p.pivot * PIXEL, 0f);
        GlStateManager.rotate(p.tilt * w, 1f, 0f, 0f);
        GlStateManager.translate(0f, (12f - p.pivot) * PIXEL, 0f);
        GlStateManager.rotate(-p.lean * w, 1f, 0f, 0f);
        GlStateManager.rotate(p.roll * w, 0f, 0f, 1f);
        GlStateManager.translate(0f, -12f * PIXEL, 0f);
    }

    public static void poseModel(ModelBiped model, Entity entity) {
        LimbBender.clearHeldItem();
        float w = current(entity);
        if (w <= 0f) {
            return;
        }
        Pose p = SHOWN;
        set(model.bipedHead, p.headX, p.headY, p.headZ, w);
        set(model.bipedBody, p.bodyX, p.bodyY, p.bodyZ, w);
        float twist = model.bipedBody.rotateAngleY;
        set(model.bipedRightArm, p.rightArmX, p.rightArmY, p.rightArmZ, w);
        set(model.bipedLeftArm, p.leftArmX, p.leftArmY, p.leftArmZ, w);
        model.bipedRightArm.rotateAngleY += twist * w;
        model.bipedLeftArm.rotateAngleY += twist * w;
        model.bipedRightArm.rotationPointX = -(float) Math.cos(twist) * 5f;
        model.bipedRightArm.rotationPointZ = (float) Math.sin(twist) * 5f;
        model.bipedLeftArm.rotationPointX = (float) Math.cos(twist) * 5f;
        model.bipedLeftArm.rotationPointZ = -(float) Math.sin(twist) * 5f;
        set(model.bipedRightLeg, p.rightLegX - p.lean, p.rightLegY, p.rightLegZ, w);
        set(model.bipedLeftLeg, p.leftLegX - p.lean, p.leftLegY, p.leftLegZ, w);
        ModelBase.copyModelAngles(model.bipedHead, model.bipedHeadwear);
        LimbBender.apply(model, p.rightArmBend * w, p.leftArmBend * w, p.rightLegBend * w, p.leftLegBend * w);
        if (model instanceof ModelPlayer) {
            ModelPlayer player = (ModelPlayer) model;
            ModelBase.copyModelAngles(model.bipedLeftLeg, player.bipedLeftLegwear);
            ModelBase.copyModelAngles(model.bipedRightLeg, player.bipedRightLegwear);
            ModelBase.copyModelAngles(model.bipedLeftArm, player.bipedLeftArmwear);
            ModelBase.copyModelAngles(model.bipedRightArm, player.bipedRightArmwear);
            ModelBase.copyModelAngles(model.bipedBody, player.bipedBodyWear);
        }
    }

    private static void set(ModelRenderer part, float x, float y, float z, float w) {
        part.rotateAngleX += (x * RAD - part.rotateAngleX) * w;
        part.rotateAngleY += (y * RAD - part.rotateAngleY) * w;
        part.rotateAngleZ += (z * RAD - part.rotateAngleZ) * w;
    }

    public static List<Emote> getWheel() {
        load();
        return Collections.unmodifiableList(wheel);
    }

    public static boolean onWheel(Emote emote) {
        load();
        return wheel.contains(emote);
    }

    public static boolean toggleWheel(Emote emote) {
        load();
        if (wheel.remove(emote)) {
            save();
            return true;
        }
        if (wheel.size() >= WHEEL_SLOTS) {
            return false;
        }
        wheel.add(emote);
        save();
        return true;
    }

    private static File file() {
        return new File(new File(Minecraft.getMinecraft().mcDataDir, "avira"), "emotes.json");
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        File file = file();
        if (file.isFile()) {
            try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
                JsonObject root = new JsonParser().parse(reader).getAsJsonObject();
                if (root.has("wheel")) {
                    for (JsonElement element : root.getAsJsonArray("wheel")) {
                        Emote emote = Emotes.byId(element.getAsString());
                        if (emote != null && !wheel.contains(emote) && wheel.size() < WHEEL_SLOTS) {
                            wheel.add(emote);
                        }
                    }
                    return;
                }
            } catch (Exception e) {
                System.err.println("Avira: couldn't read " + file + ": " + e);
            }
        }
        for (String id : DEFAULT_WHEEL) {
            Emote emote = Emotes.byId(id);
            if (emote != null) {
                wheel.add(emote);
            }
        }
    }

    private static void save() {
        JsonObject root = new JsonObject();
        JsonArray ids = new JsonArray();
        for (Emote emote : wheel) {
            ids.add(new JsonPrimitive(emote.getId()));
        }
        root.add("wheel", ids);
        File file = file();
        file.getParentFile().mkdirs();
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(root, writer);
        } catch (Exception e) {
            System.err.println("Avira: couldn't save " + file + ": " + e);
        }
    }
}
