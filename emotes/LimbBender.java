package avira.emotes;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.PositionTextureVertex;
import net.minecraft.client.model.TexturedQuad;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.src.Config;
import net.optifine.shaders.SVertexFormat;

public final class LimbBender {

    private static final float MIN_BEND = 0.5f;
    private static final float RAD = (float) Math.PI / 180f;
    private static final float DEG = 180f / (float) Math.PI;

    private static final class Limb {
        final ModelRenderer source;
        final int slot;
        final float[] x = new float[24];
        final float[] y = new float[24];
        final float[] z = new float[24];
        final float[] u = new float[24];
        final float[] v = new float[24];
        final int[] part = new int[24];
        final float jointY;
        final float pivotZ;
        boolean wasShown;
        boolean visible;

        Limb(ModelRenderer source, int slot, ModelBox box) {
            this.source = source;
            this.slot = slot;
            float top = Float.MAX_VALUE, bottom = -Float.MAX_VALUE, front = Float.MAX_VALUE, back = -Float.MAX_VALUE;
            for (int i = 0; i < 8; i++) {
                PositionTextureVertex p = box.getVertex(i);
                top = Math.min(top, (float) p.vector3D.yCoord);
                bottom = Math.max(bottom, (float) p.vector3D.yCoord);
                front = Math.min(front, (float) p.vector3D.zCoord);
                back = Math.max(back, (float) p.vector3D.zCoord);
            }
            jointY = (top + bottom) / 2f;
            pivotZ = (front + back) / 2f;
            float middle = jointY;
            for (int q = 0; q < 6; q++) {
                TexturedQuad quad = box.getQuad(q);
                for (int k = 0; k < 4; k++) {
                    PositionTextureVertex p = quad.vertexPositions[k];
                    int i = q * 4 + k;
                    x[i] = (float) p.vector3D.xCoord;
                    y[i] = (float) p.vector3D.yCoord;
                    z[i] = (float) p.vector3D.zCoord;
                    u[i] = p.texturePositionX;
                    v[i] = p.texturePositionY;
                    part[i] = y[i] < middle ? 0 : 1;
                }
            }
        }
    }

    private static final class Rig {
        final Limb[] limbs;
        final float[] bends = new float[4];
        boolean pending;

        Rig(Limb[] limbs) {
            this.limbs = limbs;
        }
    }

    private static final Map<ModelBiped, Rig> RIGS = new WeakHashMap<ModelBiped, Rig>();
    private static final float[] OUT_X = new float[4], OUT_Y = new float[4], OUT_Z = new float[4], OUT_U = new float[4], OUT_V = new float[4];
    private static float rightArmBend;

    private LimbBender() {
    }

    private static Rig rig(ModelBiped model) {
        Rig rig = RIGS.get(model);
        if (rig != null) {
            return rig;
        }
        Limb[] limbs;
        if (model instanceof ModelPlayer) {
            ModelPlayer p = (ModelPlayer) model;
            limbs = new Limb[] {
                limb(model.bipedRightArm, 0), limb(model.bipedLeftArm, 1), limb(model.bipedRightLeg, 2), limb(model.bipedLeftLeg, 3),
                limb(p.bipedRightArmwear, 0), limb(p.bipedLeftArmwear, 1), limb(p.bipedRightLegwear, 2), limb(p.bipedLeftLegwear, 3),
            };
        } else {
            limbs = new Limb[] {
                limb(model.bipedRightArm, 0), limb(model.bipedLeftArm, 1), limb(model.bipedRightLeg, 2), limb(model.bipedLeftLeg, 3),
            };
        }
        rig = new Rig(limbs);
        RIGS.put(model, rig);
        return rig;
    }

    private static Limb limb(ModelRenderer source, int slot) {
        if (source == null || source.cubeList == null || source.cubeList.size() != 1) {
            return null;
        }
        ModelBox box = (ModelBox) source.cubeList.get(0);
        if (box.posY2 - box.posY1 < 4f) {
            return null;
        }
        return new Limb(source, slot, box);
    }

    public static void apply(ModelBiped model, float rightArm, float leftArm, float rightLeg, float leftLeg) {
        rightArmBend = rightArm;
        if (Math.abs(rightArm) < MIN_BEND && Math.abs(leftArm) < MIN_BEND && Math.abs(rightLeg) < MIN_BEND && Math.abs(leftLeg) < MIN_BEND) {
            return;
        }
        Rig rig = rig(model);
        rig.bends[0] = -rightArm;
        rig.bends[1] = -leftArm;
        rig.bends[2] = rightLeg;
        rig.bends[3] = leftLeg;
        for (Limb limb : rig.limbs) {
            if (limb == null) {
                continue;
            }
            if (!rig.pending) {
                limb.wasShown = limb.source.showModel;
                limb.visible = limb.source.showModel && !limb.source.isHidden;
            }
            limb.source.showModel = false;
        }
        rig.pending = true;
    }

    public static void finish(ModelBiped model, float scale) {
        Rig rig = RIGS.get(model);
        if (rig == null || !rig.pending) {
            return;
        }
        rig.pending = false;
        for (Limb limb : rig.limbs) {
            if (limb == null) {
                continue;
            }
            limb.source.showModel = limb.wasShown;
            if (limb.visible) {
                render(limb, rig.bends[limb.slot], scale);
            }
        }
    }

    private static void render(Limb limb, float bendDegrees, float scale) {
        ModelRenderer s = limb.source;
        GlStateManager.pushMatrix();
        GlStateManager.translate(s.offsetX, s.offsetY, s.offsetZ);
        GlStateManager.translate(s.rotationPointX * scale, s.rotationPointY * scale, s.rotationPointZ * scale);
        if (s.rotateAngleZ != 0f) {
            GlStateManager.rotate(s.rotateAngleZ * DEG, 0f, 0f, 1f);
        }
        if (s.rotateAngleY != 0f) {
            GlStateManager.rotate(s.rotateAngleY * DEG, 0f, 1f, 0f);
        }
        if (s.rotateAngleX != 0f) {
            GlStateManager.rotate(s.rotateAngleX * DEG, 1f, 0f, 0f);
        }
        float full = bendDegrees * RAD;
        float half = full / 2f;
        float cosHalf = (float) Math.cos(half), sinHalf = (float) Math.sin(half);
        float cosFull = (float) Math.cos(full), sinFull = (float) Math.sin(full);
        WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
        wr.begin(7, Config.isShaders() ? SVertexFormat.defVertexFormatTextured : DefaultVertexFormats.OLDMODEL_POSITION_TEX_NORMAL);
        for (int q = 0; q < 6; q++) {
            int base = q * 4;
            boolean top = true, bottom = true;
            for (int k = 0; k < 4; k++) {
                top &= limb.part[base + k] == 0;
                bottom &= limb.part[base + k] == 1;
            }
            if (top) {
                for (int k = 0; k < 4; k++) {
                    set(limb, base + k, k, limb.y[base + k], limb.v[base + k]);
                }
                emit(wr, scale);
            } else if (bottom) {
                for (int k = 0; k < 4; k++) {
                    set(limb, base + k, k, limb.y[base + k], limb.v[base + k]);
                    rotate(limb, k, cosFull, sinFull);
                }
                emit(wr, scale);
            } else {
                float vTop = 0f, vBottom = 0f;
                for (int k = 0; k < 4; k++) {
                    if (limb.part[base + k] == 0) {
                        vTop = limb.v[base + k];
                    } else {
                        vBottom = limb.v[base + k];
                    }
                }
                float vJoint = (vTop + vBottom) / 2f;
                for (int k = 0; k < 4; k++) {
                    int i = base + k;
                    if (limb.part[i] == 0) {
                        set(limb, i, k, limb.y[i], limb.v[i]);
                    } else {
                        set(limb, i, k, limb.jointY, vJoint);
                        rotate(limb, k, cosHalf, sinHalf);
                    }
                }
                emit(wr, scale);
                for (int k = 0; k < 4; k++) {
                    int i = base + k;
                    if (limb.part[i] == 0) {
                        set(limb, i, k, limb.jointY, vJoint);
                        rotate(limb, k, cosHalf, sinHalf);
                    } else {
                        set(limb, i, k, limb.y[i], limb.v[i]);
                        rotate(limb, k, cosFull, sinFull);
                    }
                }
                emit(wr, scale);
            }
        }
        Tessellator.getInstance().draw();
        GlStateManager.popMatrix();
    }

    private static void set(Limb limb, int i, int k, float y, float v) {
        OUT_X[k] = limb.x[i];
        OUT_Y[k] = y;
        OUT_Z[k] = limb.z[i];
        OUT_U[k] = limb.u[i];
        OUT_V[k] = v;
    }

    private static void rotate(Limb limb, int k, float cos, float sin) {
        float dy = OUT_Y[k] - limb.jointY;
        float dz = OUT_Z[k] - limb.pivotZ;
        OUT_Y[k] = limb.jointY + dy * cos - dz * sin;
        OUT_Z[k] = limb.pivotZ + dy * sin + dz * cos;
    }

    private static void emit(WorldRenderer wr, float scale) {
        float ax = OUT_X[0] - OUT_X[1], ay = OUT_Y[0] - OUT_Y[1], az = OUT_Z[0] - OUT_Z[1];
        float bx = OUT_X[2] - OUT_X[1], by = OUT_Y[2] - OUT_Y[1], bz = OUT_Z[2] - OUT_Z[1];
        float nx = by * az - bz * ay, ny = bz * ax - bx * az, nz = bx * ay - by * ax;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length > 1.0e-6f) {
            nx /= length;
            ny /= length;
            nz /= length;
        }
        for (int k = 0; k < 4; k++) {
            wr.pos(OUT_X[k] * scale, OUT_Y[k] * scale, OUT_Z[k] * scale).tex(OUT_U[k], OUT_V[k]).normal(nx, ny, nz).endVertex();
        }
    }

    public static void bendHeldItem(float scale) {
        if (Math.abs(rightArmBend) < MIN_BEND) {
            return;
        }
        GlStateManager.translate(0f, 4f * scale, 0f);
        GlStateManager.rotate(-rightArmBend, 1f, 0f, 0f);
        GlStateManager.translate(0f, -4f * scale, 0f);
    }

    public static void clearHeldItem() {
        rightArmBend = 0f;
    }
}
