package com.lingotrack.ui;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.util.Duration;

/** Remembers how far a page is scrolled, so that it does not jump to the top when it is built again. */
final class ScrollPlace {

    /** More than a slow computer needs to add the cards. */
    private static final Duration BUILDING = Duration.millis(1500);

    private ScrollPlace() {
    }

    /** Hidden height above the window, 0 if the page does not scroll. */
    static double of(Node page) {
        return page instanceof ScrollPane scroll ? scroll.getVvalue() * hiddenHeight(scroll) : 0;
    }

    /** Cards are added to a page a moment later, so the place is set again each time the page grows. */
    static void restore(Node page, double top) {
        if (top <= 0 || !(page instanceof ScrollPane scroll)) {
            return;
        }
        // later, because a growing ScrollPane first moves its scroll bar by itself
        ChangeListener<Bounds> grown = (bounds, before, now) -> Platform.runLater(() -> {
            double hidden = hiddenHeight(scroll);
            scroll.setVvalue(hidden <= 0 ? 0 : Math.min(1, top / hidden));
        });
        scroll.getContent().layoutBoundsProperty().addListener(grown);
        scroll.viewportBoundsProperty().addListener(grown);
        PauseTransition built = new PauseTransition(BUILDING);
        built.setOnFinished(event -> {
            scroll.getContent().layoutBoundsProperty().removeListener(grown);
            scroll.viewportBoundsProperty().removeListener(grown);
        });
        built.play();
    }

    private static double hiddenHeight(ScrollPane scroll) {
        return scroll.getContent().getLayoutBounds().getHeight() - scroll.getViewportBounds().getHeight();
    }
}
