package com.lingotrack.ui.component;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;

/**
 * Cards with a soft shadow keep a ready picture of themselves, so a moving page only moves pictures.
 *
 * <p>Why: the scroll pane of JavaFX draws everything it shows again whenever the page moves, and a gaussian shadow is
 * the most expensive thing to draw. With twenty cards a frame took up to 100 ms instead of 16. A picture is drawn once;
 * JavaFX draws it again by itself only when the card itself changes, for example when the mouse lifts it.
 *
 * <p>The shadows come from the style sheets, so the cards are found after a layout of the page: a card that is added
 * later is found after the next layout. Nothing is done while the page only moves.
 */
final class ShadowCache {

    private ShadowCache() {
    }

    /** Called once for every area that scrolls, by {@link Ui#scroll}. */
    static void install(ScrollPane pane) {
        watch(pane.getContent());
        pane.contentProperty().addListener((content, before, now) -> watch(now));
    }

    private static void watch(Node content) {
        if (content instanceof Parent page) {
            page.needsLayoutProperty().addListener((layout, before, needed) -> {
                if (!needed) {
                    keepPictures(page);
                }
            });
        }
    }

    /** Every node with an effect below this one keeps a picture of itself. */
    static void keepPictures(Node node) {
        if (node.getEffect() != null && !node.isCache()) {
            node.setCache(true);
        }
        if (node instanceof Parent parent) {
            parent.getChildrenUnmodifiable().forEach(ShadowCache::keepPictures);
        }
    }
}
