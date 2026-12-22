package com.lingotrack.ui.page;

import com.lingotrack.grammar.GrammarAttempt;
import com.lingotrack.grammar.GrammarExercise;
import com.lingotrack.grammar.GrammarLesson;
import com.lingotrack.grammar.Verdict;
import com.lingotrack.service.GrammarService;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Motion;
import com.lingotrack.ui.component.Ui;
import java.util.Optional;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.springframework.stereotype.Component;

/**
 * The exercises of a lesson one after another. Every answer is saved at once, so after a restart the practice goes on
 * with the first exercise without an answer.
 */
@Component
class GrammarPractice {

    private static final double TASK_WIDTH = 760;
    private static final double FEEDBACK_HEIGHT = 120;

    private final GrammarService grammar;
    private final Texts texts;

    GrammarPractice(GrammarService grammar, Texts texts) {
        this.grammar = grammar;
        this.texts = texts;
    }

    Node build(GrammarView view, String lessonId) {
        GrammarLesson lesson = grammar.lesson(view.trackId(), lessonId);
        return new Round(view, lesson, grammar.practise(view.trackId(), lessonId).id()).build();
    }

    private final class Round {

        private final GrammarView view;
        private final GrammarLesson lesson;
        private final long attemptId;
        private final BorderPane root = new BorderPane();
        private final StackPane stage = new StackPane();
        private final StackPane feedbackPlace = new StackPane();
        private final ProgressBar progress = new ProgressBar(0);
        private final Label position = Ui.label("", "soft", "strong");
        private GrammarTask task;
        private boolean answered;

        private Round(GrammarView view, GrammarLesson lesson, long attemptId) {
            this.view = view;
            this.lesson = lesson;
            this.attemptId = attemptId;
        }

        private Node build() {
            progress.setMaxWidth(Double.MAX_VALUE);
            HBox top = Ui.row(20, Ui.iconButton(texts.get("grammar.practice.leave"), Icon.X, this::leave),
                    Ui.label(view.text(lesson.title()), "strong"), Ui.grow(progress), position);
            root.setTop(top);
            root.setCenter(stage);
            root.getStyleClass().addAll("page", "grammar-practice");
            root.setFocusTraversable(true);
            root.addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
            showNext();
            return root;
        }

        private void leave() {
            view.go().accept(new GrammarPlace.Lesson(lesson.id()));
        }

        private void onKey(KeyEvent event) {
            if (event.getCode() == KeyCode.ESCAPE) {
                leave();
                event.consume();
            } else if (task != null && !answered && task.onKey(event.getCode())) {
                event.consume();
            }
        }

        private void showNext() {
            GrammarAttempt attempt = grammar.attempt(attemptId);
            Optional<GrammarExercise> next = attempt.nextIn(lesson);
            if (next.isEmpty()) {
                grammar.finish(attemptId);
                view.go().accept(new GrammarPlace.Result(attemptId));
                return;
            }
            int done = attempt.answers().size();
            int total = lesson.exercises().size();
            Motion.moveTo(progress, progress.progressProperty(), (double) done / total);
            position.setText(texts.get("session.position", done + 1, total));
            show(next.get());
        }

        private void show(GrammarExercise exercise) {
            answered = false;
            task = new GrammarTask(exercise, view, texts, this::check);
            Label hint = Ui.label(view.text(exercise.hint()), "grammar-hint");
            hint.setWrapText(true);
            hint.setVisible(false);
            hint.setManaged(false);
            Button showHint = Ui.quiet(texts.get("grammar.hint"), Icon.LIGHTBULB, () -> {
                hint.setManaged(true);
                hint.setVisible(true);
                Motion.appear(hint);
            });
            feedbackPlace.getChildren().clear();
            feedbackPlace.setMinHeight(FEEDBACK_HEIGHT);
            VBox column = Ui.column(16,
                    Ui.row(10, Ui.label(view.text(view.course().instructions().get(exercise.type())), "soft", "strong"),
                            Ui.spacer(), showHint),
                    task.prompt(), hint, task.input(), feedbackPlace);
            column.setAlignment(Pos.TOP_CENTER);
            column.setMaxWidth(TASK_WIDTH);
            column.setStyle("-fx-padding: 26px 0 0 0;");
            Motion.dissolve(stage, Color.TRANSPARENT, () -> stage.getChildren().setAll(column));
            Motion.appear(column);
            StackPane.setAlignment(column, Pos.TOP_CENTER);
        }

        private void check(String answer) {
            if (answered || answer == null || answer.isBlank()) {
                return;
            }
            Verdict verdict = grammar.answer(attemptId, task.exercise().id(), answer);
            answered = true;
            task.reveal(verdict);
            Node feedback = feedback(verdict);
            feedbackPlace.getChildren().setAll(feedback);
            Motion.appear(feedback);
        }

        private Node feedback(Verdict verdict) {
            boolean right = verdict.correct();
            VBox words = Ui.column(4, Ui.label(texts.get(right ? "answer.right" : "answer.wrong"), "subheading"));
            if (!right) {
                words.getChildren().add(Ui.paragraph(texts.get("grammar.expected", verdict.expected()), "strong"));
            }
            words.getChildren().add(Ui.paragraph(view.text(verdict.why()), "small"));
            Button next = Ui.primary(texts.get("answer.next"), Icon.ARROW_RIGHT, this::showNext);
            next.setDefaultButton(true);
            HBox feedback = Ui.row(16, Ui.styled((right ? Icon.CHECK_CIRCLE_FILL : Icon.X_CIRCLE_FILL).view(34), "mark"),
                    Ui.grow(words), next);
            feedback.getStyleClass().addAll("feedback", right ? "right" : "wrong");
            next.requestFocus();
            return feedback;
        }
    }
}
