package com.lingotrack.ui.component;

import java.util.Locale;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.input.MouseEvent;

/**
 * How everything that can be pressed answers the mouse: a soft tint, a small step towards the user and a step back
 * while it is pressed. It is installed once for the whole window, so a new button needs nothing.
 *
 * <p>The tint and the shadow are colours of the style sheets ("-tint" and "-lift"), here they only get their
 * strength. The shape of a button stays in the sheets.
 */
public final class Reactions {

    /** Cards rise, they are too large to grow. */
    private static final String CARD = "lift-card";
    /** Rows of lists only change their colour: they touch their neighbours. */
    private static final String ROW = "clickable";
    private static final String KNOWN = "lingotrack.reaction";

    private static final double CARD_RISE = -3;
    /** A button grows by the same number of pixels, however wide it is. */
    private static final double GROWTH = 3;
    private static final double LARGEST_GROWTH = 1.04;
    private static final double PRESSED = 0.98;

    private static final double TINT = 0.08;
    private static final double PRESSED_TINT = 0.15;
    private static final double CARD_TINT = 0.03;
    private static final double SHADOW = 0.06;
    private static final double LIFTED_SHADOW = 0.2;

    private Reactions() {
    }

    public static void installIn(Scene scene) {
        scene.addEventFilter(MouseEvent.MOUSE_ENTERED_TARGET, event -> {
            if (event.getTarget() instanceof Node node && answers(node)
                    && node.getProperties().putIfAbsent(KNOWN, true) == null) {
                follow(node);
            }
        });
    }

    private static boolean answers(Node node) {
        return node instanceof ButtonBase || node instanceof ComboBoxBase<?>
                || node.getStyleClass().contains(CARD) || node.getStyleClass().contains(ROW);
    }

    /** Follows the state of the node and not single events: a button that was switched off gets no events any more. */
    static void follow(Node node) {
        DoubleProperty tint = new SimpleDoubleProperty();
        DoubleProperty lift = new SimpleDoubleProperty(SHADOW);
        tint.addListener((value, before, now) -> node.setStyle(style(tint.get(), lift.get())));
        lift.addListener((value, before, now) -> node.setStyle(style(tint.get(), lift.get())));
        Runnable react = () -> react(node, tint, lift);
        node.hoverProperty().addListener(value -> react.run());
        node.pressedProperty().addListener(value -> react.run());
        node.disabledProperty().addListener(value -> react.run());
        react.run();
    }

    private static void react(Node node, DoubleProperty tint, DoubleProperty lift) {
        boolean hover = node.isHover() && !node.isDisabled();
        boolean pressed = node.isPressed() && !node.isDisabled();
        double strength = pressed ? PRESSED_TINT : hover ? TINT : 0;
        if (node.getStyleClass().contains(CARD)) {
            Motion.play(node, "reaction", Motion.QUICK, null, Motion.to(lift, hover ? LIFTED_SHADOW : SHADOW),
                    Motion.to(tint, pressed ? TINT : hover ? CARD_TINT : 0),
                    Motion.to(node.translateYProperty(), hover && !pressed && !Motion.isReduced() ? CARD_RISE : 0));
            return;
        }
        double size = node instanceof ButtonBase && !Motion.isReduced() ? size(node, hover, pressed) : 1;
        Motion.play(node, "reaction", Motion.QUICK, null, Motion.to(tint, strength),
                Motion.to(node.scaleXProperty(), size), Motion.to(node.scaleYProperty(), size));
    }

    private static double size(Node node, boolean hover, boolean pressed) {
        if (pressed) {
            return PRESSED;
        }
        double width = Math.max(1, node.getLayoutBounds().getWidth());
        return hover ? Math.min(LARGEST_GROWTH, 1 + GROWTH / width) : 1;
    }

    /** ROOT, because a Turkish number has a comma and the style sheet would not understand it. */
    private static String style(double tint, double lift) {
        return String.format(Locale.ROOT, "-tint: rgba(96, 116, 232, %.3f); -lift: rgba(38, 46, 110, %.3f);", tint, lift);
    }
}
