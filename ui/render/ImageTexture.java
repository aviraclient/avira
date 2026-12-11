package avira.ui.render;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.util.ResourceLocation;

public final class ImageTexture {

    private final BufferedImage source;
    private int textureId = -1;
    private int textureWidth;
    private int textureHeight;

    private ImageTexture(BufferedImage source) {
        this.source = source;
    }

    public static ImageTexture load(ResourceLocation location) {
        try {
            InputStream in = Minecraft.getMinecraft().getResourceManager().getResource(location).getInputStream();
            BufferedImage image = TextureUtil.readBufferedImage(in);
            return image == null ? null : new ImageTexture(image);
        } catch (IOException e) {
            return null;
        }
    }

    public static ImageTexture thumbnail(ResourceLocation location, float fx, float fy, float fw, float fh, int maxWidth, int maxHeight) {
        ImageTexture full = load(location);
        if (full == null) {
            return null;
        }
        BufferedImage source = full.source;
        int x = Math.round(fx * source.getWidth());
        int y = Math.round(fy * source.getHeight());
        int w = Math.max(1, Math.round(fw * source.getWidth()));
        int h = Math.max(1, Math.round(fh * source.getHeight()));
        BufferedImage part = source.getSubimage(x, y, Math.min(w, source.getWidth() - x), Math.min(h, source.getHeight() - y));
        float fit = Math.min(1f, Math.min(maxWidth / (float) part.getWidth(), maxHeight / (float) part.getHeight()));
        int targetWidth = Math.max(1, Math.round(part.getWidth() * fit));
        int targetHeight = Math.max(1, Math.round(part.getHeight() * fit));
        BufferedImage small = fit < 1f ? shrink(part, targetWidth, targetHeight) : part;
        BufferedImage copy = new BufferedImage(small.getWidth(), small.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copy.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.drawImage(small, 0, 0, null);
        g.dispose();
        return new ImageTexture(copy);
    }

    public ImageTexture crop(int x, int y, int width, int height) {
        if (x < 0 || y < 0 || x + width > source.getWidth() || y + height > source.getHeight()) {
            return null;
        }
        return new ImageTexture(source.getSubimage(x, y, width, height));
    }

    public int getWidth() {
        return source.getWidth();
    }

    public int getHeight() {
        return source.getHeight();
    }

    public void draw(float x, float y, float width, float height, int color) {
        int scale = RenderUtil.scaleFactor();
        int pixelWidth = Math.max(1, Math.round(width * scale));
        int pixelHeight = Math.max(1, Math.round(height * scale));
        if (textureId == -1 || pixelWidth != textureWidth || pixelHeight != textureHeight) {
            upload(pixelWidth, pixelHeight);
        }
        float snappedX = Math.round(x * scale) / (float) scale;
        float snappedY = Math.round(y * scale) / (float) scale;
        RenderUtil.texture(textureId, snappedX, snappedY, pixelWidth / (float) scale, pixelHeight / (float) scale, color);
    }

    private void upload(int pixelWidth, int pixelHeight) {
        if (textureId != -1) {
            TextureUtil.deleteTexture(textureId);
        }
        boolean shrinking = pixelWidth < source.getWidth() || pixelHeight < source.getHeight();
        BufferedImage image = shrinking ? shrink(source, pixelWidth, pixelHeight) : source;
        textureId = TextureUtil.glGenTextures();
        TextureUtil.uploadTextureImageAllocate(textureId, image, true, true);
        textureWidth = pixelWidth;
        textureHeight = pixelHeight;
    }

    private static BufferedImage shrink(BufferedImage image, int targetWidth, int targetHeight) {
        BufferedImage current = image;
        int width = image.getWidth();
        int height = image.getHeight();
        do {
            width = Math.max(targetWidth, width / 2);
            height = Math.max(targetHeight, height / 2);
            BufferedImage next = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g = next.createGraphics();
            g.setComposite(AlphaComposite.Src);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(current, 0, 0, width, height, null);
            g.dispose();
            current = next;
        } while (width != targetWidth || height != targetHeight);
        return current;
    }
}
