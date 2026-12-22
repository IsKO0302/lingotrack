package com.lingotrack.ui.component;

import javafx.animation.Animation;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * A thin line that shows that the program is working. It never pretends to know how much is done: a short bright part
 * runs along it. With reduced motion the whole line is filled and stands still.
 */
public final class LoadingBar extends Region {

    private static final double WIDTH = 240;
    private static final double HEIGHT = 4;
    private static final double PART = 88;
    private static final Duration ONE_RUN = Duration.millis(1500);

    private final Region track = Ui.styled(new Region(), "loading-track");
    private final Region part = Ui.styled(new Region(), "loading-part");
    private Animation running;

    public LoadingBar() {
        getStyleClass().add("loading-bar");
        getChildren().setAll(track, part);
        Rectangle clip = new Rectangle(WIDTH, HEIGHT);
        clip.setArcWidth(HEIGHT);
        clip.setArcHeight(HEIGHT);
        setClip(clip);
        setMinSize(WIDTH, HEIGHT);
        setPrefSize(WIDTH, HEIGHT);
        setMaxSize(WIDTH, HEIGHT);
    }

    public void start() {
        stop();
        running = Motion.sweep(part.translateXProperty(), -PART, WIDTH, ONE_RUN).orElse(null);
        part.setTranslateX(running == null ? 0 : -PART);
        requestLayout();
    }

    public void stop() {
        if (running != null) {
            running.stop();
            running = null;
        }
    }

    public boolean isMoving() {
        return running != null;
    }

    @Override
    protected void layoutChildren() {
        track.resizeRelocate(0, 0, WIDTH, HEIGHT);
        part.resizeRelocate(0, 0, running == null ? WIDTH : PART, HEIGHT);
    }
}
