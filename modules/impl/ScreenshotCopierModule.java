package avira.modules.impl;

import java.awt.Image;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

import avira.modules.Module;
import avira.modules.Previews;
import avira.modules.Toasts;
import avira.ui.Theme;
import avira.ui.render.Icons;

public class ScreenshotCopierModule extends Module {

    private long newestSeen;
    private int ticks;

    public ScreenshotCopierModule() {
        super("Screenshot Copier", "Copies every F2 screenshot to your clipboard.", false);
    }

    private File folder() {
        return new File(mc.mcDataDir, "screenshots");
    }

    private File newest() {
        File[] files = folder().listFiles();
        File newest = null;
        if (files != null) {
            for (File file : files) {
                if (file.getName().endsWith(".png") && (newest == null || file.lastModified() > newest.lastModified())) {
                    newest = file;
                }
            }
        }
        return newest;
    }

    @Override
    protected void onEnable() {
        File newest = newest();
        newestSeen = newest == null ? 0L : newest.lastModified();
    }

    @Override
    public void onTick() {
        if (++ticks % 10 != 0) {
            return;
        }
        final File newest = newest();
        if (newest == null || newest.lastModified() <= newestSeen) {
            return;
        }
        newestSeen = newest.lastModified();
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(300L);
                    final BufferedImage image = ImageIO.read(newest);
                    Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new ImageSelection(image), null);
                    Toasts.show("COPIED", "Screenshot copied to your clipboard", Theme.ACCENT, 2500L);
                } catch (Exception e) {
                    Toasts.show("SCREENSHOT", "Could not copy the screenshot", Theme.BAD, 2500L);
                }
            }
        }, "Avira screenshot copier");
        thread.setDaemon(true);
        thread.start();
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

    @Override
    public void renderPreview(float centerX, float centerY, float maxWidth, float maxHeight) {
        Previews.icon(Icons.SCREENSHOT, centerX, centerY, maxHeight, Theme.ACCENT);
    }
}
