package avira.modules.impl;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.lwjgl.opengl.GL11;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.Toasts;
import avira.modules.settings.BooleanSetting;
import avira.modules.settings.KeySetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.TextSetting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import avira.ui.render.WorldText;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

public class WaypointsModule extends Module {

    private static final int[] PALETTE = { 0xFFF27AB8, 0xFF7AD7F2, 0xFF9AF27A, 0xFFF2D37A, 0xFFB47AF2, 0xFFF2907A };

    private final KeySetting addKey = add(new KeySetting("Add waypoint key"));
    private final KeySetting removeKey = add(new KeySetting("Remove nearest key"));
    private final TextSetting nextName = text("Next waypoint name", "", "Leave empty for Waypoint 1, 2...", 24);
    private final BooleanSetting beams = bool("Beams", true);
    private final NumberSetting maxDistance = number("Hide farther than", 50f, 5000f, 50f, 1000f, " blocks");

    private final List<JsonObject> all = new ArrayList<JsonObject>();
    private File file;
    private boolean loaded;

    public WaypointsModule() {
        super("Waypoints", "Mark spots with a key and see their name and distance from anywhere.", false);
    }

    private File file() {
        if (file == null) {
            file = new File(new File(mc.mcDataDir, "avira"), "waypoints.json");
        }
        return file;
    }

    private String scope() {
        if (mc.getCurrentServerData() != null) {
            return "server:" + mc.getCurrentServerData().serverIP.toLowerCase(Locale.ROOT);
        }
        if (mc.getIntegratedServer() != null) {
            return "world:" + mc.getIntegratedServer().getFolderName();
        }
        return "other";
    }

    private List<JsonObject> here() {
        List<JsonObject> list = new ArrayList<JsonObject>();
        if (mc.thePlayer == null) {
            return list;
        }
        String scope = scope();
        for (JsonObject point : all) {
            if (scope.equals(point.get("scope").getAsString()) && point.get("dim").getAsInt() == mc.thePlayer.dimension) {
                list.add(point);
            }
        }
        return list;
    }

    @Override
    public void onTick() {
        if (!loaded) {
            load();
        }
        boolean inGame = mc.currentScreen == null && mc.thePlayer != null;
        if (addKey.pressed() && inGame) {
            addHere();
        }
        if (removeKey.pressed() && inGame) {
            removeNearest();
        }
    }

    private void addHere() {
        List<JsonObject> current = here();
        String name = nextName.isEmpty() ? "Waypoint " + (current.size() + 1) : nextName.get().trim();
        JsonObject point = new JsonObject();
        point.addProperty("scope", scope());
        point.addProperty("dim", mc.thePlayer.dimension);
        point.addProperty("name", name);
        point.addProperty("x", Math.floor(mc.thePlayer.posX) + 0.5);
        point.addProperty("y", Math.floor(mc.thePlayer.posY));
        point.addProperty("z", Math.floor(mc.thePlayer.posZ) + 0.5);
        point.addProperty("color", PALETTE[all.size() % PALETTE.length]);
        all.add(point);
        nextName.set("");
        save();
        Toasts.show("WAYPOINT ADDED", name, Theme.ACCENT, 1600L);
    }

    private void removeNearest() {
        JsonObject nearest = null;
        double best = Double.MAX_VALUE;
        for (JsonObject point : here()) {
            double d = distanceSq(point);
            if (d < best) {
                best = d;
                nearest = point;
            }
        }
        if (nearest != null) {
            all.remove(nearest);
            save();
            Toasts.show("WAYPOINT REMOVED", nearest.get("name").getAsString(), 0xFF9A9AA5, 1600L);
        }
    }

    private double distanceSq(JsonObject point) {
        double dx = point.get("x").getAsDouble() - mc.thePlayer.posX;
        double dy = point.get("y").getAsDouble() - mc.thePlayer.posY;
        double dz = point.get("z").getAsDouble() - mc.thePlayer.posZ;
        return dx * dx + dy * dy + dz * dz;
    }

    @Override
    public void onRender3D(float partialTicks) {
        List<JsonObject> points = here();
        if (points.isEmpty()) {
            return;
        }
        RenderManager rm = mc.getRenderManager();
        double max = maxDistance.get();
        for (JsonObject point : points) {
            double distance = Math.sqrt(distanceSq(point));
            if (distance > max) {
                continue;
            }
            int color = point.get("color").getAsInt();
            double x = point.get("x").getAsDouble() - rm.viewerPosX;
            double y = point.get("y").getAsDouble() - rm.viewerPosY;
            double z = point.get("z").getAsDouble() - rm.viewerPosZ;
            if (beams.get()) {
                beam(x, y, z, color);
            }
            double labelDistance = Math.sqrt(x * x + (y + 1.5) * (y + 1.5) + z * z);
            double clamp = Math.min(1.0, 24.0 / Math.max(0.001, labelDistance));
            float scale = (float) Math.max(1.0, labelDistance / 8.0) * (float) clamp;
            String[] lines = { point.get("name").getAsString(), Math.round(distance) + " m" };
            WorldText.draw(lines, new int[] { color, 0xFFE3DAEB }, x * clamp, (y + 1.5) * clamp, z * clamp, scale, true);
        }
    }

    private void beam(double x, double y, double z, int color) {
        float r = (color >> 16 & 255) / 255f, g = (color >> 8 & 255) / 255f, b = (color & 255) / 255f;
        double w = 0.12;
        double top = 256 - y - mc.getRenderManager().viewerPosY;
        GlStateManager.pushMatrix();
        mc.entityRenderer.disableLightmap();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        GlStateManager.depthMask(false);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        double[][] faces = { { -w, -w, w, -w }, { w, -w, w, w }, { w, w, -w, w }, { -w, w, -w, -w } };
        for (double[] f : faces) {
            wr.pos(x + f[0], y, z + f[1]).color(r, g, b, 0.55f).endVertex();
            wr.pos(x + f[2], y, z + f[3]).color(r, g, b, 0.55f).endVertex();
            wr.pos(x + f[2], y + top, z + f[3]).color(r, g, b, 0f).endVertex();
            wr.pos(x + f[0], y + top, z + f[1]).color(r, g, b, 0f).endVertex();
        }
        Tessellator.getInstance().draw();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.depthMask(true);
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        mc.entityRenderer.enableLightmap();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    private void load() {
        loaded = true;
        all.clear();
        if (!file().isFile()) {
            return;
        }
        try (Reader reader = new InputStreamReader(new FileInputStream(file()), StandardCharsets.UTF_8)) {
            for (JsonElement element : new JsonParser().parse(reader).getAsJsonArray()) {
                JsonObject point = element.getAsJsonObject();
                if (point.has("scope") && point.has("dim") && point.has("name") && point.has("x") && point.has("y") && point.has("z") && point.has("color")) {
                    all.add(point);
                }
            }
        } catch (Exception e) {
            System.err.println("Avira: couldn't read " + file() + ": " + e);
        }
    }

    private void save() {
        JsonArray array = new JsonArray();
        for (JsonObject point : all) {
            array.add(point);
        }
        file().getParentFile().mkdirs();
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file()), StandardCharsets.UTF_8)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(array, writer);
        } catch (Exception e) {
            System.err.println("Avira: couldn't save " + file() + ": " + e);
        }
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.named("near_me"), centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
