package com.lingotrack.ui.component;

import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.StrokeLineCap;

/** Small charts. Every value is also written as text, so colour is never the only sign. */
public final class Charts {

    private static final double COLUMN_WIDTH = 22;
    private static final double SMALLEST_COLUMN = 4;
    private static final double GAP = 2;
    private static final double RING_WIDTH = 11;
    private static final double TOP_OF_RING = 90;

    /** @param highlighted the column the user looks for first, such as today */
    public record Column(String label, int value, String hint, boolean highlighted) {
    }

    /** @param style class of "controls.css" with the colour */
    public record Part(String name, int value, String style) {
    }

    private Charts() {
    }

    /** One column for each day. Values stand above the columns, so no axis is needed. */
    public static Node columns(List<Column> columns, double height) {
        int largest = Math.max(1, columns.stream().mapToInt(Column::value).max().orElse(0));
        HBox plot = new HBox();
        HBox labels = new HBox();
        for (Column column : columns) {
            plot.getChildren().add(slot(column, height * column.value() / largest, height));
            String[] style = column.highlighted() ? new String[] {"small", "strong"} : new String[] {"small", "soft"};
            Label name = Ui.label(column.label(), style);
            name.setMinWidth(Region.USE_PREF_SIZE); // "Сегодня" is wider than its column, the names beside it are short
            labels.getChildren().add(equalShare(new StackPane(name)));
        }
        Region baseline = new Region();
        baseline.getStyleClass().add("baseline");
        return new VBox(plot, baseline, spaced(labels));
    }

    private static Node slot(Column column, double barHeight, double height) {
        VBox slot = new VBox(4);
        slot.getStyleClass().add("bar-slot");
        slot.setAlignment(Pos.BOTTOM_CENTER);
        slot.setMinHeight(height + COLUMN_WIDTH);
        Region bar = new Region();
        bar.getStyleClass().add("bar");
        bar.setMinHeight(SMALLEST_COLUMN);
        bar.setMaxWidth(COLUMN_WIDTH);
        if (column.value() > 0) {
            slot.getChildren().add(Ui.label(String.valueOf(column.value()), "small", "strong"));
            Motion.grow(bar, bar.minHeightProperty(), SMALLEST_COLUMN, Math.max(SMALLEST_COLUMN, barHeight));
        }
        if (column.value() == 0) {
            bar.getStyleClass().add("empty");
        } else if (column.highlighted()) {
            bar.getStyleClass().add("today");
        }
        slot.getChildren().add(bar);
        Ui.hint(slot, column.hint());
        return equalShare(slot);
    }

    private static Node spaced(HBox labels) {
        labels.setStyle("-fx-padding: 10px 0 0 0;");
        return labels;
    }

    private static <T extends Region> T equalShare(T node) {
        node.setPrefWidth(0);
        node.setMinWidth(0);
        node.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(node, Priority.ALWAYS);
        return node;
    }

    /** One whole split into parts. Empty parts are not drawn. */
    public static Node parts(List<Part> parts, double thickness) {
        int total = parts.stream().mapToInt(Part::value).sum();
        List<Part> visible = parts.stream().filter(part -> part.value() > 0).toList();
        GridPane bar = new GridPane();
        bar.setHgap(GAP);
        bar.setMinHeight(thickness);
        if (total == 0) {
            bar.add(block("part-none", thickness, true, true), 0, 0);
            bar.getColumnConstraints().add(share(100));
            return bar;
        }
        for (int i = 0; i < visible.size(); i++) {
            Part part = visible.get(i);
            Region block = block(part.style(), thickness, i == 0, i == visible.size() - 1);
            Ui.hint(block, part.name() + ": " + part.value());
            bar.add(block, i, 0);
            bar.getColumnConstraints().add(share(100.0 * part.value() / total));
        }
        Motion.fill(bar);
        return bar;
    }

    private static Region block(String style, double thickness, boolean first, boolean last) {
        Region block = new Region();
        block.getStyleClass().add(style);
        block.setMinSize(SMALLEST_COLUMN, thickness);
        block.setMaxWidth(Double.MAX_VALUE);
        double left = first ? thickness / 2 : 0;
        double right = last ? thickness / 2 : 0;
        block.setStyle("-fx-background-radius: %1$spx %2$spx %2$spx %1$spx;".formatted(left, right));
        return block;
    }

    private static ColumnConstraints share(double percent) {
        ColumnConstraints constraints = new ColumnConstraints();
        constraints.setPercentWidth(percent);
        constraints.setHgrow(Priority.ALWAYS);
        return constraints;
    }

    /** Names of the parts with their colours and values. */
    public static Node legend(List<Part> parts) {
        HBox legend = Ui.row(18);
        for (Part part : parts) {
            Region mark = new Region();
            mark.getStyleClass().add(part.style());
            mark.setMinSize(10, 10);
            mark.setMaxSize(10, 10);
            mark.setStyle("-fx-background-radius: 3px;");
            legend.getChildren().add(Ui.row(6, mark, Ui.label(part.name(), "small", "soft"),
                    Ui.label(String.valueOf(part.value()), "small", "strong")));
        }
        return legend;
    }

    /** A bar that fills up to its share when the page opens. */
    public static ProgressBar progress(double share) {
        ProgressBar bar = new ProgressBar(0);
        bar.setMaxWidth(Double.MAX_VALUE);
        Motion.grow(bar, bar.progressProperty(), 0, share);
        return bar;
    }

    /** Progress towards a goal. It never goes beyond a full circle. */
    public static Node ring(double size, int value, int goal, Node center) {
        double radius = (size - RING_WIDTH) / 2;
        double share = Math.clamp((double) value / Math.max(1, goal), 0, 1);
        Circle track = new Circle(size / 2, size / 2, radius);
        track.setFill(null);
        track.setStrokeWidth(RING_WIDTH);
        track.getStyleClass().add("ring-track");
        Arc done = new Arc(size / 2, size / 2, radius, radius, TOP_OF_RING, 0);
        Motion.grow(done, done.lengthProperty(), 0, -360 * share);
        done.setType(ArcType.OPEN);
        done.setFill(null);
        done.setStrokeWidth(RING_WIDTH);
        done.setStrokeLineCap(StrokeLineCap.ROUND);
        done.setVisible(share > 0);
        done.getStyleClass().add("ring-value");
        if (share >= 1) {
            done.getStyleClass().add("reached");
        }
        Pane drawing = new Pane(track, done);
        drawing.setMinSize(size, size);
        drawing.setMaxSize(size, size);
        StackPane ring = new StackPane(drawing, center);
        ring.setMinSize(size, size);
        ring.setMaxSize(size, size);
        return ring;
    }
}
