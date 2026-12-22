package com.lingotrack.ui.component;

import com.lingotrack.service.PictureScaler;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javax.imageio.ImageIO;

/** JavaFX cannot open WebP, so ImageIO with a WebP plugin decodes the file. Works on any thread. */
public final class PictureDecoder {

    private PictureDecoder() {
    }

    /** @param width of the result in pixels, not more than the picture has */
    public static Image decode(byte[] content, int width) {
        return toImage(PictureScaler.reduce(read(content), width, BufferedImage.TYPE_INT_ARGB));
    }

    private static BufferedImage read(byte[] content) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(content));
            if (image == null) {
                throw new IllegalStateException("No decoder for this picture");
            }
            return image;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot decode a picture", e);
        }
    }

    private static Image toImage(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int[] pixels = image.getRGB(0, 0, width, height, null, 0, width);
        WritableImage result = new WritableImage(width, height);
        result.getPixelWriter().setPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
        return result;
    }
}
