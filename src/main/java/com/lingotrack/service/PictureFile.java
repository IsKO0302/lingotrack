package com.lingotrack.service;

import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.OwnPicture;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/**
 * A file of the user turned into a picture of the application: not larger than needed, without transparency and
 * without hidden information of the camera, such as the place where the photo was taken.
 */
record PictureFile(OwnPicture picture, byte[] content) {

    private static final long MAX_BYTES = 20L * 1024 * 1024;
    private static final long MAX_PIXELS = 50_000_000;
    private static final int MAX_SIDE = 800;
    private static final int KEY_LENGTH = 32;
    private static final Color BACKGROUND = new Color(0xF5, 0xF7, 0xFD);

    static PictureFile read(Path file) {
        try {
            if (Files.size(file) > MAX_BYTES) {
                throw new BusinessRuleException(BusinessError.IMAGE_FILE_TOO_BIG);
            }
            return convert(decode(file));
        } catch (IOException | IllegalArgumentException | IndexOutOfBoundsException e) {
            // decoders also answer a damaged file with the last two
            throw new BusinessRuleException(BusinessError.IMAGE_FILE_INVALID);
        }
    }

    /** The size stands at the beginning of the file, so a gigantic picture is refused before it fills the memory. */
    private static BufferedImage decode(Path file) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(file.toFile())) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new IOException("Not a picture");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                    throw new BusinessRuleException(BusinessError.IMAGE_FILE_TOO_BIG);
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    private static PictureFile convert(BufferedImage original) throws IOException {
        double scale = Math.min(1, (double) MAX_SIDE / Math.max(original.getWidth(), original.getHeight()));
        BufferedImage small = PictureScaler.reduce(withoutTransparency(original),
                Math.max(1, (int) Math.round(original.getWidth() * scale)), BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        if (!ImageIO.write(small, "jpg", output)) {
            throw new IllegalStateException("This Java cannot write JPEG");
        }
        byte[] content = output.toByteArray();
        ImageKey key = new ImageKey(ImageKey.OWN + "/" + checksum(content));
        return new PictureFile(new OwnPicture(key, small.getWidth(), small.getHeight(), content.length), content);
    }

    private static BufferedImage withoutTransparency(BufferedImage original) {
        BufferedImage filled = new BufferedImage(
                original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = filled.createGraphics();
        graphics.drawImage(original, 0, 0, BACKGROUND, null);
        graphics.dispose();
        return filled;
    }

    private static String checksum(byte[] content) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(content);
            return HexFormat.of().formatHex(digest).substring(0, KEY_LENGTH);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java has SHA-256", e);
        }
    }
}
