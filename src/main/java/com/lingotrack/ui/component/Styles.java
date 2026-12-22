package com.lingotrack.ui.component;

import com.lingotrack.domain.Theme;
import java.util.List;
import javafx.css.PseudoClass;
import javafx.scene.Scene;
import javafx.scene.layout.Background;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.text.Font;

/** Connects the window with the font and the style sheets. */
public final class Styles {

    private static final List<String> FONTS = List.of("Manrope.ttf", "Manrope-Bold.ttf", "Manrope-ExtraBold.ttf");
    private static final List<String> SHEETS = List.of("theme.css", "controls.css", "pages.css");
    private static final PseudoClass DARK = PseudoClass.getPseudoClass("dark");
    private static final double ANY_SIZE = 14;

    private Styles() {
    }

    public static void applyTo(Scene scene) {
        FONTS.forEach(name -> Font.loadFont(Styles.class.getResourceAsStream("/ui/fonts/" + name), ANY_SIZE));
        SHEETS.forEach(name -> scene.getStylesheets().add(
                Styles.class.getResource("/ui/" + name).toExternalForm()));
    }

    /** The background of the window in the theme that is shown now. */
    public static Paint background(Scene scene) {
        Background background = ((Region) scene.getRoot()).getBackground();
        return background == null ? Color.WHITE : background.getFills().getLast().getFill();
    }

    /** Both themes live in the same sheet: "theme.css" gives the colour names other values in the dark one. */
    public static void switchTo(Scene scene, Theme theme) {
        scene.getRoot().pseudoClassStateChanged(DARK, theme == Theme.DARK);
    }
}
