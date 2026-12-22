package com.lingotrack.ui.component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.Properties;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;

/** One set of line icons for the whole interface. The outlines are in "icons.properties". */
public enum Icon {

    ARCHIVE, ARROWS_CLOCKWISE, ARROW_COUNTER_CLOCKWISE, ARROW_RIGHT, BOOKS, BOOK_OPEN, CALENDAR_CHECK, CARDS,
    CARDS_THREE, CARET_LEFT, CARET_RIGHT, CHART_BAR, CHECK_CIRCLE, CHECK_CIRCLE_FILL, CLOCK, DATABASE,
    DOWNLOAD_SIMPLE, EXAM, EYE, FIRE, FIRE_FILL, FLAG, FLOPPY_DISK, GEAR_SIX, GRADUATION_CAP, HOUSE, IMAGE, INFO,
    KEYBOARD, LIGHTBULB, LIST_CHECKS, LOCK_SIMPLE, MAGNIFYING_GLASS, MEDAL, MEDAL_FILL, MOON, PENCIL_SIMPLE, PLAY_FILL,
    PLUS, QUESTION, SHUFFLE, SPARKLE, SQUARES_FOUR, STACK, STAR, STAR_FILL, SUN, SWAP, TAG, TARGET, TEXT_AA,
    TRANSLATE, TRASH, TROPHY, TROPHY_FILL, UPLOAD_SIMPLE, USER, WARNING_CIRCLE, X, X_CIRCLE, X_CIRCLE_FILL;

    private static final String FILE = "/ui/icons.properties";
    /** Every outline is drawn in a square of this size. */
    private static final double DRAWN_SIZE = 256;
    private static final Properties OUTLINES = readOutlines();

    /** A new node every time: a node can stand only in one place of the window. Its colour comes from the styles. */
    public Node view(double size) {
        SVGPath outline = new SVGPath();
        outline.setContent(outline());
        outline.getStyleClass().add("icon");
        outline.getTransforms().add(new Scale(size / DRAWN_SIZE, size / DRAWN_SIZE));
        Pane square = new Pane(outline);
        square.setMinSize(size, size);
        square.setPrefSize(size, size);
        square.setMaxSize(size, size);
        square.setMouseTransparent(true);
        return square;
    }

    String outline() {
        // ROOT, because in Turkish the small letter of "I" is "ı"
        return OUTLINES.getProperty(name().toLowerCase(Locale.ROOT).replace('_', '-'));
    }

    private static Properties readOutlines() {
        Properties outlines = new Properties();
        try (InputStream file = Icon.class.getResourceAsStream(FILE)) {
            outlines.load(file);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + FILE, e);
        }
        return outlines;
    }
}
