package com.lingotrack.ui.component;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.ImageKey;
import com.lingotrack.ui.component.PictureCache.Size;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import org.junit.jupiter.api.Test;

/** Hundreds of pictures are shown, but only some of them stay in memory. */
class PictureCacheTest {

    private static final int SIDE = 10;
    private static final int BYTES = SIDE * SIDE * 4;

    private final PictureCache cache = new PictureCache(3 * BYTES);

    @Test
    void pictureIsFoundByItsKeyAndWidth() {
        Image book = put("book");

        assertThat(cache.find(size("book"))).containsSame(book);
        assertThat(cache.find(new Size(new ImageKey("vocabulary/book"), 99))).isEmpty();
        assertThat(cache.find(size("apple"))).isEmpty();
    }

    @Test
    void longestUnusedPictureIsForgottenFirst() {
        put("one");
        put("two");
        put("three");
        cache.find(size("one"));

        put("four");

        assertThat(cache.find(size("two"))).isEmpty();
        assertThat(cache.find(size("one"))).isPresent();
        assertThat(cache.find(size("three"))).isPresent();
        assertThat(cache.find(size("four"))).isPresent();
    }

    @Test
    void memoryNeverGrowsAboveTheLimit() {
        for (int i = 0; i < 500; i++) {
            put("picture-" + i);
        }

        assertThat(cache.bytes()).isEqualTo(3 * BYTES);
    }

    @Test
    void samePictureIsNotCountedTwice() {
        put("book");
        put("book");

        assertThat(cache.bytes()).isEqualTo(BYTES);
    }

    /** Otherwise a very large picture would be decoded again and again. */
    @Test
    void lastPictureStaysEvenIfItIsLargerThanTheLimit() {
        put("book");
        Size huge = size("huge");

        cache.put(huge, new WritableImage(SIDE * 10, SIDE));

        assertThat(cache.find(huge)).isPresent();
        assertThat(cache.find(size("book"))).isEmpty();
    }

    private Image put(String name) {
        Image image = new WritableImage(SIDE, SIDE);
        cache.put(size(name), image);
        return image;
    }

    private static Size size(String name) {
        return new Size(new ImageKey("vocabulary/" + name), SIDE);
    }
}
