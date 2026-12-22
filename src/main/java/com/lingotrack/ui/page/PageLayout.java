package com.lingotrack.ui.page;

import com.lingotrack.ui.component.Ui;
import java.util.List;
import java.util.Objects;
import java.util.function.DoubleFunction;
import java.util.function.DoubleToIntFunction;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** The same frame for all pages: a scrolling column that does not become too wide. */
final class PageLayout {

    private static final double MAX_WIDTH = 1180;
    private static final double GAP = 22;
    private static final double FIELD_GAP = 12;

    private PageLayout() {
    }

    static Node page(Node... blocks) {
        VBox column = Ui.column(GAP, blocks);
        column.setMaxWidth(MAX_WIDTH);
        StackPane centered = new StackPane(column);
        centered.setAlignment(Pos.TOP_CENTER);
        centered.getStyleClass().add("page");
        ScrollPane page = Ui.scroll(centered);
        page.getStyleClass().add("page-scroll");
        page.setVbarPolicy(ScrollPane.ScrollBarPolicy.ALWAYS);
        page.viewportBoundsProperty().addListener(bounds -> hideUselessBar(page, centered));
        centered.heightProperty().addListener(height -> hideUselessBar(page, centered));
        return page;
    }

    /** The bar always takes its place, otherwise short and long pages would stand at different places. */
    private static void hideUselessBar(ScrollPane page, Region content) {
        boolean fits = content.getHeight() <= page.getViewportBounds().getHeight() + 1;
        if (fits != page.getStyleClass().contains("fits")) {
            if (fits) {
                page.getStyleClass().add("fits");
            } else {
                page.getStyleClass().remove("fits");
            }
        }
    }

    /** @param actions buttons on the right */
    static HBox header(String title, String subtitle, Node... actions) {
        VBox words = Ui.column(6, Ui.label(title, "title"), Ui.paragraph(subtitle, "soft"));
        HBox header = Ui.row(12, Ui.grow(words));
        header.getChildren().addAll(actions);
        return header;
    }

    /** A card with a heading. */
    static VBox section(String title, Node... content) {
        VBox section = Ui.card(16, Ui.label(title, "heading"));
        section.getChildren().addAll(content);
        return section;
    }

    /** A card whose heading also leads to another page. */
    static VBox section(String title, Button more, Node... content) {
        VBox section = Ui.card(16, Ui.row(12, Ui.grow(Ui.label(title, "heading")), more));
        section.getChildren().addAll(content);
        return section;
    }

    /** Neighbours of the same height. Widths follow the free place. */
    static HBox sideBySide(Node... blocks) {
        HBox row = new HBox(GAP, blocks);
        row.setFillHeight(true);
        return row;
    }

    /** Columns of the same width, whatever is written in them. */
    static GridPane equal(Node... blocks) {
        return columns(GAP, blocks);
    }

    /** Two fields of a form next to each other. */
    static GridPane pair(Node left, Node right) {
        return columns(FIELD_GAP, left, right);
    }

    private static GridPane columns(double gap, Node... blocks) {
        GridPane row = new GridPane(gap, gap);
        for (int i = 0; i < blocks.length; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / blocks.length);
            row.getColumnConstraints().add(column);
            row.add(blocks[i], i, 0);
        }
        return row;
    }

    /**
     * Cards that fill the whole width: as many in a row as fit.
     *
     * @param cards builds each card for the given width
     */
    static FlowPane grid(double smallestWidth, List<DoubleFunction<Node>> cards) {
        return grid(width -> Math.max(1, (int) ((width + GAP) / (smallestWidth + GAP))), cards);
    }

    /** All cards next to each other. They share the width. */
    static FlowPane row(List<DoubleFunction<Node>> cards) {
        return grid(width -> cards.size(), cards);
    }

    private static FlowPane grid(DoubleToIntFunction columnsFor, List<DoubleFunction<Node>> cards) {
        FlowPane grid = new FlowPane(GAP, GAP);
        grid.widthProperty().addListener((property, before, now) -> {
            int columns = columnsFor.applyAsInt(now.doubleValue());
            double width = Math.floor((now.doubleValue() + GAP) / columns - GAP);
            if (!Objects.equals(grid.getUserData(), width)) {
                grid.setUserData(width);
                // not now: the window is in the middle of its layout
                Platform.runLater(() -> grid.getChildren().setAll(
                        cards.stream().map(card -> card.apply(width)).toList()));
            }
        });
        return grid;
    }
}
