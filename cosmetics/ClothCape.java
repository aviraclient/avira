package avira.cosmetics;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.MathHelper;

public final class ClothCape {

    private static final int COLS = 7;
    private static final int ROWS = 13;
    private static final float WIDTH = 10f;
    private static final float LENGTH = 16f;
    private static final float ANCHOR_Z = 2.4f;
    private static final float PIXEL = 0.9375f / 16f;
    private static final int SUBSTEPS = 6;
    private static final int ITERATIONS = 4;
    private static final float GRAVITY = 0.85f;
    private static final float DAMPING = 0.972f;
    private static final float SETTLE = 0.07f;
    private static final float TEX_W = 64f;
    private static final float TEX_H = 32f;

    private static final int COUNT = COLS * ROWS;
    private static final float[] pos = new float[COUNT * 3];
    private static final float[] old = new float[COUNT * 3];
    private static final float[] last = new float[COUNT * 3];
    private static final float[] frame = new float[COUNT * 3];
    private static final float[] lerp = new float[COUNT * 3];
    private static final float[] outer = new float[COUNT * 3];
    private static final float[] normals = new float[COUNT * 3];
    private static final int[] links;
    private static final float[] rest;

    private static AbstractClientPlayer owner;
    private static boolean ready;
    private static float time;

    static {
        int[] buffer = new int[COUNT * 16];
        float[] lengths = new float[COUNT * 8];
        int n = 0;
        int[][] offsets = { { 1, 0 }, { 0, 1 }, { 1, 1 }, { -1, 1 }, { 2, 0 }, { 0, 2 } };
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                for (int[] o : offsets) {
                    int c2 = c + o[0], r2 = r + o[1];
                    if (c2 < 0 || c2 >= COLS || r2 >= ROWS) {
                        continue;
                    }
                    int a = index(c, r), b = index(c2, r2);
                    buffer[n * 2] = a;
                    buffer[n * 2 + 1] = b;
                    float dx = rx(c2) - rx(c), dy = ry(r2) - ry(r);
                    lengths[n] = (float) Math.sqrt(dx * dx + dy * dy);
                    n++;
                }
            }
        }
        links = new int[n * 2];
        rest = new float[n];
        System.arraycopy(buffer, 0, links, 0, n * 2);
        System.arraycopy(lengths, 0, rest, 0, n);
    }

    private ClothCape() {
    }

    private static int index(int c, int r) {
        return r * COLS + c;
    }

    private static float rx(int c) {
        return -WIDTH / 2f + WIDTH * c / (COLS - 1);
    }

    private static float ry(int r) {
        return LENGTH * r / (ROWS - 1);
    }

    private static void reset(boolean sneaking) {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int i = index(c, r) * 3;
                pos[i] = rx(c);
                pos[i + 1] = ry(r) * 0.97f + (sneaking ? 2.3f : 0f);
                pos[i + 2] = ANCHOR_Z + ry(r) * 0.12f + (sneaking ? ry(r) * 0.45f : 0f);
            }
        }
        System.arraycopy(pos, 0, old, 0, pos.length);
        System.arraycopy(pos, 0, last, 0, pos.length);
        ready = true;
    }

    public static void tick(AbstractClientPlayer player) {
        if (player == null) {
            owner = null;
            ready = false;
            return;
        }
        double dx = player.posX - player.prevPosX;
        double dy = player.posY - player.prevPosY;
        double dz = player.posZ - player.prevPosZ;
        if (player != owner || !ready || dx * dx + dy * dy + dz * dz > 16.0) {
            owner = player;
            reset(player.isSneaking());
        }
        System.arraycopy(pos, 0, last, 0, pos.length);
        float yawFrom = player.prevRenderYawOffset;
        float turn = MathHelper.wrapAngleTo180_float(player.renderYawOffset - player.prevRenderYawOffset);
        float speed = (float) Math.min(1.0, Math.sqrt(dx * dx + dz * dz) / 0.28);
        boolean sneaking = player.isSneaking();
        for (int s = 1; s <= SUBSTEPS; s++) {
            float yawA = yawFrom + turn * (s - 1) / SUBSTEPS;
            float yawB = yawFrom + turn * s / SUBSTEPS;
            moveFrame(yawA, yawB, (float) dx / SUBSTEPS, (float) dy / SUBSTEPS, (float) dz / SUBSTEPS);
            time += 1f / SUBSTEPS;
            integrate(speed);
            for (int k = 0; k < ITERATIONS; k++) {
                solve(sneaking);
            }
        }
    }

    private static void moveFrame(float yawA, float yawB, float wx, float wy, float wz) {
        float ra = yawA * (float) Math.PI / 180f, rb = yawB * (float) Math.PI / 180f;
        float ca = MathHelper.cos(ra), sa = MathHelper.sin(ra);
        float cb = MathHelper.cos(rb), sb = MathHelper.sin(rb);
        float mx = wx / PIXEL, my = wy / PIXEL, mz = wz / PIXEL;
        System.arraycopy(old, 0, frame, 0, old.length);
        transform(pos, ca, sa, cb, sb, mx, my, mz);
        transform(old, ca, sa, cb, sb, mx, my, mz);
    }

    private static void transform(float[] p, float ca, float sa, float cb, float sb, float mx, float my, float mz) {
        for (int i = 0; i < p.length; i += 3) {
            float x = p[i], y = p[i + 1], z = p[i + 2];
            float wx = x * ca + z * sa - mx;
            float wy = -y - my;
            float wz = x * sa - z * ca - mz;
            p[i] = wx * cb + wz * sb;
            p[i + 1] = -wy;
            p[i + 2] = wx * sb - wz * cb;
        }
    }

    private static void integrate(float speed) {
        float dt = 1f / SUBSTEPS;
        float g = GRAVITY * dt * dt;
        float gust = 0.12f * speed * dt * dt;
        for (int r = 1; r < ROWS; r++) {
            float along = r / (float) (ROWS - 1);
            for (int c = 0; c < COLS; c++) {
                int i = index(c, r) * 3;
                float vx = (pos[i] - old[i]) * DAMPING - (pos[i] - frame[i]) * SETTLE;
                float vy = (pos[i + 1] - old[i + 1]) * DAMPING - (pos[i + 1] - frame[i + 1]) * SETTLE;
                float vz = (pos[i + 2] - old[i + 2]) * DAMPING - (pos[i + 2] - frame[i + 2]) * SETTLE;
                old[i] = pos[i];
                old[i + 1] = pos[i + 1];
                old[i + 2] = pos[i + 2];
                float wave = MathHelper.sin(time * 0.9f - r * 0.55f + c * 0.35f) * along;
                pos[i] += vx + wave * gust * 0.4f;
                pos[i + 1] += vy + g;
                pos[i + 2] += vz + wave * gust;
            }
        }
    }

    private static void solve(boolean sneaking) {
        for (int k = 0; k < rest.length; k++) {
            int a = links[k * 2] * 3, b = links[k * 2 + 1] * 3;
            float dx = pos[b] - pos[a], dy = pos[b + 1] - pos[a + 1], dz = pos[b + 2] - pos[a + 2];
            float d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < 1.0e-5f) {
                continue;
            }
            float stiffness = rest[k] > 2.5f ? 0.35f : 1f;
            float diff = (d - rest[k]) / d * 0.5f * stiffness;
            boolean pinA = a < COLS * 3, pinB = b < COLS * 3;
            float wa = pinA ? 0f : pinB ? 2f : 1f, wb = pinB ? 0f : pinA ? 2f : 1f;
            pos[a] += dx * diff * wa;
            pos[a + 1] += dy * diff * wa;
            pos[a + 2] += dz * diff * wa;
            pos[b] -= dx * diff * wb;
            pos[b + 1] -= dy * diff * wb;
            pos[b + 2] -= dz * diff * wb;
        }
        float lean = sneaking ? 0.48f : 0f;
        float drop = sneaking ? 2.3f : 0f;
        for (int c = 0; c < COLS; c++) {
            int i = index(c, 0) * 3;
            pos[i] = rx(c);
            pos[i + 1] = drop;
            pos[i + 2] = ANCHOR_Z;
        }
        for (int i = COLS * 3; i < pos.length; i += 3) {
            float y = Math.max(0f, pos[i + 1] - drop);
            float wall = ANCHOR_Z - 0.3f + Math.min(y, 12f) * lean;
            if (pos[i + 2] < wall) {
                pos[i + 2] = wall;
            }
        }
    }

    private static void computeNormals(float[] p, float[] out) {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int l = index(Math.max(0, c - 1), r) * 3, rr = index(Math.min(COLS - 1, c + 1), r) * 3;
                int u = index(c, Math.max(0, r - 1)) * 3, d = index(c, Math.min(ROWS - 1, r + 1)) * 3;
                float ax = p[rr] - p[l], ay = p[rr + 1] - p[l + 1], az = p[rr + 2] - p[l + 2];
                float bx = p[d] - p[u], by = p[d + 1] - p[u + 1], bz = p[d + 2] - p[u + 2];
                float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
                float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (len < 1.0e-5f) {
                    len = 1f;
                    nz = 1f;
                }
                int i = index(c, r) * 3;
                out[i] = nx / len;
                out[i + 1] = ny / len;
                out[i + 2] = nz / len;
            }
        }
    }

    public static void render(AbstractClientPlayer player, float partialTicks) {
        if (!ready || player != owner) {
            reset(player.isSneaking());
            owner = player;
        }
        float[] p = lerp, n = normals, back = outer;
        for (int i = 0; i < p.length; i++) {
            p[i] = last[i] + (pos[i] - last[i]) * partialTicks;
        }
        computeNormals(p, n);
        for (int i = 0; i < p.length; i++) {
            back[i] = p[i] + n[i] * 0.5f;
        }

        GlStateManager.pushMatrix();
        GlStateManager.scale(0.0625f, 0.0625f, 0.0625f);
        GlStateManager.disableCull();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        Tessellator tessellator = Tessellator.getInstance();
        WorldRenderer wr = tessellator.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_NORMAL);
        for (int r = 0; r < ROWS - 1; r++) {
            for (int c = 0; c < COLS - 1; c++) {
                int[] q = { index(c, r), index(c + 1, r), index(c + 1, r + 1), index(c, r + 1) };
                for (int k = 0; k < 4; k++) {
                    int cc = q[k] % COLS, rr = q[k] / COLS;
                    float u = (1f + 10f * cc / (COLS - 1)) / TEX_W;
                    float v = (1f + 16f * rr / (ROWS - 1)) / TEX_H;
                    put(wr, back, n, q[k], u, v, 1f);
                }
                for (int k = 3; k >= 0; k--) {
                    int cc = q[k] % COLS, rr = q[k] / COLS;
                    float u = (22f - 10f * cc / (COLS - 1)) / TEX_W;
                    float v = (1f + 16f * rr / (ROWS - 1)) / TEX_H;
                    put(wr, p, n, q[k], u, v, -1f);
                }
            }
        }
        for (int r = 0; r < ROWS - 1; r++) {
            for (int side = 0; side < 2; side++) {
                int c = side == 0 ? 0 : COLS - 1;
                int a = index(c, r), b = index(c, r + 1);
                float u = 0.5f / TEX_W;
                float v0 = (1f + 16f * r / (ROWS - 1)) / TEX_H, v1 = (1f + 16f * (r + 1) / (ROWS - 1)) / TEX_H;
                put(wr, p, n, a, u, v0, 1f);
                put(wr, back, n, a, u, v0, 1f);
                put(wr, back, n, b, u, v1, 1f);
                put(wr, p, n, b, u, v1, 1f);
            }
        }
        for (int c = 0; c < COLS - 1; c++) {
            int a = index(c, ROWS - 1), b = index(c + 1, ROWS - 1);
            float u0 = (11f + 10f * c / (COLS - 1)) / TEX_W, u1 = (11f + 10f * (c + 1) / (COLS - 1)) / TEX_W;
            put(wr, p, n, a, u0, 0.5f / TEX_H, 1f);
            put(wr, back, n, a, u0, 0.5f / TEX_H, 1f);
            put(wr, back, n, b, u1, 0.5f / TEX_H, 1f);
            put(wr, p, n, b, u1, 0.5f / TEX_H, 1f);
        }
        tessellator.draw();
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
    }

    private static void put(WorldRenderer wr, float[] p, float[] n, int index, float u, float v, float facing) {
        int i = index * 3;
        wr.pos(p[i], p[i + 1], p[i + 2]).tex(u, v).normal(n[i] * facing, n[i + 1] * facing, n[i + 2] * facing).endVertex();
    }
}
