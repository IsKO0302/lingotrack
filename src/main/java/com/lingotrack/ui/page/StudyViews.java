package com.lingotrack.ui.page;

import com.lingotrack.domain.Category;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.LearningStatus;
import com.lingotrack.domain.LeitnerShelf;
import com.lingotrack.domain.ReviewState;
import com.lingotrack.domain.WordCounts;
import com.lingotrack.learning.DayActivity;
import com.lingotrack.learning.SessionOverview;
import com.lingotrack.learning.SessionType;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Charts;
import com.lingotrack.ui.component.Charts.Column;
import com.lingotrack.ui.component.Charts.Part;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import java.util.List;
import java.util.Locale;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Pictures of learning progress that several pages share. */
@Component
public class StudyViews {

    private static final double MARK_HEIGHT = 13;
    private static final int MARKS_PER_BOX = 6;
    private static final double BAR = 8;
    private static final double CHART_HEIGHT = 110;

    private final Texts texts;

    StudyViews(Texts texts) {
        this.texts = texts;
    }

    /** The five boxes of the Leitner system standing on one shelf. New words wait on the left. */
    public Node shelf(LeitnerShelf shelf) {
        HBox boxes = new HBox(10, box(texts.get("shelf.new"), shelf.newWords(), "box-new",
                texts.get("shelf.newHint")));
        for (int i = 0; i < shelf.boxes().size(); i++) {
            int number = i + 1;
            boxes.getChildren().add(box(texts.get("shelf.box", number), shelf.boxes().get(i), "box-" + number,
                    texts.get("shelf.interval." + number)));
        }
        Region board = new Region();
        board.getStyleClass().add("shelf-board");
        return Ui.column(6, boxes, board);
    }

    /** Full marks give a first impression, the number gives the exact value. */
    private static Node box(String name, int words, String style, String hint) {
        VBox marks = Ui.column(4);
        marks.setAlignment(Pos.BOTTOM_CENTER);
        for (int i = MARKS_PER_BOX; i > 0; i--) {
            Region mark = new Region();
            mark.getStyleClass().add("box-mark");
            if (i > words) {
                mark.getStyleClass().add("empty");
            }
            mark.setMinHeight(MARK_HEIGHT);
            mark.setMaxWidth(64);
            marks.getChildren().add(mark);
        }
        VBox box = Ui.column(10, Ui.label(String.valueOf(words), "box-number"), marks,
                Ui.column(2, centered(Ui.label(name, "strong", "small")), centered(Ui.label(hint, "soft", "small"))));
        box.getStyleClass().addAll("box", style);
        box.setPrefWidth(0);
        return Ui.grow(box);
    }

    private static Label centered(Label label) {
        label.setMaxWidth(Double.MAX_VALUE);
        label.setAlignment(Pos.CENTER);
        return label;
    }

    /** Five small steps: in which box the word is. */
    public Node boxScale(LearningItem item) {
        HBox steps = Ui.row(3);
        int filled = item.review().isNew() ? 0 : item.review().box();
        for (int box = ReviewState.FIRST_BOX; box <= ReviewState.LAST_BOX; box++) {
            Region step = new Region();
            step.getStyleClass().add("scale-step");
            if (box <= filled) {
                step.getStyleClass().add("full");
            }
            if (item.status() == LearningStatus.MASTERED) {
                step.getStyleClass().add("mastered");
            }
            step.setMinSize(12, 6);
            step.setMaxSize(12, 6);
            steps.getChildren().add(step);
        }
        Ui.hint(steps, filled == 0 ? texts.get("shelf.new") : texts.get("shelf.box", filled));
        return steps;
    }

    /** New, learning and learned words as parts of one bar with a legend. */
    public VBox wordParts(WordCounts words) {
        List<Part> parts = List.of(
                new Part(texts.of(LearningStatus.NEW), words.fresh(), "part-new"),
                new Part(texts.of(LearningStatus.LEARNING), words.learning(), "part-learning"),
                new Part(texts.of(LearningStatus.MASTERED), words.mastered(), "part-mastered"));
        return Ui.column(10, Charts.parts(parts, BAR), Charts.legend(parts));
    }

    /** Answers of the last seven days, today is the last column. */
    public Node week(List<DayActivity> week) {
        List<Column> columns = week.stream()
                .map(day -> new Column(
                        texts.format("EEE").format(day.day()),
                        day.answers(),
                        texts.get("week.hint", texts.day(day.day()), day.answers()),
                        day.equals(week.getLast())))
                .toList();
        return Charts.columns(columns, CHART_HEIGHT);
    }

    public Node sessionRow(SessionOverview overview) {
        boolean cards = overview.session().type() == SessionType.FLASHCARD;
        VBox about = Ui.column(2,
                Ui.label(texts.of(overview.session().type()), "strong"),
                Ui.label(texts.moment(overview.session().startedAt()), "soft", "small"));
        HBox row = Ui.row(12,
                Ui.roundIcon(cards ? Icon.CARDS : Icon.EXAM, cards ? "color-violet" : "color-blue", 40),
                Ui.grow(about),
                Ui.label(overview.correct() + " / " + overview.answered(), "strong"));
        Ui.hint(row, texts.get("session.scoreHint", overview.correct(), overview.answered()));
        return row;
    }

    public Label badge(Category category) {
        return badge(category.details().name(), category.details().color());
    }

    public Label badge(String text, Enum<?> color) {
        return Ui.label(text, "badge", colorClass(color));
    }

    /** The style sheet has a class for every colour: "color-blue". */
    public static String colorClass(Enum<?> color) {
        return "color-" + color.name().toLowerCase(Locale.ROOT);
    }

    /** A number with its name: for facts that need no chart. */
    public Node fact(Icon icon, String color, String value, String name) {
        VBox words = Ui.column(2, Ui.label(value, "number"), Ui.paragraph(name, "soft", "small"));
        HBox fact = Ui.row(14, Ui.roundIcon(icon, color, 46), Ui.grow(words));
        // numbers of neighbours stand on one line, however long their names are
        fact.setAlignment(Pos.TOP_LEFT);
        fact.getStyleClass().add("card");
        return fact;
    }
}
