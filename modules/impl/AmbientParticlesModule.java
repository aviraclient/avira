package avira.modules.impl;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.lwjgl.opengl.GL11;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.settings.ColorSetting;
import avira.modules.settings.ModeSetting;
import avira.modules.settings.NumberSetting;
import avira.modules.settings.Setting;
import avira.ui.Theme;
import avira.ui.render.Icons;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;

public class AmbientParticlesModule extends Module {

    private static int softSprite = -1;
    private static int diskSprite = -1;

    private final ModeSetting kind = mode("Particles", "Fireflies", "Snow", "Petals", "Embers");
    private final ColorSetting color = color("Color", Theme.ACCENT).visibleWhen(new Setting.Condition() {
        @Override
        public boolean test() {
            return kind.is("Fireflies") || kind.is("Petals");
        }
    });
    private final NumberSetting amount = number("Amount", 10f, 250f, 10f, 80f, "");
    private final NumberSetting radius = number("Radius", 4f, 24f, 1f, 12f, " blocks");

    private final List<Mote> motes = new ArrayList<Mote>();
    private final Random random = new Random();

    private static final class Mote {
        double x, y, z, px, py, pz, vx, vy, vz;
        int age, life;
        float size, phase;
    }

    public AmbientParticlesModule() {
        super("Ambient Particles", "Fireflies, snow, petals or embers drift around you.", false);
    }

    @Override
    protected void onDisable() {
        motes.clear();
    }

    @Override
    public void onTick() {
        if (mc.thePlayer == null || mc.theWorld == null) {
            motes.clear();
            return;
        }
        double r = radius.get();
        for (int i = motes.size() - 1; i >= 0; i--) {
            Mote m = motes.get(i);
            m.px = m.x;
            m.py = m.y;
            m.pz = m.z;
            m.age++;
            step(m);
            double dx = m.x - mc.thePlayer.posX, dz = m.z - mc.thePlayer.posZ;
            if (m.age >= m.life || dx * dx + dz * dz > r * r * 1.4 || Math.abs(m.y - mc.thePlayer.posY) > 12.0) {
                motes.remove(i);
            }
        }
        int target = (int) (float) amount.get();
        int spawns = 0;
        while (motes.size() < target && spawns++ < 12) {
            spawn(r);
        }
        while (motes.size() > target) {
            motes.remove(motes.size() - 1);
        }
    }

    private void step(Mote m) {
        float t = (m.age + m.phase * 100f) * 0.05f;
        if (kind.is("Snow")) {
            m.x += m.vx + Math.sin(t) * 0.01;
            m.y += m.vy;
            m.z += m.vz + Math.cos(t * 0.8f) * 0.01;
        } else if (kind.is("Petals")) {
            m.x += m.vx + Math.sin(t * 0.7f) * 0.025;
            m.y += m.vy;
            m.z += m.vz + Math.sin(t * 1.1f) * 0.02;
        } else if (kind.is("Embers")) {
            m.x += m.vx + Math.sin(t * 2f) * 0.006;
            m.y += m.vy;
            m.z += m.vz + Math.cos(t * 2f) * 0.006;
        } else {
            m.x += Math.sin(t * 0.9f + m.phase * 6f) * 0.012;
            m.y += Math.sin(t * 0.6f) * 0.006;
            m.z += Math.cos(t * 0.7f + m.phase * 6f) * 0.012;
        }
    }

    private void spawn(double r) {
        double angle = random.nextDouble() * Math.PI * 2.0;
        double dist = Math.sqrt(random.nextDouble()) * r;
        Mote m = new Mote();
        m.x = mc.thePlayer.posX + Math.cos(angle) * dist;
        m.z = mc.thePlayer.posZ + Math.sin(angle) * dist;
        boolean falling = kind.is("Snow") || kind.is("Petals");
        boolean rising = kind.is("Embers");
        m.y = mc.thePlayer.posY + (falling ? 3.0 + random.nextDouble() * 5.0 : rising ? -1.0 + random.nextDouble() * 2.0 : random.nextDouble() * 3.5);
        if (!mc.theWorld.isAirBlock(new BlockPos(m.x, m.y, m.z))) {
            return;
        }
        m.px = m.x;
        m.py = m.y;
        m.pz = m.z;
        m.phase = random.nextFloat();
        m.life = 80 + random.nextInt(120);
        if (falling) {
            m.vx = (random.nextDouble() - 0.5) * 0.01;
            m.vz = (random.nextDouble() - 0.5) * 0.01;
            m.vy = kind.is("Snow") ? -0.03 - random.nextDouble() * 0.02 : -0.02 - random.nextDouble() * 0.015;
            m.size = kind.is("Snow") ? 0.035f + random.nextFloat() * 0.03f : 0.05f + random.nextFloat() * 0.03f;
        } else if (rising) {
            m.vy = 0.02 + random.nextDouble() * 0.025;
            m.size = 0.025f + random.nextFloat() * 0.025f;
        } else {
            m.size = 0.04f + random.nextFloat() * 0.03f;
        }
        motes.add(m);
    }

    @Override
    public void onRender3D(float partialTicks) {
        if (motes.isEmpty()) {
            return;
        }
        RenderManager rm = mc.getRenderManager();
        float rx = ActiveRenderInfo.getRotationX();
        float rz = ActiveRenderInfo.getRotationZ();
        float ryz = ActiveRenderInfo.getRotationYZ();
        float rxy = ActiveRenderInfo.getRotationXY();
        float rxz = ActiveRenderInfo.getRotationXZ();
        boolean snow = kind.is("Snow");
        boolean fireflies = kind.is("Fireflies");
        boolean additive = fireflies || kind.is("Embers");
        GlStateManager.pushMatrix();
        mc.entityRenderer.disableLightmap();
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(sprite(snow));
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, additive ? 1 : 771, 1, 0);
        GlStateManager.depthMask(false);
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int i = 0; i < motes.size(); i++) {
            Mote m = motes.get(i);
            float age = m.age + partialTicks;
            float fade = age / 20f;
            float out = (m.life - age) / 25f;
            if (out < fade) {
                fade = out;
            }
            if (fade > 1f) {
                fade = 1f;
            }
            if (fade <= 0f) {
                continue;
            }
            float alpha = fade;
            if (fireflies) {
                float pulse = MathHelper.sin(age * 0.12f + m.phase * 20f);
                alpha *= 0.45f + 0.55f * (pulse > 0f ? pulse : 0f);
            }
            double x = m.px + (m.x - m.px) * partialTicks - rm.viewerPosX;
            double y = m.py + (m.y - m.py) * partialTicks - rm.viewerPosY;
            double z = m.pz + (m.z - m.pz) * partialTicks - rm.viewerPosZ;
            int c = tint(m);
            int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255, a = (int) (alpha * 255f);
            float s = m.size;
            wr.pos(x - rx * s - rxy * s, y - rz * s, z - ryz * s - rxz * s).tex(1.0, 1.0).color(r, g, b, a).endVertex();
            wr.pos(x - rx * s + rxy * s, y + rz * s, z - ryz * s + rxz * s).tex(1.0, 0.0).color(r, g, b, a).endVertex();
            wr.pos(x + rx * s + rxy * s, y + rz * s, z + ryz * s + rxz * s).tex(0.0, 0.0).color(r, g, b, a).endVertex();
            wr.pos(x + rx * s - rxy * s, y - rz * s, z + ryz * s - rxz * s).tex(0.0, 1.0).color(r, g, b, a).endVertex();
        }
        Tessellator.getInstance().draw();
        GlStateManager.depthMask(true);
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        mc.entityRenderer.enableLightmap();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    private static int sprite(boolean disk) {
        int id = disk ? diskSprite : softSprite;
        if (id != -1) {
            return id;
        }
        int size = 32;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                float dx = (px + 0.5f) / size * 2f - 1f, dy = (py + 0.5f) / size * 2f - 1f;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                float a;
                if (disk) {
                    a = d >= 1f ? 0f : Math.min(1f, (1f - d) * 10f) * (1f - 0.2f * d);
                } else {
                    a = d >= 1f ? 0f : (1f - d) * (1f - d) * 0.6f + (1f - d) * 0.4f;
                }
                image.setRGB(px, py, Math.round(a * 255f) << 24 | 0xFFFFFF);
            }
        }
        id = TextureUtil.glGenTextures();
        TextureUtil.uploadTextureImageAllocate(id, image, true, true);
        if (disk) {
            diskSprite = id;
        } else {
            softSprite = id;
        }
        return id;
    }

    private int tint(Mote m) {
        if (kind.is("Snow")) {
            return 0xFFF4F8FF;
        }
        if (kind.is("Embers")) {
            return m.phase > 0.5f ? 0xFFFF8A3D : 0xFFFFC14D;
        }
        return color.get(m.phase);
    }

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.named("flare"), centerX, centerY, maxHeight, color.get());
    }
}
