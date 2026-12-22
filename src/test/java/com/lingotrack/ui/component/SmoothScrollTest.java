package com.lingotrack.ui.component;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The smooth wheel in a real JavaFX window: what a person sees after clicks of the wheel. */
class SmoothScrollTest {

    private static final double VIEWPORT = 400;
    private static final double PAGE = 3000;
    private static final long GLIDE_ENDS = 700;
    private static final double CLICK = ScrollGlide.NOTCH;
    private static final Offset<Double> PIXEL = Offset.offset(1.0);

    private Stage stage;
    private ScrollPane page;
    private Region content;
    private VBox column;
    private final AtomicInteger passedOn = new AtomicInteger();

    @BeforeAll
    static void startJavaFx() throws Exception {
        CompletableFuture<Void> started = new CompletableFuture<>();
        try {
            Platform.startup(() -> started.complete(null));
        } catch (IllegalStateException alreadyStarted) {
            started.complete(null);
        }
        Platform.setImplicitExit(false);
        started.get(20, TimeUnit.SECONDS);
    }

    @BeforeEach
    void openWindow() {
        onScreen(() -> {
            content = tall(PAGE);
            column = new VBox(content);
            page = Ui.scroll(column);
            StackPane root = new StackPane(page);
            // an event that the page leaves alone goes on to its parent, like to an outer page
            root.addEventHandler(ScrollEvent.SCROLL, event -> passedOn.incrementAndGet());
            stage = new Stage();
            stage.setX(-10_000);
            stage.setScene(new Scene(root, 300, VIEWPORT));
            stage.show();
            return null;
        });
        rest(100);
    }

    @AfterEach
    void closeWindow() {
        onScreen(() -> {
            Motion.reduce(false);
            stage.close();
            return null;
        });
    }

    @Test
    void oneClickGlidesALittleDownAndStops() {
        wheel(content, -CLICK);
        double early = onScreen(() -> place(page));
        rest(GLIDE_ENDS);

        assertThat(early).isLessThan(ScrollGlide.STEP);
        assertThat(onScreen(() -> place(page))).isCloseTo(ScrollGlide.STEP, PIXEL);
        assertThat(onScreen(() -> SmoothScroll.of(page).isGliding())).isFalse();
    }

    @Test
    void manyQuickClicksGoFartherThanTheSameClicksOneByOne() {
        for (int click = 0; click < 5; click++) {
            wheel(content, -CLICK);
            rest(25);
        }
        rest(GLIDE_ENDS);

        assertThat(onScreen(() -> place(page))).isGreaterThan(5 * ScrollGlide.STEP);
    }

    @Test
    void slowClicksMoveTheSameWayEachTime() {
        wheel(content, -CLICK);
        rest(GLIDE_ENDS);
        wheel(content, -CLICK);
        rest(GLIDE_ENDS);

        assertThat(onScreen(() -> place(page))).isCloseTo(2 * ScrollGlide.STEP, PIXEL);
    }

    @Test
    void clickUpWhileGlidingDownTurnsBackAtOnce() {
        onScreen(() -> setPlace(page, 1000));
        wheel(content, -3 * CLICK);
        rest(60);
        double turn = onScreen(() -> place(page));

        wheel(content, CLICK);
        rest(GLIDE_ENDS);

        assertThat(turn).isGreaterThan(1000);
        assertThat(onScreen(() -> place(page))).isLessThan(turn);
    }

    @Test
    void atTheTopAClickUpIsLeftToTheParent() {
        wheel(content, CLICK);
        rest(GLIDE_ENDS);

        assertThat(onScreen(() -> place(page))).isZero();
        assertThat(passedOn).hasValue(1);
    }

    @Test
    void theBottomIsReachedButNotPassed() {
        for (int click = 0; click < 60; click++) {
            wheel(content, -3 * CLICK);
            rest(10);
        }
        rest(GLIDE_ENDS * 2);

        double bottom = onScreen(() -> hidden(page));
        assertThat(onScreen(() -> place(page))).isCloseTo(bottom, PIXEL);
        passedOn.set(0);
        wheel(content, -CLICK);
        assertThat(passedOn).hasValue(1);
    }

    @Test
    void anInnerAreaScrollsFirstAndThePageAfterItsEnd() {
        Region inside = onScreen(() -> tall(600));
        ScrollPane inner = onScreen(() -> {
            ScrollPane small = Ui.scroll(inside);
            small.setPrefViewportHeight(150);
            small.setMaxHeight(150);
            column.getChildren().addFirst(small);
            return small;
        });
        rest(100);

        wheel(inside, -CLICK);
        rest(GLIDE_ENDS);
        assertThat(onScreen(() -> place(inner))).isCloseTo(ScrollGlide.STEP, PIXEL);
        assertThat(onScreen(() -> place(page))).isZero();

        onScreen(() -> setPlace(inner, 1_000));
        wheel(inside, -CLICK);
        rest(GLIDE_ENDS);
        assertThat(onScreen(() -> place(page))).isCloseTo(ScrollGlide.STEP, PIXEL);
    }

    @Test
    void reducedMotionMovesAtOnceTheSameDistance() {
        onScreen(() -> {
            Motion.reduce(true);
            return null;
        });

        wheel(content, -CLICK);

        assertThat(onScreen(() -> place(page))).isCloseTo(ScrollGlide.STEP, PIXEL);
        assertThat(onScreen(() -> SmoothScroll.of(page).isGliding())).isFalse();
    }

    @Test
    void theFineStepsOfATouchpadMoveExactlyAsFarAtOnce() {
        wheel(content, -3.5);
        wheel(content, -6.25);

        assertThat(onScreen(() -> place(page))).isCloseTo(9.75, Offset.offset(0.01));
        assertThat(onScreen(() -> SmoothScroll.of(page).isGliding())).isFalse();
    }

    @Test
    void draggingTheBarOrAKeyStopsTheGlide() {
        wheel(content, -3 * CLICK);
        rest(40);

        // the bar and the keys change the value of the page themselves
        onScreen(() -> setPlace(page, 2000));
        rest(GLIDE_ENDS);

        assertThat(onScreen(() -> place(page))).isCloseTo(2000, PIXEL);
        assertThat(onScreen(() -> SmoothScroll.of(page).isGliding())).isFalse();
    }

    @Test
    void aPageTakenAwayDuringTheGlideStopsItsGlide() {
        wheel(content, -3 * CLICK);
        rest(30);

        onScreen(() -> {
            ((StackPane) page.getParent()).getChildren().clear();
            return null;
        });
        rest(100);

        assertThat(onScreen(() -> SmoothScroll.of(page).isGliding())).isFalse();
    }

    @Test
    void aShorterPageDuringTheGlideKeepsThePlaceInsideIt() {
        wheel(content, -3 * CLICK);
        rest(30);

        onScreen(() -> {
            content.setPrefHeight(VIEWPORT + 100);
            content.setMinHeight(VIEWPORT + 100);
            return null;
        });
        rest(GLIDE_ENDS);

        double bottom = onScreen(() -> hidden(page));
        assertThat(bottom).isLessThan(110);
        assertThat(onScreen(() -> place(page))).isBetween(0.0, bottom + 0.5);
        assertThat(onScreen(() -> SmoothScroll.of(page).isGliding())).isFalse();
    }

    @Test
    void aSidewaysMovementIsNotTaken() {
        wheel(content, 0);
        onScreen(() -> {
            Event.fireEvent(content, sideways());
            return null;
        });

        assertThat(onScreen(() -> place(page))).isZero();
        assertThat(passedOn).hasValue(2);
    }

    private static Region tall(double height) {
        Region region = new Region();
        region.setMinHeight(height);
        region.setPrefHeight(height);
        return region;
    }

    private void wheel(Node target, double deltaY) {
        onScreen(() -> {
            Event.fireEvent(target, event(0, deltaY));
            return null;
        });
    }

    private static ScrollEvent sideways() {
        return event(-CLICK, 0);
    }

    private static ScrollEvent event(double deltaX, double deltaY) {
        return new ScrollEvent(ScrollEvent.SCROLL, 10, 10, 10, 10, false, false, false, false, false, false,
                deltaX, deltaY, deltaX, deltaY, ScrollEvent.HorizontalTextScrollUnits.NONE, 0,
                ScrollEvent.VerticalTextScrollUnits.LINES, deltaY / CLICK * 3, 0, null);
    }

    /** Pixels hidden above the visible part. */
    private static double place(ScrollPane scroll) {
        return scroll.getVvalue() * hidden(scroll);
    }

    private static Void setPlace(ScrollPane scroll, double pixels) {
        scroll.setVvalue(Math.min(1, pixels / hidden(scroll)));
        return null;
    }

    private static double hidden(ScrollPane scroll) {
        return scroll.getContent().getLayoutBounds().getHeight() - scroll.getViewportBounds().getHeight();
    }

    private static void rest(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private static <T> T onScreen(Callable<T> action) {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(action.call());
            } catch (Exception | AssertionError failure) {
                result.completeExceptionally(failure);
            }
        });
        try {
            return result.get(20, TimeUnit.SECONDS);
        } catch (Exception failure) {
            throw new AssertionError(failure);
        }
    }
}
