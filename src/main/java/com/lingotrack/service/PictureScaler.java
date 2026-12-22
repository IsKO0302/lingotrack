package com.lingotrack.service;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Makes pictures smaller without rough edges. */
public final class PictureScaler {

    private PictureScaler() {
    }

    /**
     * Halves the picture step by step: one big step would make small pictures rough.
     *
     * @param type of the result, such as {@link BufferedImage#TYPE_INT_ARGB}
     */
    public static BufferedImage reduce(BufferedImage image, int targetWidth, int type) {
        BufferedImage current = image;
        do {
            int width = Math.max(targetWidth, current.getWidth() / 2);
            int height = Math.max(1, (int) Math.round((double) image.getHeight() * width / image.getWidth()));
            BufferedImage smaller = new BufferedImage(width, height, type);
            Graphics2D graphics = smaller.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(current, 0, 0, width, height, null);
            graphics.dispose();
            current = smaller;
        } while (current.getWidth() > targetWidth);
        return current;
    }
}
