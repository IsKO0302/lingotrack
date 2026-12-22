package com.lingotrack.ui;

import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Motion;
import com.lingotrack.ui.component.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/** The layer above the pages: one dialog at a time and short messages. */
final class Overlay {

    private static final Duration MESSAGE_TIME = Duration.seconds(2.6);
    private static final double MESSAGE_ICON = 20;

    private final StackPane root;
    private StackPane dialog;
    private Node message;
    private Node focusBefore;

    Overlay(StackPane root) {
        this.root = root;
    }

    void showDialog(Node content) {
        closeDialog();
        focusBefore = root.getScene().getFocusOwner();
        StackPane card = new StackPane(content);
        card.getStyleClass().add("dialog-card");
        card.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        dialog = new StackPane(card);
        dialog.getStyleClass().add("dim");
        dialog.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                closeDialog();
                event.consume();
            }
        });
        pageBelow().setDisable(true);
        root.getChildren().add(dialog);
        Motion.open(dialog, card);
        focusFirst(content);
    }

    void closeDialog() {
        if (dialog == null) {
            return;
        }
        // the dialog itself is gone at once, only its photo fades away
        Motion.dissolve(root, Color.TRANSPARENT, () -> root.getChildren().remove(dialog));
        dialog = null;
        pageBelow().setDisable(false);
        if (focusBefore != null) {
            focusBefore.requestFocus();
        }
    }

    void notify(String text) {
        if (message != null) {
            Motion.stop(message);
            root.getChildren().remove(message);
        }
        HBox toast = Ui.row(10, Icon.CHECK_CIRCLE_FILL.view(MESSAGE_ICON), Ui.label(text));
        toast.getStyleClass().add("toast");
        toast.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        toast.setMouseTransparent(true);
        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 32, 0));
        message = toast;
        root.getChildren().add(toast);
        Motion.showFor(toast, MESSAGE_TIME, () -> root.getChildren().remove(toast));
    }

    /** While a dialog is open, the keyboard must not reach the page under it. */
    private Node pageBelow() {
        return root.getChildren().getFirst();
    }

    private static void focusFirst(Node content) {
        content.lookupAll(".text-field").stream()
                .filter(node -> node.isFocusTraversable() && node.isVisible())
                .findFirst()
                .orElseGet(() -> content.lookup(".button"))
                .requestFocus();
    }
}
