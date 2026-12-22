package com.lingotrack.ui.component;

import com.lingotrack.domain.ImageKey;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import javafx.scene.image.Image;

/**
 * Pictures that were shown recently. The library has hundreds of them, so there is a limit for the memory: the
 * picture that nobody has needed for the longest time is forgotten first. Can be used by several threads.
 */
final class PictureCache {

    private static final int BYTES_PER_PIXEL = 4;

    /** The same picture is kept separately for every width. */
    record Size(ImageKey key, int width) {
    }

    private final long limit;
    /** "true" puts a picture to the end each time it is asked for. */
    private final Map<Size, Image> images = new LinkedHashMap<>(64, 0.75f, true);
    private long bytes;

    PictureCache(long limit) {
        this.limit = limit;
    }

    synchronized Optional<Image> find(Size size) {
        return Optional.ofNullable(images.get(size));
    }

    synchronized void put(Size size, Image image) {
        Image before = images.put(size, image);
        bytes += weight(image) - (before == null ? 0 : weight(before));
        Iterator<Image> oldest = images.values().iterator();
        while (bytes > limit && images.size() > 1) {
            bytes -= weight(oldest.next());
            oldest.remove();
        }
    }

    synchronized long bytes() {
        return bytes;
    }

    private static long weight(Image image) {
        return (long) (image.getWidth() * image.getHeight() * BYTES_PER_PIXEL);
    }
}
