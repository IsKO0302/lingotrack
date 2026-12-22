package com.lingotrack.ui.component;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Surfaces with a shadow on a scrolling page keep a picture of themselves; other nodes are drawn as before. */
class ShadowCacheTest {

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

    @Test
    void surfaceWithAShadowKeepsAPicture() throws Exception {
        Region card = shadowed();
        Region plain = new Region();

        onScreen(() -> laidOut(Ui.scroll(new VBox(card, plain))));

        assertThat(onScreen(card::isCache)).isTrue();
        assertThat(onScreen(plain::isCache)).isFalse();
    }

    @Test
    void cardAddedLaterKeepsAPictureToo() throws Exception {
        VBox content = new VBox();
        ScrollPane scroll = onScreen(() -> laidOut(Ui.scroll(content)));
        Region later = shadowed();

        onScreen(() -> {
            content.getChildren().add(later);
            return laidOut(scroll);
        });

        assertThat(onScreen(later::isCache)).isTrue();
    }

    @Test
    void newContentOfThePaneIsWatchedToo() throws Exception {
        ScrollPane scroll = onScreen(() -> laidOut(Ui.scroll(new VBox())));
        Region card = shadowed();

        onScreen(() -> {
            scroll.setContent(new VBox(card));
            return laidOut(scroll);
        });

        assertThat(onScreen(card::isCache)).isTrue();
    }

    private static Region shadowed() {
        Region card = new Region();
        card.setPrefSize(200, 120);
        card.setEffect(new DropShadow(26, 0, 8, javafx.scene.paint.Color.GRAY));
        return card;
    }

    private static ScrollPane laidOut(ScrollPane scroll) {
        if (scroll.getScene() == null) {
            new Scene(scroll, 400, 300);
        }
        scroll.applyCss();
        scroll.layout();
        return scroll;
    }

    private static <T> T onScreen(Callable<T> action) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(action.call());
            } catch (Exception e) {
                result.completeExceptionally(e);
            }
        });
        return result.get(20, TimeUnit.SECONDS);
    }
}
