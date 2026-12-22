package com.lingotrack.ui.page;

import com.lingotrack.grammar.AttemptAnswer;
import com.lingotrack.grammar.ExerciseType;
import com.lingotrack.grammar.GrammarAttempt;
import com.lingotrack.grammar.GrammarExercise;
import com.lingotrack.grammar.GrammarLesson;
import com.lingotrack.grammar.LessonProgress;
import com.lingotrack.service.GrammarService;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Charts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import java.util.Optional;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** The end of a practice: the score, every answer with the right one, and where to go next. */
@Component
class GrammarResult {

    private static final double RING = 124;

    private final GrammarService grammar;
    private final Texts texts;

    GrammarResult(GrammarService grammar, Texts texts) {
        this.grammar = grammar;
        this.texts = texts;
    }

    Node build(GrammarView view, long attemptId) {
        GrammarAttempt attempt = grammar.attempt(attemptId);
        GrammarLesson lesson = grammar.lesson(view.trackId(), attempt.lessonId());
        LessonProgress progress = grammar.plan(view.trackId()).of(lesson);
        int total = lesson.exercises().size();
        boolean passed = LessonProgress.passes(attempt.correct(), total);
        VBox answers = PageLayout.section(texts.get("grammar.result.answers"));
        lesson.exercises().forEach(exercise -> answers.getChildren().add(answer(view, exercise,
                attempt.answerTo(exercise.id()))));
        return PageLayout.page(score(view, lesson, attempt.correct(), total, passed, progress),
                actions(view, lesson, passed), answers);
    }

    private Node score(GrammarView view, GrammarLesson lesson, int correct, int total, boolean passed,
                       LessonProgress progress) {
        int percent = Math.round(100f * correct / total);
        VBox center = Ui.column(0, Ui.label(percent + " %", "number"),
                Ui.label(correct + "/" + total, "soft", "small"));
        center.setAlignment(Pos.CENTER);
        VBox words = Ui.column(8, Ui.label(view.text(lesson.title()), "soft", "strong"),
                Ui.paragraph(texts.get(passed ? "grammar.result.passed" : "grammar.result.again"), "title"),
                Ui.paragraph(texts.get(passed ? "grammar.result.passed.text" : "grammar.result.again.text",
                        Math.round(LessonProgress.PASS * 100)), "soft"),
                Ui.label(texts.get("grammar.best", progress.bestPercent(), progress.attempts()), "soft", "small"));
        HBox score = Ui.row(28, Charts.ring(RING, correct, total, center), Ui.grow(words));
        score.getStyleClass().addAll("card", "grammar-overview", passed ? "passed" : "failed");
        return score;
    }

    private Node actions(GrammarView view, GrammarLesson lesson, boolean passed) {
        HBox actions = Ui.row(10);
        Optional<GrammarLesson> next = view.course().after(lesson);
        if (passed && next.isPresent()) {
            Button go = Ui.primary(texts.get("grammar.result.next"), Icon.ARROW_RIGHT,
                    () -> view.go().accept(new GrammarPlace.Lesson(next.get().id())));
            go.setDefaultButton(true);
            actions.getChildren().add(go);
        }
        Runnable repeat = () -> view.go().accept(new GrammarPlace.Practice(lesson.id()));
        Button again = passed ? Ui.secondary(texts.get("grammar.repeat"), Icon.ARROWS_CLOCKWISE, repeat)
                : Ui.primary(texts.get("grammar.repeat"), Icon.ARROWS_CLOCKWISE, repeat);
        again.setDefaultButton(!passed || next.isEmpty());
        actions.getChildren().addAll(again,
                Ui.quiet(texts.get("grammar.result.theory"), Icon.BOOK_OPEN,
                        () -> view.go().accept(new GrammarPlace.Lesson(lesson.id()))),
                Ui.quiet(texts.get("grammar.toMap"), Icon.SQUARES_FOUR,
                        () -> view.go().accept(new GrammarPlace.Map(Optional.of(lesson.level())))));
        return actions;
    }

    private Node answer(GrammarView view, GrammarExercise exercise, Optional<AttemptAnswer> given) {
        boolean right = given.map(AttemptAnswer::correct).orElse(false);
        String task = exercise.type() == ExerciseType.TRANSLATE ? view.text(exercise.source())
                : exercise.type() == ExerciseType.BUILD ? texts.get("grammar.build.prompt") : exercise.text();
        VBox words = Ui.column(3, Ui.paragraph(task, "soft", "small"),
                Ui.paragraph(given.map(AttemptAnswer::answer).orElse(texts.get("grammar.result.none")),
                        right ? "grammar-right" : "grammar-wrong"));
        if (!right) {
            words.getChildren().add(Ui.paragraph(texts.get("grammar.expected", exercise.answers().getFirst()),
                    "small", "strong"));
        }
        HBox row = Ui.row(12, Ui.styled((right ? Icon.CHECK_CIRCLE_FILL : Icon.X_CIRCLE_FILL).view(22),
                right ? "good" : "bad"), Ui.grow(words));
        row.getStyleClass().add("list-row");
        return row;
    }
}
