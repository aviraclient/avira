package avira.cosmetics;

import net.minecraft.client.renderer.GlStateManager;

public class Ears extends Cosmetic {

    public enum Style {
        CAT, BUNNY, FOX
    }

    private final Style style;
    private final int outer;
    private final int inner;

    public Ears(String id, String name, Style style, int outer, int inner) {
        super(id, name, Type.EARS);
        this.style = style;
        this.outer = outer;
        this.inner = inner;
    }

    @Override
    public void render(float age) {
        float twitch = (float) Math.max(0.0, Math.sin(age * 0.05)) > 0.97f ? 6f : 0f;
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * 2.6f, -8f, -0.6f);
            if (style == Style.BUNNY) {
                GlStateManager.rotate(side * (12f + twitch), 0f, 0f, 1f);
                Shapes.box(-0.9f, -7.5f, -0.5f, 0.9f, 0f, 0.5f, outer);
                Shapes.box(-0.5f, -6.8f, -0.7f, 0.5f, -0.8f, -0.4f, inner);
            } else {
                GlStateManager.rotate(side * (8f + twitch), 0f, 0f, 1f);
                Shapes.box(-1.4f, -1.2f, -0.5f, 1.4f, 0f, 0.5f, outer);
                Shapes.box(-1f, -2.4f, -0.5f, 1f, -1.2f, 0.5f, outer);
                Shapes.box(-0.55f, -3.4f, -0.5f, 0.55f, -2.4f, 0.5f, style == Style.FOX ? inner : outer);
                Shapes.box(-0.7f, -2f, -0.7f, 0.7f, -0.2f, -0.45f, style == Style.FOX ? 0xFF2A1A12 : inner);
            }
            GlStateManager.popMatrix();
        }
    }

    @Override
    public float previewCenterY() {
        return style == Style.BUNNY ? -11.5f : -9.5f;
    }

    @Override
    public float previewSize() {
        return style == Style.BUNNY ? 10f : 7f;
    }
}
