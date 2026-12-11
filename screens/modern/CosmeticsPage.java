package avira.screens.modern;

import java.util.HashMap;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import avira.AviraClient;
import avira.cosmetics.Cape;
import avira.cosmetics.Cosmetic;
import avira.cosmetics.CosmeticsManager;
import avira.cosmetics.Shapes;
import avira.ui.Theme;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts.Face;
import avira.ui.render.Icons;
import avira.ui.render.ImageTexture;
import avira.ui.render.PlayerPreview;
import avira.ui.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;

final class CosmeticsPage extends MenuPage {

    private static final String[] RAIL = { "Capes", "Hats", "Wings", "Halos", "Ears", "Bandana", "Auras" };
    static final float GRID_X = ModernMenu.RAIL_X + ModernMenu.RAIL_W + 20f;
    static final float GRID_W = 470f;
    static final float CARD_GAP = 10f, CARD_W = (GRID_W - CARD_GAP * 3f) / 4f, CARD_H = 138f;
    static final float PREVIEW_X = GRID_X + GRID_W + 12f;
    static final float PREVIEW_W = ModernMenu.RIGHT - 14f - PREVIEW_X;
    private static final Map<String, ImageTexture> THUMBNAILS = new HashMap<String, ImageTexture>();

    private final ModernMenu.Scroll scroll = new ModernMenu.Scroll();
    private ImageTexture[] railIcons;
    private int rail;
    private float yaw = 160f;
    private boolean rotating;
    private int lastDragX;

    CosmeticsPage(ModernMenu m) {
        super(m);
    }

    @Override
    void open() {
        railIcons = new ImageTexture[] { Icons.COSMETICS, Icons.named("theater_comedy"), Icons.named("flare"), Icons.named("radio_button_unchecked"),
                Icons.named("mood"), Icons.named("label"), Icons.named("whatshot") };
    }

    private Cosmetic.Type type() {
        return rail == 0 ? null : Cosmetic.Type.values()[rail - 1];
    }

    private static CosmeticsManager cosmetics() {
        return AviraClient.getInstance.getCosmeticsManager;
    }

    private int count() {
        Cosmetic.Type type = type();
        return type == null ? cosmetics().getCapes().size() : cosmetics().getCosmetics(type).size();
    }

    @Override
    void draw(int mouseX, int mouseY) {
        m.drawRail("cos", RAIL, railIcons, rail, mouseX, mouseY);
        drawGrid(mouseX, mouseY);
        drawPreview(mouseX, mouseY);
    }

    static float cardX(int index) {
        return GRID_X + (index % 4) * (CARD_W + CARD_GAP);
    }

    private float cardY(int index) {
        return ModernMenu.BODY_TOP + (index / 4) * (CARD_H + CARD_GAP) - scroll.value;
    }

    private void drawGrid(int mouseX, int mouseY) {
        float top = ModernMenu.BODY_TOP, bottom = ModernMenu.BODY_BOTTOM;
        int count = count();
        int rows = (count + 3) / 4;
        float max = scroll.update(rows * (CARD_H + CARD_GAP) - CARD_GAP, bottom - top, m.delta);
        boolean inGrid = m.over(mouseX, mouseY, GRID_X, top, GRID_W, bottom - top);
        Cosmetic.Type type = type();
        int loads = 0;
        m.clip(GRID_X - 4f, top - 2f, GRID_W + 8f, bottom - top + 2f);
        for (int i = 0; i < count; i++) {
            float x = cardX(i), y = cardY(i);
            if (y + CARD_H < top || y > bottom) {
                continue;
            }
            if (type == null) {
                Cape cape = cosmetics().getCapes().get(i);
                boolean load = loads < 2 && !THUMBNAILS.containsKey(cape.getId());
                if (load) {
                    loads++;
                }
                drawCape(cape, x, y, inGrid, mouseX, mouseY, load);
            } else {
                Cosmetic cosmetic = cosmetics().getCosmetics(type).get(i);
                drawCosmetic(cosmetic, x, y, inGrid, mouseX, mouseY);
            }
        }
        m.unclip();
        m.scrollbar(GRID_X + GRID_W + 3f, top, bottom, scroll.value, max);
    }

    private void cardFrame(String key, float x, float y, boolean equipped, boolean inGrid, int mouseX, int mouseY) {
        float hover = m.anim("cos.h." + key, inGrid && m.over(mouseX, mouseY, x, y, CARD_W, CARD_H));
        float on = m.anim("cos.on." + key, equipped);
        RenderUtil.roundedRect(m.X(x), m.Y(y), CARD_W * m.u(), CARD_H * m.u(), 14f * m.u(), RenderUtil.lerpColor(ModernMenu.SURFACE, ModernMenu.SURFACE_HOVER, hover));
        RenderUtil.roundedOutline(m.X(x), m.Y(y), CARD_W * m.u(), CARD_H * m.u(), 14f * m.u(), RenderUtil.snap((0.6f + 0.8f * on) * m.u()),
                RenderUtil.lerpColor(RenderUtil.lerpColor(ModernMenu.LINE, ModernMenu.LINE2, hover), Theme.ACCENT, on));
        RenderUtil.roundedRect(m.X(x + 6f), m.Y(y + 6f), (CARD_W - 12f) * m.u(), 92f * m.u(), 10f * m.u(), ModernMenu.WELL);
    }

    private void cardLabel(String name, float x, float y, boolean equipped, boolean free) {
        m.f(Face.SEMIBOLD, 7.8f).draw(ModernMenu.fit(m.f(Face.SEMIBOLD, 7.8f), name, (CARD_W - 12f) * m.u()), m.X(x + CARD_W / 2f), m.Y(y + 112f), ModernMenu.TEXT, 0f, Align.CENTER);
        String status = equipped ? "Equipped" : free ? "Free" : "Premium";
        m.f(Face.REGULAR, 6.6f).draw(status, m.X(x + CARD_W / 2f), m.Y(y + 125f), equipped ? Theme.ACCENT_SOFT : ModernMenu.TEXT3, 0.02f, Align.CENTER);
    }

    private void drawCape(Cape cape, float x, float y, boolean inGrid, int mouseX, int mouseY, boolean load) {
        boolean equipped = cape == cosmetics().getEquippedCape();
        cardFrame("cape." + cape.getId(), x, y, equipped, inGrid, mouseX, mouseY);
        float hover = m.anim("cos.h.cape." + cape.getId(), inGrid && m.over(mouseX, mouseY, x, y, CARD_W, CARD_H));
        ImageTexture thumb = load ? thumbnail(cape, false) : THUMBNAILS.get(cape.getId());
        if (thumb != null) {
            float th = 80f * m.u() * (1f + 0.05f * hover);
            float tw = th * 10f / 16f;
            thumb.draw(m.X(x + CARD_W / 2f) - tw / 2f, m.Y(y + 52f) - th / 2f, tw, th, 0xFFFFFFFF);
        }
        cardLabel(cape.getName(), x, y, equipped, cape.isFree());
    }

    private void drawCosmetic(Cosmetic cosmetic, float x, float y, boolean inGrid, int mouseX, int mouseY) {
        boolean equipped = cosmetic == cosmetics().getEquipped(cosmetic.getType());
        cardFrame("item." + cosmetic.getId(), x, y, equipped, inGrid, mouseX, mouseY);
        float hover = m.anim("cos.h.item." + cosmetic.getId(), inGrid && m.over(mouseX, mouseY, x, y, CARD_W, CARD_H));
        float spin = (Minecraft.getSystemTime() % 7200L) / 20f;
        drawModel(cosmetic, m.X(x + CARD_W / 2f), m.Y(y + 56f), 62f * m.u() * (1f + 0.06f * hover), spin);
        cardLabel(cosmetic.getName(), x, y, equipped, true);
    }

    private void drawPreview(int mouseX, int mouseY) {
        float top = ModernMenu.BODY_TOP, bottom = ModernMenu.BODY_BOTTOM;
        m.card(PREVIEW_X, top, PREVIEW_W, bottom - top, 18f, ModernMenu.CARD);
        m.caps("PREVIEW", PREVIEW_X + 18f, top + 18f, ModernMenu.TEXT3);
        float cx = PREVIEW_X + PREVIEW_W / 2f;
        if (!rotating) {
            yaw += m.delta * 22f;
        }
        RenderUtil.glow(m.X(cx), m.Y(top + 170f), 92f * m.u(), Theme.accent(0x26));
        Cosmetic.Type type = type();
        Cape cape = cosmetics().getEquippedCape();
        Cosmetic worn = type == null ? null : cosmetics().getEquipped(type);
        if (m.mc.thePlayer != null) {
            PlayerPreview.draw(m.X(cx), m.Y(top + 262f), 66f * m.u(), yaw, m.mc.thePlayer);
            m.f(Face.REGULAR, 6.4f).draw("Drag to turn", m.X(cx), m.Y(top + 278f), ModernMenu.TEXT3, 0.04f, Align.CENTER);
        } else if (worn != null) {
            drawModel(worn, m.X(cx), m.Y(top + 160f), 120f * m.u(), yaw);
        } else if (type == null && cape != null) {
            ImageTexture thumb = thumbnail(cape, true);
            if (thumb != null) {
                thumb.draw(m.X(cx - 44f), m.Y(top + 90f), 88f * m.u(), 140f * m.u(), 0xFFFFFFFF);
            }
        } else {
            m.f(Face.REGULAR, 7.6f).draw("Join a world to see yourself", m.X(cx), m.Y(top + 170f), ModernMenu.TEXT3, 0f, Align.CENTER);
        }
        boolean wearing = type == null ? cape != null : worn != null;
        String name = type == null ? cape == null ? "No cape" : cape.getName() : worn == null ? "Nothing on" : worn.getName();
        m.f(Face.SEMIBOLD, 11f).draw(name, m.X(cx), m.Y(top + 296f), ModernMenu.TEXT, 0f, Align.CENTER);
        m.f(Face.SEMIBOLD, 6f).draw(RAIL[rail].toUpperCase(), m.X(cx), m.Y(top + 309f), ModernMenu.TEXT3, 0.16f, Align.CENTER);
        m.button("cos.unequip", cx - 56f, top + 318f, 112f, 26f, "Unequip", false, wearing, mouseX, mouseY);
        if (type == null) {
            float rowY = bottom - 42f;
            RenderUtil.roundedRect(m.X(PREVIEW_X + 14f), m.Y(rowY), (PREVIEW_W - 28f) * m.u(), 32f * m.u(), 11f * m.u(), ModernMenu.SURFACE);
            m.f(Face.REGULAR, 8f).draw("Cloth physics", m.X(PREVIEW_X + 26f), m.Y(rowY + 16f), ModernMenu.TEXT, 0f, Align.LEFT);
            m.toggle(PREVIEW_X + PREVIEW_W - 26f - 30f, rowY + 8f, 30f, 16f, m.anim("cos.cloth", cosmetics().isClothCape()));
        }
    }

    static void drawModel(Cosmetic cosmetic, float centerX, float centerY, float size, float yaw) {
        float k = size / cosmetic.previewSize();
        boolean depth = GlStateManager.isDepthEnabled();
        GlStateManager.pushMatrix();
        GlStateManager.translate(centerX, centerY, 300f);
        GlStateManager.scale(k, k, k);
        GlStateManager.rotate(-18f, 1f, 0f, 0f);
        GlStateManager.rotate(yaw, 0f, 1f, 0f);
        GlStateManager.translate(0f, -cosmetic.previewCenterY(), 0f);
        GlStateManager.enableDepth();
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
        Shapes.begin(1f);
        cosmetic.render(Minecraft.getSystemTime() / 50f);
        Shapes.end();
        if (!depth) {
            GlStateManager.disableDepth();
        }
        GlStateManager.popMatrix();
    }

    private static ImageTexture thumbnail(Cape cape, boolean force) {
        if (!THUMBNAILS.containsKey(cape.getId()) || force && THUMBNAILS.get(cape.getId()) == null) {
            THUMBNAILS.put(cape.getId(), ImageTexture.thumbnail(cape.getTexture(), 1f / 64f, 1f / 32f, 10f / 64f, 16f / 32f, 160, 256));
        }
        return THUMBNAILS.get(cape.getId());
    }

    @Override
    void click(int mouseX, int mouseY) {
        int railIndex = m.railAt(RAIL.length, mouseX, mouseY);
        if (railIndex >= 0) {
            if (railIndex != rail) {
                m.click();
                rail = railIndex;
                scroll.reset();
                yaw = railIndex == 0 || railIndex == 2 ? 160f : 20f;
            }
            return;
        }
        float top = ModernMenu.BODY_TOP, bottom = ModernMenu.BODY_BOTTOM;
        Cosmetic.Type type = type();
        float cx = PREVIEW_X + PREVIEW_W / 2f;
        boolean wearing = type == null ? cosmetics().getEquippedCape() != null : cosmetics().getEquipped(type) != null;
        if (wearing && m.over(mouseX, mouseY, cx - 56f, top + 318f, 112f, 26f)) {
            if (type == null) {
                cosmetics().equip(null);
            } else {
                cosmetics().unequip(type);
            }
            m.click();
            return;
        }
        if (type == null && m.over(mouseX, mouseY, PREVIEW_X + 14f, bottom - 42f, PREVIEW_W - 28f, 32f)) {
            cosmetics().setClothCape(!cosmetics().isClothCape());
            m.click();
            return;
        }
        if (m.over(mouseX, mouseY, PREVIEW_X, top + 30f, PREVIEW_W, 260f)) {
            rotating = true;
            lastDragX = mouseX;
            return;
        }
        if (!m.over(mouseX, mouseY, GRID_X, top, GRID_W, bottom - top)) {
            return;
        }
        int count = count();
        for (int i = 0; i < count; i++) {
            if (!m.over(mouseX, mouseY, cardX(i), cardY(i), CARD_W, CARD_H)) {
                continue;
            }
            m.click();
            if (type == null) {
                Cape cape = cosmetics().getCapes().get(i);
                cosmetics().equip(cosmetics().getEquippedCape() == cape ? null : cape);
                yaw = 160f;
            } else {
                cosmetics().toggle(cosmetics().getCosmetics(type).get(i));
                yaw = type == Cosmetic.Type.WINGS ? 160f : 20f;
            }
            return;
        }
    }

    @Override
    void drag(int mouseX, int mouseY) {
        if (rotating) {
            yaw += (mouseX - lastDragX) * 2.5f;
            lastDragX = mouseX;
        }
    }

    @Override
    void release() {
        rotating = false;
    }

    @Override
    void wheel(int mouseX, int mouseY, int direction) {
        if (m.over(mouseX, mouseY, GRID_X, ModernMenu.BODY_TOP, GRID_W, ModernMenu.BODY_BOTTOM - ModernMenu.BODY_TOP)) {
            scroll.by(direction * 60f);
        }
    }
}
