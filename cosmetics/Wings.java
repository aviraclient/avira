package avira.cosmetics;

import net.minecraft.client.renderer.GlStateManager;

public class Wings extends Cosmetic {

    private static final float SPLIT = 0.45f;

    private final WingTexture texture;
    private final float width;
    private final float top;
    private final float bottom;
    private final float size;

    public Wings(String id, String name, WingTexture texture, float size) {
        super(id, name, Type.WINGS);
        this.texture = texture;
        this.size = size;
        if (texture.getStyle() == WingTexture.Style.DRAGON) {
            width = 27f;
            top = 4f;
            bottom = 14f;
        } else if (texture.getStyle() == WingTexture.Style.FEATHER) {
            width = 22f;
            top = 16.4f;
            bottom = 10f;
        } else {
            width = 20f;
            top = 12f;
            bottom = 10f;
        }
    }

    @Override
    public void render(float age) {
        float f = age * 0.1f;
        float open = 24f + (float) Math.sin(f) * 16f;
        float bend = 6f + (float) Math.sin(f - 0.7f) * 12f;
        float lift = texture.getStyle() == WingTexture.Style.DRAGON ? 10f : 4f;
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(516, 0.1f);
        GlStateManager.enableTexture2D();
        texture.bind();
        GlStateManager.pushMatrix();
        GlStateManager.translate(0f, 1.5f, 2.4f);
        GlStateManager.scale(size, size, size);
        for (int side = 0; side < 2; side++) {
            GlStateManager.pushMatrix();
            if (side == 1) {
                GlStateManager.scale(-1f, 1f, 1f);
            }
            GlStateManager.translate(-1f, 0f, 0f);
            GlStateManager.rotate(open, 0f, 1f, 0f);
            GlStateManager.rotate(lift, 0f, 0f, 1f);
            float inner = width * SPLIT;
            Shapes.panel(0f, -inner, -top, bottom, 0f, SPLIT, 0f, 1f);
            GlStateManager.translate(-inner, 0f, 0f);
            GlStateManager.rotate(bend, 0f, 1f, 0f);
            Shapes.panel(0f, -(width - inner), -top, bottom, SPLIT, 1f, 0f, 1f);
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
        GlStateManager.disableTexture2D();
    }

    @Override
    public float previewCenterY() {
        return 1.5f + (bottom - top) / 2f * size;
    }

    @Override
    public float previewSize() {
        return Math.max(2f * width + 2f, (top + bottom) * 1.4f) * size;
    }
}
