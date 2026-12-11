package avira.cosmetics;

import net.minecraft.client.renderer.GlStateManager;

public class Bandana extends Cosmetic {

    private final int cloth;
    private final int pattern;

    public Bandana(String id, String name, int cloth, int pattern) {
        super(id, name, Type.BANDANA);
        this.cloth = cloth;
        this.pattern = pattern;
    }

    @Override
    public void render(float age) {
        float r = 4.3f, top = -7.4f, bottom = -5.6f, t = 0.35f;
        Shapes.box(-r, top, -r, r, bottom, -r + t, cloth);
        Shapes.box(-r, top, r - t, r, bottom, r, cloth);
        Shapes.box(-r, top, -r, -r + t, bottom, r, cloth);
        Shapes.box(r - t, top, -r, r, bottom, r, cloth);
        for (int i = -1; i <= 1; i++) {
            Shapes.box(i * 2.4f - 0.4f, -6.9f, -r - 0.05f, i * 2.4f + 0.4f, -6.1f, -r + 0.1f, pattern);
        }
        Shapes.box(-0.9f, -7.2f, r, 0.9f, -5.8f, r + 1f, cloth);
        float sway = (float) Math.sin(age * 0.12) * 6f;
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * 0.5f, -6.3f, r + 0.8f);
            GlStateManager.rotate(25f + sway * side, 1f, 0f, 0f);
            GlStateManager.rotate(side * 12f, 0f, 0f, 1f);
            Shapes.box(-0.5f, 0f, -0.15f, 0.5f, 3.2f, 0.15f, cloth);
            GlStateManager.popMatrix();
        }
    }

    @Override
    public float previewCenterY() {
        return -6.5f;
    }

    @Override
    public float previewSize() {
        return 8f;
    }
}
