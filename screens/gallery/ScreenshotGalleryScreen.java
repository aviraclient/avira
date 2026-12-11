package avira.screens.gallery;

import java.awt.Desktop;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.sun.jna.platform.FileUtils;

import avira.modules.Toasts;
import avira.ui.AviraScreen;
import avira.ui.Skin;
import avira.ui.Theme;
import avira.ui.font.AviraFont.Align;
import avira.ui.font.Fonts.Face;
import avira.ui.render.RenderUtil;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ChatAllowedCharacters;

public class ScreenshotGalleryScreen extends AviraScreen {

    private static final float WIN_X = 150f, WIN_Y = 70f, WIN_W = 660f, WIN_H = 400f;
    private static final float GRID_X = 166f, GRID_TOP = 118f, GRID_BOTTOM = 456f;
    private static final float CELL_W = 150f, THUMB_H = 84f, CELL_H = 104f, GAP = 9.33f;
    private static final int COLUMNS = 4;
    private static final int THUMB_SIZE = 320;
    private static final int PREVIEW_SIZE = 1280;

    private static final class Shot {
        final File file;
        DynamicTexture thumb;
        boolean requested;

        Shot(File file) {
            this.file = file;
        }
    }

    private static final class Loaded {
        final Shot shot;
        final BufferedImage image;
        final boolean preview;

        Loaded(Shot shot, BufferedImage image, boolean preview) {
            this.shot = shot;
            this.image = image;
            this.preview = preview;
        }
    }

    private final GuiScreen parent;
    private final List<Shot> shots = new ArrayList<Shot>();
    private final Map<String, Float> anims = new HashMap<String, Float>();
    private final ExecutorService loader = Executors.newSingleThreadExecutor();
    private final ConcurrentLinkedQueue<Loaded> ready = new ConcurrentLinkedQueue<Loaded>();
    private final List<Object[]> buttons = new ArrayList<Object[]>();
    private Shot selected;
    private DynamicTexture preview;
    private int previewW, previewH;
    private boolean confirmDelete;
    private String renaming;
    private float scroll, scrollTarget;
    private float delta;

    public ScreenshotGalleryScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        super.initGui();
        if (shots.isEmpty()) {
            refresh();
        }
    }

    private File screenshotsDir() {
        return new File(mc.mcDataDir, "screenshots");
    }

    private void refresh() {
        for (Shot shot : shots) {
            if (shot.thumb != null) {
                shot.thumb.deleteGlTexture();
            }
        }
        shots.clear();
        File[] files = screenshotsDir().listFiles();
        if (files != null) {
            Arrays.sort(files, new Comparator<File>() {
                @Override
                public int compare(File a, File b) {
                    return Long.compare(b.lastModified(), a.lastModified());
                }
            });
            for (File file : files) {
                if (file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".png")) {
                    shots.add(new Shot(file));
                }
            }
        }
    }

    private float X(float ref) {
        return cx(ref);
    }

    private float Y(float ref) {
        return cy(ref);
    }

    private boolean over(int mouseX, int mouseY, float x, float y, float w, float h) {
        return mouseX >= X(x) && mouseX < X(x + w) && mouseY >= Y(y) && mouseY < Y(y + h);
    }

    private float anim(String key, boolean on) {
        Float value = anims.get(key);
        float current = value == null ? 0f : value;
        current += ((on ? 1f : 0f) - current) * Math.min(1f, delta * 14f);
        anims.put(key, current);
        return current;
    }

    private void request(final Shot shot, final boolean full) {
        loader.submit(new Runnable() {
            @Override
            public void run() {
                try {
                    BufferedImage image = ImageIO.read(shot.file);
                    if (image != null) {
                        ready.add(new Loaded(shot, scaled(image, full ? PREVIEW_SIZE : THUMB_SIZE), full));
                    }
                } catch (Exception e) {
                    System.err.println("Avira: couldn't read " + shot.file + ": " + e);
                }
            }
        });
    }

    private static BufferedImage scaled(BufferedImage image, int maxWidth) {
        if (image.getWidth() <= maxWidth) {
            return image;
        }
        int h = Math.max(1, image.getHeight() * maxWidth / image.getWidth());
        BufferedImage out = new BufferedImage(maxWidth, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, maxWidth, h, null);
        g.dispose();
        return out;
    }

    private void uploadReady() {
        Loaded loaded;
        while ((loaded = ready.poll()) != null) {
            DynamicTexture texture = new DynamicTexture(loaded.image);
            if (loaded.preview) {
                if (loaded.shot == selected) {
                    if (preview != null) {
                        preview.deleteGlTexture();
                    }
                    preview = texture;
                    previewW = loaded.image.getWidth();
                    previewH = loaded.image.getHeight();
                } else {
                    texture.deleteGlTexture();
                }
            } else if (shots.contains(loaded.shot)) {
                loaded.shot.thumb = texture;
            } else {
                texture.deleteGlTexture();
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        delta = frameDelta();
        uploadReady();
        float in = appear(0f, 250f);
        RenderUtil.setOpacity(in);
        RenderUtil.rect(0, 0, width, height, RenderUtil.withAlpha(Skin.dim(), 0.6f));
        float x = X(WIN_X), y = Y(WIN_Y), w = WIN_W * u, h = WIN_H * u;
        Skin.window(x, y, w, h, u, px());
        buttons.clear();
        if (selected == null) {
            drawGrid(mouseX, mouseY);
        } else {
            drawDetail(mouseX, mouseY);
        }
        for (Object[] b : buttons) {
            drawButton(b, mouseX, mouseY);
        }
        RenderUtil.setOpacity(1f);
    }

    private void header(String title, String subtitle) {
        font(Face.SEMIBOLD, 13f).draw(title, X(WIN_X + 18f), Y(WIN_Y + 22f), Theme.WHITE, 0f, Align.LEFT);
        font(Face.REGULAR, 7f).draw(subtitle, X(WIN_X + 18f), Y(WIN_Y + 36f), Theme.MUTED, 0f, Align.LEFT);
    }

    private void drawGrid(int mouseX, int mouseY) {
        header("Screenshots", shots.isEmpty() ? "Press F2 in game to take one." : shots.size() + (shots.size() == 1 ? " screenshot" : " screenshots") + ", newest first. Click one to open it.");
        button(WIN_X + WIN_W - 186f, WIN_Y + 16f, 96f, 22f, "Open folder", true, false, 0);
        button(WIN_X + WIN_W - 84f, WIN_Y + 16f, 66f, 22f, "Done", true, true, 1);
        int rows = (shots.size() + COLUMNS - 1) / COLUMNS;
        float content = rows * (CELL_H + GAP) - GAP;
        float maxScroll = Math.max(0f, content - (GRID_BOTTOM - GRID_TOP));
        scrollTarget = Math.max(0f, Math.min(maxScroll, scrollTarget));
        scroll += (scrollTarget - scroll) * Math.min(1f, delta * 14f);
        RenderUtil.scissor(X(GRID_X - 4f), Y(GRID_TOP - 4f), (WIN_W - 24f) * u, (GRID_BOTTOM - GRID_TOP + 8f) * u);
        for (int i = 0; i < shots.size(); i++) {
            Shot shot = shots.get(i);
            float cellX = GRID_X + (i % COLUMNS) * (CELL_W + GAP);
            float cellY = GRID_TOP + (i / COLUMNS) * (CELL_H + GAP) - scroll;
            if (cellY + CELL_H < GRID_TOP - 4f || cellY > GRID_BOTTOM + 4f) {
                continue;
            }
            if (!shot.requested) {
                shot.requested = true;
                request(shot, false);
            }
            float hover = anim("cell." + shot.file.getName(), over(mouseX, mouseY, cellX, cellY, CELL_W, CELL_H) && mouseY < Y(GRID_BOTTOM));
            RenderUtil.roundedRect(X(cellX), Y(cellY), CELL_W * u, THUMB_H * u, 5f * u, 0xFF0C0812);
            if (shot.thumb != null) {
                RenderUtil.texture(shot.thumb.getGlTextureId(), X(cellX), Y(cellY), CELL_W * u, THUMB_H * u, 0xFFFFFFFF);
            } else {
                font(Face.REGULAR, 6.5f).draw("Loading", X(cellX + CELL_W / 2f), Y(cellY + THUMB_H / 2f), Theme.FAINT, 0f, Align.CENTER);
            }
            RenderUtil.roundedOutline(X(cellX), Y(cellY), CELL_W * u, THUMB_H * u, 5f * u, hover > 0.5f ? 1.5f * px() : px(),
                    RenderUtil.lerpColor(Theme.BORDER, Theme.ACCENT, hover));
            String name = shot.file.getName().replaceFirst("(?i)\\.png$", "");
            font(Face.REGULAR, 6.5f).draw(trim(name, CELL_W - 4f), X(cellX + 2f), Y(cellY + THUMB_H + 9f), RenderUtil.lerpColor(Theme.TEXT, Theme.WHITE, hover), 0f, Align.LEFT);
        }
        RenderUtil.endScissor();
    }

    private String trim(String text, float refWidth) {
        float room = refWidth * u;
        if (font(Face.REGULAR, 6.5f).getWidth(text, 0f) <= room) {
            return text;
        }
        while (text.length() > 1 && font(Face.REGULAR, 6.5f).getWidth(text + "...", 0f) > room) {
            text = text.substring(0, text.length() - 1);
        }
        return text + "...";
    }

    private void drawDetail(int mouseX, int mouseY) {
        String name = selected.file.getName();
        header(renaming != null ? "Rename screenshot" : name.replaceFirst("(?i)\\.png$", ""),
                new SimpleDateFormat("MMM d, yyyy  HH:mm", Locale.ENGLISH).format(new Date(selected.file.lastModified())));
        float areaX = GRID_X, areaY = GRID_TOP, areaW = 474f, areaH = GRID_BOTTOM - GRID_TOP;
        RenderUtil.roundedRect(X(areaX), Y(areaY), areaW * u, areaH * u, 6f * u, 0xFF0C0812);
        if (preview != null) {
            float fit = Math.min(areaW / previewW, areaH / previewH);
            float iw = previewW * fit, ih = previewH * fit;
            RenderUtil.texture(preview.getGlTextureId(), X(areaX + (areaW - iw) / 2f), Y(areaY + (areaH - ih) / 2f), iw * u, ih * u, 0xFFFFFFFF);
        } else {
            font(Face.REGULAR, 7f).draw("Loading", X(areaX + areaW / 2f), Y(areaY + areaH / 2f), Theme.FAINT, 0f, Align.CENTER);
        }
        float side = areaX + areaW + 14f, sideW = WIN_X + WIN_W - 16f - side;
        float rowY = GRID_TOP + 4f;
        info("Size", String.format(Locale.ROOT, "%.1f MB", selected.file.length() / 1048576f), side, rowY);
        info("Resolution", preview == null ? "-" : imageSize(), side, rowY + 26f);
        if (renaming != null) {
            RenderUtil.roundedRect(X(side), Y(rowY + 60f), sideW * u, 22f * u, 5f * u, Skin.control());
            RenderUtil.roundedOutline(X(side), Y(rowY + 60f), sideW * u, 22f * u, 5f * u, px(), Theme.ACCENT);
            boolean caret = System.currentTimeMillis() / 500L % 2L == 0L;
            font(Face.REGULAR, 7f).draw(trim(renaming, sideW - 14f) + (caret ? "_" : ""), X(side + 6f), Y(rowY + 71f), Theme.WHITE, 0f, Align.LEFT);
            button(side, rowY + 90f, sideW, 22f, "Save name", !renaming.trim().isEmpty(), true, 10);
            button(side, rowY + 118f, sideW, 22f, "Cancel", true, false, 11);
            return;
        }
        button(side, rowY + 60f, sideW, 22f, "Copy image", preview != null, true, 2);
        button(side, rowY + 88f, sideW, 22f, "Rename", true, false, 3);
        button(side, rowY + 116f, sideW, 22f, confirmDelete ? "Click again to delete" : "Delete", true, false, 4);
        button(side, rowY + 144f, sideW, 22f, "Open folder", true, false, 0);
        button(side, GRID_BOTTOM - 22f, sideW, 22f, "Back", true, false, 5);
    }

    private String imageSize() {
        try {
            ImageInputStream stream = ImageIO.createImageInputStream(selected.file);
            try {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
                if (readers.hasNext()) {
                    ImageReader reader = readers.next();
                    reader.setInput(stream);
                    String size = reader.getWidth(0) + " x " + reader.getHeight(0);
                    reader.dispose();
                    return size;
                }
            } finally {
                stream.close();
            }
        } catch (Exception e) {
            return "-";
        }
        return "-";
    }

    private void info(String label, String value, float refX, float refY) {
        font(Face.SEMIBOLD, 6f).draw(label.toUpperCase(Locale.ROOT), X(refX), Y(refY), Theme.FAINT, 0.14f, Align.LEFT);
        font(Face.REGULAR, 8f).draw(value, X(refX), Y(refY + 11f), Theme.WHITE, 0f, Align.LEFT);
    }

    private void button(float x, float y, float w, float h, String label, boolean enabled, boolean primary, int action) {
        buttons.add(new Object[] { x, y, w, h, label, enabled, primary, action });
    }

    private void drawButton(Object[] b, int mouseX, int mouseY) {
        float x = (Float) b[0], y = (Float) b[1], w = (Float) b[2], h = (Float) b[3];
        String label = (String) b[4];
        boolean enabled = (Boolean) b[5], primary = (Boolean) b[6];
        float hover = anim("btn." + label, enabled && over(mouseX, mouseY, x, y, w, h));
        int fill = !enabled ? 0x14FFFFFF : primary ? RenderUtil.lerpColor(Theme.accent(0xCC), Theme.ACCENT_SOFT, hover)
                : label.startsWith("Click again") ? RenderUtil.lerpColor(0x66FF3B4E, 0xAAFF3B4E, hover)
                : RenderUtil.lerpColor(0x1FFFFFFF, Theme.accent(0x66), hover);
        RenderUtil.roundedRect(X(x), Y(y), w * u, h * u, 5f * u, fill);
        int text = !enabled ? Theme.FAINT : primary ? 0xFF160910 : Theme.WHITE;
        font(Face.SEMIBOLD, 7f).draw(label, X(x + w / 2f), Y(y + h / 2f), text, 0.04f, Align.CENTER);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton != 0) {
            return;
        }
        for (Object[] b : buttons) {
            if ((Boolean) b[5] && over(mouseX, mouseY, (Float) b[0], (Float) b[1], (Float) b[2], (Float) b[3])) {
                run((Integer) b[7]);
                return;
            }
        }
        if (selected == null && mouseY < Y(GRID_BOTTOM) && mouseY > Y(GRID_TOP)) {
            for (int i = 0; i < shots.size(); i++) {
                float cellX = GRID_X + (i % COLUMNS) * (CELL_W + GAP);
                float cellY = GRID_TOP + (i / COLUMNS) * (CELL_H + GAP) - scroll;
                if (over(mouseX, mouseY, cellX, cellY, CELL_W, CELL_H)) {
                    open(shots.get(i));
                    return;
                }
            }
        }
        confirmDelete = false;
    }

    private void open(Shot shot) {
        selected = shot;
        confirmDelete = false;
        renaming = null;
        if (preview != null) {
            preview.deleteGlTexture();
            preview = null;
        }
        request(shot, true);
    }

    private void run(int action) {
        if (action != 4) {
            confirmDelete = false;
        }
        switch (action) {
            case 0:
                openFolder();
                break;
            case 1:
                mc.displayGuiScreen(parent);
                break;
            case 2:
                copy();
                break;
            case 3:
                renaming = selected.file.getName().replaceFirst("(?i)\\.png$", "");
                break;
            case 4:
                if (confirmDelete) {
                    delete();
                } else {
                    confirmDelete = true;
                }
                break;
            case 5:
                closeDetail();
                break;
            case 10:
                rename();
                break;
            case 11:
                renaming = null;
                break;
            default:
                break;
        }
    }

    private void closeDetail() {
        selected = null;
        renaming = null;
        if (preview != null) {
            preview.deleteGlTexture();
            preview = null;
        }
    }

    private void openFolder() {
        File folder = screenshotsDir();
        folder.mkdirs();
        try {
            Desktop.getDesktop().open(folder);
        } catch (Exception e) {
            Toasts.show("COULDN'T OPEN FOLDER", folder.getPath(), Theme.BAD, 3000L);
        }
    }

    private void copy() {
        final File file = selected.file;
        loader.submit(new Runnable() {
            @Override
            public void run() {
                try {
                    final BufferedImage image = ImageIO.read(file);
                    Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new ImageSelection(image), null);
                    Toasts.show("COPIED", "Screenshot copied to your clipboard.", Theme.ACCENT, 2200L);
                } catch (Exception e) {
                    Toasts.show("COULDN'T COPY", e.getMessage() == null ? "Unknown error" : e.getMessage(), Theme.BAD, 3000L);
                }
            }
        });
    }

    private void rename() {
        String clean = renaming.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
        File target = new File(selected.file.getParentFile(), clean + ".png");
        if (clean.isEmpty() || target.equals(selected.file)) {
            renaming = null;
            return;
        }
        if (target.exists()) {
            Toasts.show("NAME TAKEN", "A screenshot called " + clean + " already exists.", Theme.WARN, 2600L);
            return;
        }
        if (selected.file.renameTo(target)) {
            Shot renamed = new Shot(target);
            renamed.thumb = selected.thumb;
            renamed.requested = true;
            shots.set(shots.indexOf(selected), renamed);
            selected = renamed;
            renaming = null;
            Toasts.show("RENAMED", clean, Theme.ACCENT, 1800L);
        } else {
            Toasts.show("COULDN'T RENAME", "The file may be open in another program.", Theme.BAD, 3000L);
        }
    }

    private void delete() {
        File file = selected.file;
        boolean done;
        try {
            FileUtils fileUtils = FileUtils.getInstance();
            if (fileUtils.hasTrash()) {
                fileUtils.moveToTrash(new File[] { file });
                done = !file.exists();
            } else {
                done = file.delete();
            }
        } catch (Throwable e) {
            done = file.delete();
        }
        if (!done) {
            Toasts.show("COULDN'T DELETE", "The file may be open in another program.", Theme.BAD, 3000L);
            confirmDelete = false;
            return;
        }
        Shot gone = selected;
        closeDetail();
        if (gone.thumb != null) {
            gone.thumb.deleteGlTexture();
        }
        shots.remove(gone);
        confirmDelete = false;
        Toasts.show("DELETED", "Moved " + file.getName() + " to the Recycle Bin.", 0xFF9A9AA5, 2200L);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && selected == null) {
            scrollTarget += wheel > 0 ? -60f : 60f;
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (renaming != null) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                renaming = null;
            } else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                rename();
            } else if (keyCode == Keyboard.KEY_BACK) {
                renaming = renaming.isEmpty() ? renaming : renaming.substring(0, renaming.length() - 1);
            } else if (ChatAllowedCharacters.isAllowedCharacter(typedChar) && renaming.length() < 64) {
                renaming += typedChar;
            }
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            if (selected != null) {
                closeDetail();
            } else {
                mc.displayGuiScreen(parent);
            }
        }
    }

    @Override
    public void onGuiClosed() {
        loader.shutdownNow();
        for (Shot shot : shots) {
            if (shot.thumb != null) {
                shot.thumb.deleteGlTexture();
            }
        }
        if (preview != null) {
            preview.deleteGlTexture();
        }
    }

    private static final class ImageSelection implements Transferable {
        private final Image image;

        ImageSelection(Image image) {
            this.image = image;
        }

        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[] { DataFlavor.imageFlavor };
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return DataFlavor.imageFlavor.equals(flavor);
        }

        @Override
        public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
            if (!isDataFlavorSupported(flavor)) {
                throw new UnsupportedFlavorException(flavor);
            }
            return image;
        }
    }
}
