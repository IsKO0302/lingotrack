package com.lingotrack.ui.page;

import com.lingotrack.grammar.GrammarLesson;
import com.lingotrack.grammar.LessonProgress;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** One stop of the lesson path: its number, title and state. */
@Component
class GrammarLessonCards {

    private static final double STOP = 38;
    private static final double CARD_HEIGHT = 150;

    private final Texts texts;

    GrammarLessonCards(Texts texts) {
        this.texts = texts;
    }

    Node card(GrammarView view, GrammarLesson lesson, LessonProgress progress, boolean next, double width) {
        String state = stateOf(progress, next);
        VBox content = Ui.column(10,
                Ui.row(10, stop(lesson, state), Ui.spacer(), Ui.label(texts.get("grammar.state." + state),
                        "badge", colorOf(state))),
                Ui.grow(Ui.paragraph(view.text(lesson.title()), "strong")),
                Ui.label(score(progress), "soft", "small"));
        Button card = new Button("", content) {
            /**
             * A button asks its picture for the height without a width, and a wrapped title would then stand one word
             * on a line. The card knows its width, so the title is measured at it.
             */
            @Override
            protected double computePrefHeight(double ignored) {
                double inside = width - snappedLeftInset() - snappedRightInset();
                return Math.max(CARD_HEIGHT, snappedTopInset() + content.prefHeight(inside) + snappedBottomInset());
            }
        };
        card.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        card.setAccessibleText(texts.get("grammar.lesson.number", lesson.number()) + ". " + view.text(lesson.title())
                + ", " + texts.get("grammar.state." + state));
        card.getStyleClass().addAll("mode-card", "lift-card", "lesson-stop", state);
        card.setPrefWidth(width);
        card.setMinHeight(CARD_HEIGHT);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        content.setPrefWidth(width - 36);
        card.setOnAction(event -> view.go().accept(new GrammarPlace.Lesson(lesson.id())));
        return card;
    }

    private static String stateOf(LessonProgress progress, boolean next) {
        if (progress.needsReview()) {
            return "review";
        }
        if (progress.isCompleted()) {
            return "done";
        }
        if (next) {
            return "next";
        }
        return progress.isStarted() ? "started" : "open";
    }

    private static String colorOf(String state) {
        return switch (state) {
            case "done" -> "color-mint";
            case "next" -> "color-blue";
            case "review" -> "color-amber";
            case "started" -> "color-violet";
            default -> "color-none";
        };
    }

    /** A circle with the number; a finished lesson shows a check mark instead. */
    private static Node stop(GrammarLesson lesson, String state) {
        Node inside = "done".equals(state) ? Icon.CHECK_CIRCLE_FILL.view(22)
                : Ui.label(String.valueOf(lesson.number()), "strong");
        StackPane stop = new StackPane(inside);
        stop.getStyleClass().add("stop");
        stop.setMinSize(STOP, STOP);
        stop.setMaxSize(STOP, STOP);
        return stop;
    }

    private String score(LessonProgress progress) {
        return progress.isStarted()
                ? texts.get("grammar.best", progress.bestPercent(), progress.attempts())
                : texts.get("grammar.notStarted");
    }
}
