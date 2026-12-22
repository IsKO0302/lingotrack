package com.lingotrack.ui.component;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Supplier;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.beans.property.DoubleProperty;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.transform.Scale;
import javafx.util.Duration;

/**
 * Every movement of the interface. All of them follow the same rules: they are short, never bounce, never repeat by
 * themselves and never delay the user. A new movement of a node stops the one before it. With reduced motion
 * everything is at its place at once.
 */
public final class Motion {

    /** Something answers the mouse or goes away. */
    static final Duration QUICK = Duration.millis(120);
    /** Something new comes. */
    static final Duration SHORT = Duration.millis(180);
    /** A large part changes or a value grows. */
    static final Duration LONG = Duration.millis(260);

    private static final Interpolator SOFT = Interpolator.SPLINE(0.2, 0, 0, 1);
    private static final double SMALL_STEP = 8;
    private static final Duration NEXT_IN_ORDER = Duration.millis(70);
    private static final double DIALOG_SCALE = 0.96;
    private static final double ALMOST_VISIBLE = 0.35;
    private static final String RUNNING = "lingotrack.motion.";

    /** Where a value has to come. */
    record Step(DoubleProperty value, double target) {
    }

    private static boolean reduced;
    /** While a page is built again after a change of data, its charts must not fill in once more. */
    private static boolean still;

    private Motion() {
    }

    public static void reduce(boolean reducedMotion) {
        reduced = reducedMotion;
    }

    static boolean isReduced() {
        return reduced;
    }

    /** Runs {@code build} so that nothing it creates moves. */
    public static <T> T withoutMotion(Supplier<T> build) {
        boolean before = still;
        still = true;
        try {
            return build.get();
        } finally {
            still = before;
        }
    }

    /** A new part rises a little and becomes visible. */
    public static void appear(Node node) {
        node.setOpacity(0);
        node.setTranslateY(SMALL_STEP);
        play(node, "place", SHORT, null, to(node.opacityProperty(), 1), to(node.translateYProperty(), 0));
    }

    /** The same place shows something else. */
    public static void change(Node node) {
        node.setOpacity(ALMOST_VISIBLE);
        play(node, "place", SHORT, null, to(node.opacityProperty(), 1));
    }

    /** A picture that was not ready when its frame appeared. */
    static void reveal(Node node) {
        node.setOpacity(0);
        play(node, "place", QUICK, null, to(node.opacityProperty(), 1));
    }

    /** A dialog comes closer. Its shadow over the page becomes visible at the same time. */
    public static void open(Node shadow, Node card) {
        shadow.setOpacity(0);
        card.setScaleX(DIALOG_SCALE);
        card.setScaleY(DIALOG_SCALE);
        play(shadow, "place", SHORT, null, to(shadow.opacityProperty(), 1));
        play(card, "size", SHORT, null, to(card.scaleXProperty(), 1), to(card.scaleYProperty(), 1));
    }

    /** A message stays for a while and goes away by itself. */
    public static void showFor(Node node, Duration time, Runnable afterwards) {
        appear(node);
        PauseTransition wait = new PauseTransition(time);
        wait.setOnFinished(event -> play(node, "place", SHORT, afterwards, to(node.opacityProperty(), 0)));
        remember(node, "wait", wait);
        wait.play();
    }

    /** Parts of the first screen come one after another: each next {@code order} waits a little longer. */
    public static void enter(Node node, int order) {
        node.setOpacity(0);
        node.setTranslateY(SMALL_STEP);
        PauseTransition wait = new PauseTransition(NEXT_IN_ORDER.multiply(order));
        wait.setOnFinished(event -> play(node, "place", LONG, null,
                to(node.opacityProperty(), 1), to(node.translateYProperty(), 0)));
        remember(node, "wait", wait);
        if (reduced) {
            node.setOpacity(1);
            node.setTranslateY(0);
            return;
        }
        wait.play();
    }

    /** Something large goes away; {@code afterwards} runs when it cannot be seen any more. */
    public static void fadeAway(Node node, Runnable afterwards) {
        play(node, "place", LONG, afterwards, to(node.opacityProperty(), 0));
    }

    /**
     * The only movements that repeat themselves: they fill the wait while the program starts, because nobody knows
     * how long it takes. Whoever starts them stops them when the wait is over. With reduced motion there are none.
     */
    public static Optional<Animation> drift(Node node, double x, double y, Duration time) {
        if (reduced) {
            return Optional.empty();
        }
        TranslateTransition drift = new TranslateTransition(time, node);
        drift.setByX(x);
        drift.setByY(y);
        drift.setInterpolator(Interpolator.EASE_BOTH);
        return Optional.of(repeated(drift));
    }

    /** A value runs from {@code from} to {@code to} again and again, softly at both ends. */
    public static Optional<Animation> sweep(DoubleProperty value, double from, double to, Duration time) {
        if (reduced) {
            return Optional.empty();
        }
        return Optional.of(repeated(new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(value, from)),
                new KeyFrame(time, new KeyValue(value, to, SOFT)))));
    }

    private static Animation repeated(Animation animation) {
        animation.setCycleCount(Animation.INDEFINITE);
        if (animation instanceof TranslateTransition) {
            animation.setAutoReverse(true);
        }
        animation.play();
        return animation;
    }

    /** Stops everything that moves this node or waits to do it. */
    public static void stop(Node node) {
        node.getProperties().values().stream()
                .filter(Animation.class::isInstance).map(Animation.class::cast)
                .forEach(Animation::stop);
    }

    /** A card turns over: {@code showOtherSide} runs at the moment when its edge is turned to the user. */
    public static void flip(Node card, Runnable showOtherSide) {
        play(card, "size", LONG.divide(2), () -> {
            showOtherSide.run();
            play(card, "size", LONG.divide(2), null, to(card.scaleXProperty(), 1));
        }, to(card.scaleXProperty(), 0));
    }

    /** A value grows to its size: a ring, a column or a progress bar. */
    static void grow(Node owner, DoubleProperty value, double from, double target) {
        if (still) {
            value.set(target);
            return;
        }
        value.set(from);
        moveTo(owner, value, target);
    }

    /** A value goes from where it is now to another one. */
    public static void moveTo(Node owner, DoubleProperty value, double target) {
        play(owner, "value", LONG, null, to(value, target));
    }

    /** A bar fills from the left side. */
    static void fill(Region bar) {
        Scale width = new Scale(1, 1, 0, 0);
        bar.getTransforms().add(width);
        grow(bar, width.xProperty(), 0, 1);
    }

    /**
     * Replaces what {@code place} shows. The old content stays as a photo for a moment and fades away: it cannot be
     * pressed any more, and the new content is there at once.
     *
     * @param background fills the photo, {@link Color#TRANSPARENT} if the background does not change
     */
    public static void dissolve(Pane place, Paint background, Runnable change) {
        if (reduced || place.getScene() == null || place.getWidth() < 1 || place.getHeight() < 1) {
            change.run();
            return;
        }
        ImageView photo = photoOf(place, background);
        change.run();
        place.getChildren().add(photo);
        play(photo, "place", SHORT, () -> place.getChildren().remove(photo), to(photo.opacityProperty(), 0));
    }

    /** As sharp as the screen, also when Windows shows everything enlarged. */
    private static ImageView photoOf(Pane place, Paint background) {
        double sharpness = place.getScene().getWindow() == null ? 1 : place.getScene().getWindow().getOutputScaleX();
        double width = place.getWidth();
        double height = place.getHeight();
        SnapshotParameters settings = new SnapshotParameters();
        settings.setFill(background);
        settings.setTransform(new Scale(sharpness, sharpness));
        // the camera measures from the corner of the parent and not from the corner of the place
        Point2D corner = place.localToParent(0, 0);
        settings.setViewport(new Rectangle2D(corner.getX() * sharpness, corner.getY() * sharpness,
                width * sharpness, height * sharpness));
        WritableImage image = place.snapshot(settings, null);
        ImageView photo = new ImageView(image);
        photo.setFitWidth(width);
        photo.setFitHeight(height);
        photo.setManaged(false);
        photo.setMouseTransparent(true);
        return photo;
    }

    /** Moves the values and then runs {@code afterwards}, which may be null. */
    static void play(Node node, String kind, Duration time, Runnable afterwards, Step... steps) {
        if (reduced) {
            remember(node, kind, null);
            Arrays.stream(steps).forEach(step -> step.value().set(step.target()));
            if (afterwards != null) {
                afterwards.run();
            }
            return;
        }
        Timeline movement = new Timeline(new KeyFrame(time, Arrays.stream(steps)
                .map(step -> new KeyValue(step.value(), step.target(), SOFT)).toArray(KeyValue[]::new)));
        movement.setOnFinished(event -> {
            node.getProperties().remove(RUNNING + kind, movement);
            if (afterwards != null) {
                afterwards.run();
            }
        });
        remember(node, kind, movement);
        movement.play();
    }

    /** One movement of each kind at a time: the one before stops where it is. */
    private static void remember(Node node, String kind, Animation movement) {
        if (node.getProperties().put(RUNNING + kind, movement) instanceof Animation before) {
            before.stop();
        }
    }

    static Step to(DoubleProperty value, double target) {
        return new Step(value, target);
    }
}
