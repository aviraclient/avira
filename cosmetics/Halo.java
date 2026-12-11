package avira.cosmetics;

import avira.ui.Theme;
import avira.ui.render.RenderUtil;
import net.minecraft.client.renderer.GlStateManager;

public class Halo extends Cosmetic {

    private final int color;
    private final boolean themed;

    public Halo(String id, String name, int color, boolean themed) {
        super(id, name, Type.HALO);
        this.color = color;
        this.themed = themed;
    }

    private int color() {
        return themed ? Theme.ACCENT : color;
    }

    @Override
    public void render(float age) {
        int c = color();
        float bob = (float) Math.sin(age * 0.08) * 0.4f;
        GlStateManager.pushMatrix();
        GlStateManager.translate(0f, -12.5f + bob, 0f);
        GlStateManager.rotate(8f, 1f, 0f, 0f);
        Shapes.ring(0f, 3.6f, 4.6f, c, c, 40);
        Shapes.tube(0f, 4.6f, 0.6f, c, 40);
        Shapes.tube(0f, 3.6f, 0.6f, c, 40);
        Shapes.additive(true);
        Shapes.ring(0f, 4.6f, 6.2f, RenderUtil.withAlpha(c, 0.45f), c & 0xFFFFFF, 40);
        Shapes.ring(0f, 2.2f, 3.6f, c & 0xFFFFFF, RenderUtil.withAlpha(c, 0.35f), 40);
        Shapes.additive(false);
        GlStateManager.popMatrix();
    }

    @Override
    public float previewCenterY() {
        return -12.5f;
    }

    @Override
    public float previewSize() {
        return 9f;
    }
}
