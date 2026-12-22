package com.lingotrack.ui.session;

import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.learning.SessionSummary;
import com.lingotrack.learning.SessionType;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import com.lingotrack.review.Rating;
import com.lingotrack.service.VocabularyService;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Charts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.RatingColor;
import com.lingotrack.ui.component.Ui;
import com.lingotrack.ui.page.Medals;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Results of a round: the score, the words that changed their box and the mistakes with pictures. */
@Component
class SummaryView {

    private static final double WIDTH = 860;
    private static final double RING = 150;
    private static final int MAX_MOVES = 6;

    private final VocabularyService vocabulary;
    private final Pictures pictures;
    private final Medals medals;
    private final Texts texts;

    SummaryView(VocabularyService vocabulary, Pictures pictures, Medals medals, Texts texts) {
        this.vocabulary = vocabulary;
        this.pictures = pictures;
        this.medals = medals;
        this.texts = texts;
    }

    Node build(SessionSummary summary, PracticeMode mode, Navigator navigator) {
        VBox column = Ui.column(20, score(summary, mode, navigator));
        medals.newOnes().ifPresent(column.getChildren()::add);
        if (!summary.movedUp().isEmpty() || !summary.movedDown().isEmpty()) {
            column.getChildren().add(moves(summary));
        }
        if (!summary.mistakes().isEmpty()) {
            column.getChildren().add(mistakes(summary.mistakes()));
        }
        column.setMaxWidth(WIDTH);
        StackPane centered = new StackPane(column);
        centered.setAlignment(Pos.TOP_CENTER);
        centered.getStyleClass().add("page");
        return Ui.scroll(centered);
    }

    private Node score(SessionSummary summary, PracticeMode mode, Navigator navigator) {
        VBox center = Ui.column(0, Ui.label(summary.correct() + " / " + summary.answered(), "number"),
                Ui.label(texts.get("summary.correct"), "soft", "small"));
        center.setAlignment(Pos.CENTER);
        VBox words = Ui.column(14,
                Ui.paragraph(texts.get(summary.mistakes().isEmpty() ? "summary.perfect" : "summary.title"), "title"),
                Ui.paragraph(texts.get("summary.text", summary.movedUp().size(), summary.mistakes().size()), "soft"));
        if (mode.sessionType() == SessionType.FLASHCARD) {
            words.getChildren().add(ratings(summary));
        }
        words.getChildren().add(actions(summary, mode, navigator));
        words.setAlignment(Pos.CENTER_LEFT);
        HBox score = Ui.row(36, Charts.ring(RING, summary.correct(), summary.answered(), center), Ui.grow(words));
        score.getStyleClass().add("card");
        return score;
    }

    private Node ratings(SessionSummary summary) {
        HBox badges = Ui.row(8);
        for (Rating rating : Rating.values()) {
            badges.getChildren().add(Ui.label(texts.of(rating) + ": " + summary.ratings().get(rating),
                    "badge", RatingColor.of(rating)));
        }
        return badges;
    }

    private Node actions(SessionSummary summary, PracticeMode mode, Navigator navigator) {
        HBox actions = Ui.row(10);
        if (!summary.mistakes().isEmpty()) {
            actions.getChildren().add(Ui.primary(texts.get("summary.repeatMistakes"), Icon.ARROWS_CLOCKWISE,
                    () -> navigator.startSession(mode,
                            WordSelection.of(WordSource.LAST_MISTAKES, summary.mistakes().size()))));
        }
        actions.getChildren().addAll(
                Ui.secondary(texts.get("section.DASHBOARD"), Icon.HOUSE, () -> navigator.open(Section.DASHBOARD)),
                Ui.quiet(texts.get("section.REVIEW"), Icon.STACK, () -> navigator.open(Section.REVIEW)));
        return actions;
    }

    private Node moves(SessionSummary summary) {
        VBox rows = Ui.card(12, Ui.label(texts.get("summary.moves"), "heading"));
        addMoves(rows, summary.movedDown(), "color-coral");
        addMoves(rows, summary.movedUp(), "color-mint");
        return rows;
    }

    private void addMoves(VBox rows, List<SessionStep> steps, String color) {
        steps.stream().limit(MAX_MOVES).map(step -> move(step, color)).forEach(rows.getChildren()::add);
        if (steps.size() > MAX_MOVES) {
            rows.getChildren().add(Ui.label(texts.get("summary.more", steps.size() - MAX_MOVES), "soft", "small"));
        }
    }

    private Node move(SessionStep step, String color) {
        return Ui.row(12, Ui.grow(Ui.label(nameOf(step), "strong")),
                Ui.label(texts.get("summary.move", step.answer().boxBefore(), step.answer().boxAfter()),
                        "badge", color));
    }

    private Node mistakes(List<SessionStep> mistakes) {
        VBox rows = Ui.card(14, Ui.label(texts.get("summary.mistakes"), "heading"));
        for (SessionStep step : mistakes) {
            VBox words = Ui.column(2, Ui.label(nameOf(step), "strong"));
            HBox row = Ui.row(14, Ui.grow(words));
            SessionView.entryOf(vocabulary, step).ifPresent(entry -> {
                row.getChildren().addFirst(pictures.ofWordLater(entry, 64, 64, 14));
                words.getChildren().add(Ui.paragraph(entry.item().details().translation(), "soft"));
            });
            rows.getChildren().add(row);
        }
        return rows;
    }

    private String nameOf(SessionStep step) {
        return SessionView.entryOf(vocabulary, step)
                .map(entry -> entry.item().details().term())
                .orElseGet(() -> step.type().asksWithPicture()
                        ? step.content().expectedAnswer()
                        : step.content().prompt());
    }
}
