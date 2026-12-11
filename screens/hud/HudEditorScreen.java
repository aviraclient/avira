package avira.screens.hud;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.input.Mouse;

import avira.AviraClient;
import avira.modules.HudModule;
import avira.screens.menu.ClientMenuScreen;
import avira.ui.AviraScreen;
import avira.ui.Theme;
import avira.ui.Widgets;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts.Face;
import avira.ui.render.ImageTexture;
import avira.ui.render.Icons;
import avira.ui.render.RenderUtil;

public class HudEditorScreen extends AviraScreen {

    private static final float SNAP = 4f;

    private HudModule dragging;
    private float dragOffsetX, dragOffsetY;
    private boolean snappedX, snappedY;
    private float guideX, guideY;
    private float cosmeticsHover, modulesHover;

    @Override
    public void initGui() {
        super.initGui();
        Icons.load();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        float delta = frameDelta();
        float fade = appear(0f, 250f);
        RenderUtil.setOpacity(fade);
        RenderUtil.rect(0, 0, width, height, 0x8C07040C);
        RenderUtil.glow(width / 2f, height / 2f, 260f * u, 0x8C07040C);

        HudModule hovered = moduleAt(mouseX, mouseY);
        for (HudModule module : modules()) {
            module.draw(width, height, true);
            float x = module.getScreenX(width);
            float y = module.getScreenY(height);
            float w = module.getWidth() * module.getRenderScale();
            float h = module.getHeight() * module.getRenderScale();
            boolean active = module == dragging || (dragging == null && module == hovered);
            float pad = 2f;
            RenderUtil.roundedOutline(x - pad, y - pad, w + pad * 2f, h + pad * 2f, 4f, px(),
                    active ? Theme.ACCENT : 0x40FFFFFF);
            if (active) {
                String label = module.getName() + "  " + Math.round(module.getScale() * 100f) + "%";
                float labelY = y - pad - 7f * u > 2f ? y - pad - 6f * u : y + h + pad + 6f * u;
                font(Face.SEMIBOLD, 6.5f).draw(label, x, labelY, Theme.ACCENT_SOFT, 0.03f, Align.LEFT);
            }
        }

        if (dragging != null) {
            if (snappedX) {
                RenderUtil.rect(guideX - px() / 2f, 0, guideX + px() / 2f, height, Theme.accent(0x99));
            }
            if (snappedY) {
                RenderUtil.rect(0, guideY - px() / 2f, width, guideY + px() / 2f, Theme.accent(0x99));
            }
        }

        cosmeticsHover = Widgets.approach(cosmeticsHover, overTile(mouseX, mouseY, -1) ? 1f : 0f, delta, 12f);
        modulesHover = Widgets.approach(modulesHover, overTile(mouseX, mouseY, 1) ? 1f : 0f, delta, 12f);
        float tilesIn = appear(80f, 400f);
        RenderUtil.setOpacity(tilesIn);
        float drop = (1f - tilesIn) * 8f * u;
        drawTile(-1, Icons.COSMETICS_LARGE, "Cosmetics", cosmeticsHover, drop);
        drawTile(1, Icons.MODULES_LARGE, "Modules", modulesHover, drop);
        float lineX = cx(480f);
        RenderUtil.gradientV(lineX - px() / 2f, cy(236f) + drop, lineX + px() / 2f, cy(270f) + drop, 0x00FFFFFF, 0x40FFFFFF);
        RenderUtil.gradientV(lineX - px() / 2f, cy(270f) + drop, lineX + px() / 2f, cy(304f) + drop, 0x40FFFFFF, 0x00FFFFFF);

        RenderUtil.setOpacity(fade);
        font(Face.REGULAR, 7f).draw("Drag elements to move     |     Scroll to resize     |     ESC to close",
                width / 2f, height - 14f * u, Theme.MUTED, 0.04f, Align.CENTER);
        RenderUtil.setOpacity(1f);
    }

    private void drawTile(int side, ImageTexture icon, String label, float hover, float drop) {
        float size = 74f * u;
        float x = tileX(side);
        float y = cy(270f) - size / 2f - hover * 3f * u + drop;
        if (hover > 0.01f) {
            RenderUtil.glow(x + size / 2f, y + size / 2f, size * 1.1f, RenderUtil.withAlpha(Theme.ACCENT, 0.3f * hover));
        }
        Widgets.glass(x, y, size, size, 12f * u, 1f);
        RenderUtil.roundedOutline(x, y, size, size, 12f * u, RenderUtil.snap(0.6f * u + 0.4f * u * hover),
                RenderUtil.lerpColor(0x33FFFFFF, Theme.ACCENT, hover));
        Icons.draw(icon, x + size / 2f, y + size * 0.42f, 30f * u, RenderUtil.lerpColor(Theme.ACCENT_SOFT, Theme.WHITE, hover));
        font(Face.SEMIBOLD, 8.5f).draw(label, x + size / 2f, y + size * 0.78f, Theme.WHITE, 0.04f, Align.CENTER);
    }

    private float tileX(int side) {
        float size = 74f * u;
        return side < 0 ? cx(480f) - 14f * u - size : cx(480f) + 14f * u;
    }

    private boolean overTile(int mouseX, int mouseY, int side) {
        float size = 74f * u;
        return dragging == null && Widgets.inside(mouseX, mouseY, tileX(side), cy(270f) - size / 2f, size, size);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton != 0) {
            return;
        }
        if (overTile(mouseX, mouseY, -1)) {
            mc.displayGuiScreen(new ClientMenuScreen(this, ClientMenuScreen.Page.COSMETICS));
            return;
        }
        if (overTile(mouseX, mouseY, 1)) {
            mc.displayGuiScreen(new ClientMenuScreen(this, ClientMenuScreen.Page.MODULES));
            return;
        }
        HudModule module = moduleAt(mouseX, mouseY);
        if (module != null) {
            dragging = module;
            dragOffsetX = mouseX - module.getScreenX(width);
            dragOffsetY = mouseY - module.getScreenY(height);
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (dragging == null) {
            return;
        }
        float w = dragging.getWidth() * dragging.getRenderScale();
        float h = dragging.getHeight() * dragging.getRenderScale();
        float x = Math.max(0f, Math.min(mouseX - dragOffsetX, width - w));
        float y = Math.max(0f, Math.min(mouseY - dragOffsetY, height - h));

        snappedX = false;
        snappedY = false;
        float[] xs = { 0f, width / 2f - w / 2f, width - w };
        float[] xGuides = { 0f, width / 2f, width };
        for (int i = 0; i < 3; i++) {
            if (Math.abs(x - xs[i]) < SNAP) {
                x = xs[i];
                snappedX = true;
                guideX = xGuides[i];
            }
        }
        float[] ys = { 0f, height / 2f - h / 2f, height - h };
        float[] yGuides = { 0f, height / 2f, height };
        for (int i = 0; i < 3; i++) {
            if (Math.abs(y - ys[i]) < SNAP) {
                y = ys[i];
                snappedY = true;
                guideY = yGuides[i];
            }
        }
        dragging.setScreenPosition(x, y, width, height);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        dragging = null;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) {
            return;
        }
        int mouseX = Mouse.getEventX() * width / mc.displayWidth;
        int mouseY = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        HudModule module = dragging != null ? dragging : moduleAt(mouseX, mouseY);
        if (module != null) {
            float centerX = module.getScreenX(width) + module.getWidth() * module.getRenderScale() / 2f;
            float centerY = module.getScreenY(height) + module.getHeight() * module.getRenderScale() / 2f;
            module.setScale(Math.round((module.getScale() + (wheel > 0 ? 0.1f : -0.1f)) * 10f) / 10f);
            module.setScreenPosition(centerX - module.getWidth() * module.getRenderScale() / 2f, centerY - module.getHeight() * module.getRenderScale() / 2f,
                    width, height);
        }
    }

    @Override
    public void onGuiClosed() {
        AviraClient.getInstance.getModuleManager.save();
    }

    private HudModule moduleAt(int mouseX, int mouseY) {
        List<HudModule> modules = modules();
        for (int i = modules.size() - 1; i >= 0; i--) {
            HudModule module = modules.get(i);
            if (Widgets.inside(mouseX, mouseY, module.getScreenX(width), module.getScreenY(height),
                    module.getWidth() * module.getRenderScale(), module.getHeight() * module.getRenderScale())) {
                return module;
            }
        }
        return null;
    }

    private static List<HudModule> modules() {
        List<HudModule> enabled = new ArrayList<HudModule>();
        for (HudModule module : AviraClient.getInstance.getModuleManager.getHudModules()) {
            if (module.isEnabled()) {
                enabled.add(module);
            }
        }
        return enabled;
    }
}
