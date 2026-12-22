package com.lingotrack.ui.component;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.animation.Animation;
import javafx.application.Platform;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The rules that every movement follows. */
class MotionTest {

    private static final Offset<Double> TINY = Offset.offset(0.001);
    private static final long OVER = 500;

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

    @AfterEach
    void allowMotionAgain() throws Exception {
        onScreen(() -> Motion.reduce(false));
    }

    @Test
    void everyMovementIsShort() {
        assertThat(List.of(Motion.QUICK, Motion.SHORT, Motion.LONG))
                .allMatch(time -> time.toMillis() >= 120 && time.toMillis() <= 260);
    }

    @Test
    void newMovementStopsTheOneBefore() throws Exception {
        Region node = new Region();
        DoubleProperty value = new SimpleDoubleProperty(0);

        onScreen(() -> Motion.moveTo(node, value, 100));
        Thread.sleep(80);
        onScreen(() -> Motion.moveTo(node, value, 0));
        Thread.sleep(OVER);

        assertThat(value.get()).isCloseTo(0, TINY);
        assertThat(running(node)).isZero();
    }

    @Test
    void cardShowsItsOtherSideOnceAndStandsStraight() throws Exception {
        Region card = new Region();
        AtomicInteger turned = new AtomicInteger();

        onScreen(() -> Motion.flip(card, turned::incrementAndGet));
        Thread.sleep(OVER);

        assertThat(turned).hasValue(1);
        assertThat(card.getScaleX()).isCloseTo(1, TINY);
    }

    @Test
    void withReducedMotionEverythingIsAtItsPlaceAtOnce() throws Exception {
        Region node = new Region();
        StackPane place = shown(new Label("before"));
        AtomicInteger turned = new AtomicInteger();

        onScreen(() -> {
            Motion.reduce(true);
            Motion.appear(node);
            Motion.flip(node, turned::incrementAndGet);
            Motion.dissolve(place, Color.TRANSPARENT, () -> place.getChildren().setAll(new Label("after")));

            assertThat(node.getOpacity()).isEqualTo(1);
            assertThat(node.getTranslateY()).isZero();
            assertThat(node.getScaleX()).isEqualTo(1);
            assertThat(turned).hasValue(1);
            assertThat(place.getChildren()).hasSize(1);
            assertThat(running(node)).isZero();
        });
    }

    @Test
    void oldContentFadesAwayAsAPictureThatCannotBePressed() throws Exception {
        StackPane place = shown(new Label("before"));

        onScreen(() -> {
            Motion.dissolve(place, Color.TRANSPARENT, () -> place.getChildren().setAll(new Label("after")));
            assertThat(place.getChildren()).hasSize(2);
            assertThat(place.getChildren().getLast().isMouseTransparent()).isTrue();
            assertThat(place.getChildren().getLast().isManaged()).isFalse();
        });
        Thread.sleep(OVER);

        onScreen(() -> assertThat(place.getChildren()).singleElement()
                .isInstanceOfSatisfying(Label.class, label -> assertThat(label.getText()).isEqualTo("after")));
    }

    @Test
    void chartsOfAPageThatIsBuiltAgainDoNotFillInOnceMore() throws Exception {
        DoubleProperty value = new SimpleDoubleProperty();

        onScreen(() -> {
            Motion.withoutMotion(() -> {
                Motion.grow(new Region(), value, 0, 70);
                return null;
            });
            assertThat(value.get()).isEqualTo(70);
            Motion.grow(new Region(), value, 0, 70);
            assertThat(value.get()).isZero();
        });
    }

    @Test
    void messageWaitsAndThenGoes() throws Exception {
        Region message = new Region();
        CompletableFuture<Void> gone = new CompletableFuture<>();

        onScreen(() -> Motion.showFor(message, Duration.millis(300), () -> gone.complete(null)));
        Thread.sleep(250);
        assertThat(gone).isNotDone();

        assertThat(gone).succeedsWithin(java.time.Duration.ofSeconds(3));
    }

    @Test
    void buttonAnswersTheMouseAndComesBack() throws Exception {
        Probe button = new Probe();
        onScreen(() -> {
            button.resize(100, 40);
            Reactions.follow(button);
            button.hover(true);
        });
        Thread.sleep(OVER);
        assertThat(button.getScaleX()).isBetween(1.01, 1.04);
        assertThat(button.getStyle()).contains("-tint: rgba(96, 116, 232, 0.080)");

        onScreen(() -> button.press(true));
        Thread.sleep(OVER);
        assertThat(button.getScaleX()).isCloseTo(0.98, TINY);

        // an answered question switches its buttons off while the mouse is still pressed
        onScreen(() -> button.setDisable(true));
        Thread.sleep(OVER);
        assertThat(button.getScaleX()).isCloseTo(1, TINY);
        assertThat(button.getStyle()).contains("-tint: rgba(96, 116, 232, 0.000)");
    }

    @Test
    void cardRisesInsteadOfGrowing() throws Exception {
        Probe card = new Probe();
        card.getStyleClass().add("lift-card");
        onScreen(() -> {
            Reactions.follow(card);
            card.hover(true);
        });
        Thread.sleep(OVER);

        assertThat(card.getTranslateY()).isCloseTo(-3, TINY);
        assertThat(card.getScaleX()).isEqualTo(1);
    }

    /** "0,08" of a Turkish Windows would break the whole style. */
    @Test
    void coloursAreWrittenTheSameWayInEveryCountry() throws Exception {
        Locale before = Locale.getDefault();
        Locale.setDefault(Locale.of("tr", "TR"));
        try {
            buttonAnswersTheMouseAndComesBack();
        } finally {
            Locale.setDefault(before);
        }
    }

    private static StackPane shown(Node content) throws Exception {
        StackPane place = new StackPane(content);
        onScreen(() -> {
            new Scene(place, 200, 100);
            place.resize(200, 100);
        });
        return place;
    }

    private static long running(Node node) {
        return node.getProperties().values().stream().filter(Animation.class::isInstance).count();
    }

    private static void onScreen(Runnable action) throws Exception {
        CompletableFuture<Void> done = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                action.run();
                done.complete(null);
            } catch (Throwable e) {
                done.completeExceptionally(e);
            }
        });
        done.get(20, TimeUnit.SECONDS);
    }

    /** JavaFX lets only the window itself say where the mouse is. */
    private static final class Probe extends Button {

        void hover(boolean now) {
            setHover(now);
        }

        void press(boolean now) {
            setPressed(now);
        }
    }
}
