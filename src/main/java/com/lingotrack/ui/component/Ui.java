package com.lingotrack.ui.component;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/** Short names for the most common parts, so that the code of a page reads like its description. */
public final class Ui {

    private static final double ICON_IN_BUTTON = 18;
    private static final Duration TOOLTIP_DELAY = Duration.millis(250);

    private Ui() {
    }

    public static Label label(String text, String... styles) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styles);
        return label;
    }

    /** Text that continues on the next line instead of being cut. */
    public static Label paragraph(String text, String... styles) {
        Label label = label(text, styles);
        label.getStyleClass().add("paragraph");
        label.setWrapText(true);
        label.setMinHeight(Region.USE_PREF_SIZE);
        return label;
    }

    public static VBox column(double gap, Node... children) {
        return new VBox(gap, children);
    }

    public static HBox row(double gap, Node... children) {
        HBox row = new HBox(gap, children);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /** Takes all free place between its neighbours. */
    public static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        VBox.setVgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    /** White rounded surface. */
    public static VBox card(double gap, Node... children) {
        VBox card = new VBox(gap, children);
        card.getStyleClass().add("card");
        return card;
    }

    /** A control with its name above it. */
    public static VBox field(String name, Node control) {
        Label label = label(name, "field-label");
        label.setLabelFor(control);
        VBox field = column(6, label, control);
        if (control instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
        }
        return field;
    }

    /** An icon on a soft round surface. */
    public static Node roundIcon(Icon icon, String color, double size) {
        StackPane surface = new StackPane(icon.view(size / 2));
        surface.getStyleClass().addAll("round-icon", color);
        surface.setMinSize(size, size);
        surface.setMaxSize(size, size);
        return surface;
    }

    public static <T extends Node> T grow(T node) {
        HBox.setHgrow(node, Priority.ALWAYS);
        if (node instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
        }
        return node;
    }

    public static <T extends Node> T styled(T node, String... styles) {
        node.getStyleClass().addAll(styles);
        return node;
    }

    public static Button primary(String text, Icon icon, Runnable action) {
        return button(text, icon, action, "primary");
    }

    public static Button secondary(String text, Icon icon, Runnable action) {
        return button(text, icon, action, "secondary");
    }

    public static Button danger(String text, Icon icon, Runnable action) {
        return button(text, icon, action, "danger");
    }

    /** Looks like a link: for actions that are not the main one. */
    public static Button quiet(String text, Icon icon, Runnable action) {
        return button(text, icon, action, "quiet");
    }

    /** Stands in the heading of a card and leads to the page with more. */
    public static Button more(String text, Runnable action) {
        return button(text, Icon.ARROW_RIGHT, action, "more-link");
    }

    /** Only an icon. The name is read by screen readers and shown under the mouse. */
    public static Button iconButton(String name, Icon icon, Runnable action) {
        Button button = button("", icon, action, "icon-button");
        button.setAccessibleText(name);
        hint(button, name);
        return button;
    }

    public static void hint(Node node, String text) {
        Tooltip tooltip = new Tooltip(text);
        tooltip.setShowDelay(TOOLTIP_DELAY);
        Tooltip.install(node, tooltip);
    }

    /** Every area that scrolls in the program comes from here, so every one of them moves smoothly with the wheel. */
    public static ScrollPane scroll(Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        SmoothScroll.install(scroll);
        ShadowCache.install(scroll);
        return scroll;
    }

    private static Button button(String text, Icon icon, Runnable action, String style) {
        Button button = new Button(text);
        button.getStyleClass().add(style);
        if (icon != null) {
            button.setGraphic(icon.view(ICON_IN_BUTTON));
        }
        button.setMinWidth(Region.USE_PREF_SIZE);
        button.setOnAction(event -> action.run());
        return button;
    }
}
