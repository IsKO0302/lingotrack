package com.lingotrack.ui.component;

import javafx.animation.AnimationTimer;
import javafx.scene.Node;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TreeTableView;
import javafx.scene.control.TreeView;
import javafx.scene.input.ScrollEvent;

/**
 * The wheel of a mouse moves a page smoothly instead of in jumps. Clicks are collected into one target, and one timer
 * per page brings the page there and stops. The timer runs only while the page moves, never in rest.
 *
 * <p>What it leaves alone: an inner area that can still scroll in that direction (the inner area moves first), lists
 * with their own scrolling, sideways movement, the fine steps of a touchpad (they move the page exactly as far at once),
 * the scroll bar and the keys (they stop the glide). With reduced motion a click moves the same distance at once.
 */
public final class SmoothScroll {

    private static final String KEY = "lingotrack.smoothScroll";
    private static final double FIRST_FRAME = 1.0 / 60;
    private static final double EDGE = 0.5;

    private final ScrollPane pane;
    private final ScrollGlide arithmetic = new ScrollGlide();
    private final AnimationTimer timer = new AnimationTimer() {
        @Override
        public void handle(long now) {
            frame(now);
        }
    };
    private double target;
    private long lastFrame;
    private boolean gliding;
    private boolean moving;

    private SmoothScroll(ScrollPane pane) {
        this.pane = pane;
    }

    /** Called once for every area that scrolls, by {@link Ui#scroll}. */
    static void install(ScrollPane pane) {
        SmoothScroll smooth = new SmoothScroll(pane);
        pane.getProperties().put(KEY, smooth);
        // a filter, because the area would otherwise move in jumps before a handler of the pane hears the wheel
        pane.addEventFilter(ScrollEvent.SCROLL, smooth::wheel);
        pane.vvalueProperty().addListener((value, before, now) -> {
            if (!smooth.moving) {
                smooth.stop();
            }
        });
        pane.sceneProperty().addListener((scene, before, now) -> {
            if (now == null) {
                smooth.stop();
            }
        });
    }

    static SmoothScroll of(ScrollPane pane) {
        return (SmoothScroll) pane.getProperties().get(KEY);
    }

    boolean isGliding() {
        return gliding;
    }

    private void wheel(ScrollEvent event) {
        double deltaY = event.getDeltaY();
        if (deltaY == 0 || Math.abs(event.getDeltaX()) > Math.abs(deltaY)) {
            return;
        }
        int direction = deltaY > 0 ? -1 : 1;
        if (!canMove(direction) || innerAreaMoves(event, direction)) {
            return;
        }
        event.consume();
        boolean wheel = ScrollGlide.isWheel(deltaY) && !event.isInertia() && !event.isDirect();
        if (!wheel || Motion.isReduced()) {
            stop();
            double distance = wheel ? Math.abs(deltaY) / ScrollGlide.NOTCH * ScrollGlide.STEP : Math.abs(deltaY);
            show(Math.clamp(shown() + direction * distance, 0, bottom()));
            return;
        }
        target = arithmetic.aim(shown(), gliding ? target : shown(), deltaY, System.nanoTime(), bottom(),
                pane.getViewportBounds().getHeight());
        if (!gliding) {
            gliding = true;
            lastFrame = 0;
            timer.start();
        }
    }

    /** Whether the page has room to go in this direction, counted from where it is already going. */
    boolean canMove(int direction) {
        double bottom = bottom();
        if (bottom <= 0) {
            return false;
        }
        double planned = gliding ? target : shown();
        return direction > 0 ? planned < bottom - EDGE : planned > EDGE;
    }

    /** An area inside this one that can still scroll this way takes the wheel first. */
    private boolean innerAreaMoves(ScrollEvent event, int direction) {
        Node node = event.getTarget() instanceof Node target ? target : null;
        while (node != null && node != pane) {
            if (node instanceof ListView<?> || node instanceof TableView<?> || node instanceof TreeView<?>
                    || node instanceof TreeTableView<?>) {
                return true;
            }
            if (node instanceof ScrollPane inner && canScroll(inner, direction)) {
                return true;
            }
            node = node.getParent();
        }
        return false;
    }

    private static boolean canScroll(ScrollPane inner, int direction) {
        SmoothScroll smooth = of(inner);
        if (smooth != null) {
            return smooth.canMove(direction);
        }
        double range = inner.getVmax() - inner.getVmin();
        boolean hidden = inner.getContent() != null
                && inner.getContent().getLayoutBounds().getHeight() > inner.getViewportBounds().getHeight() + EDGE;
        return hidden && range > 0 && (direction > 0 ? inner.getVvalue() < inner.getVmax() : inner.getVvalue() > inner
                .getVmin());
    }

    private void frame(long now) {
        if (pane.getScene() == null) {
            stop();
            return;
        }
        double seconds = lastFrame == 0 ? FIRST_FRAME : (now - lastFrame) / 1e9;
        lastFrame = now;
        target = Math.clamp(target, 0, Math.max(0, bottom()));
        double next = ScrollGlide.glide(shown(), target, seconds);
        show(next);
        if (next == target) {
            stop();
        }
    }

    private void stop() {
        if (gliding) {
            gliding = false;
            timer.stop();
        }
    }

    /** Pixels hidden above the visible part. */
    private double shown() {
        double range = pane.getVmax() - pane.getVmin();
        return range <= 0 ? 0 : (pane.getVvalue() - pane.getVmin()) / range * bottom();
    }

    private void show(double pixels) {
        double bottom = bottom();
        if (bottom <= 0) {
            return;
        }
        moving = true;
        try {
            pane.setVvalue(pane.getVmin() + pixels / bottom * (pane.getVmax() - pane.getVmin()));
        } finally {
            moving = false;
        }
    }

    /** The lowest place: the part of the content that does not fit. */
    private double bottom() {
        Node content = pane.getContent();
        return content == null ? 0 : content.getLayoutBounds().getHeight() - pane.getViewportBounds().getHeight();
    }
}
