package com.lingotrack.ui.page;

import com.lingotrack.domain.CefrLevel;
import com.lingotrack.grammar.GrammarExercise;
import com.lingotrack.grammar.PlacementResult;
import com.lingotrack.service.GrammarService;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Motion;
import com.lingotrack.ui.component.Ui;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 * The optional placement test: a few choice questions from every level, without hints and without the right answers,
 * so it stays a test. It recommends a level; the user decides.
 */
@Component
class GrammarPlacement {

    private static final double TASK_WIDTH = 760;

    private final GrammarService grammar;
    private final Texts texts;

    GrammarPlacement(GrammarService grammar, Texts texts) {
        this.grammar = grammar;
        this.texts = texts;
    }

    Node build(GrammarView view) {
        return new Test(view, grammar.placementQuestions(view.trackId())).build();
    }

    private final class Test {

        private final GrammarView view;
        private final List<GrammarExercise> questions;
        private final Map<String, String> answers = new HashMap<>();
        private final BorderPane root = new BorderPane();
        private final StackPane stage = new StackPane();
        private final ProgressBar progress = new ProgressBar(0);
        private final Label position = Ui.label("", "soft", "strong");
        private GrammarTask task;

        private Test(GrammarView view, List<GrammarExercise> questions) {
            this.view = view;
            this.questions = questions;
        }

        private Node build() {
            progress.setMaxWidth(Double.MAX_VALUE);
            root.setTop(Ui.row(20, Ui.iconButton(texts.get("grammar.practice.leave"), Icon.X,
                            () -> view.go().accept(GrammarPlace.HOME)),
                    Ui.label(texts.get("grammar.start.test"), "strong"), Ui.grow(progress), position));
            root.setCenter(stage);
            root.getStyleClass().addAll("page", "grammar-practice");
            root.setFocusTraversable(true);
            root.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.ESCAPE) {
                    view.go().accept(GrammarPlace.HOME);
                } else if (task != null && task.onKey(event.getCode())) {
                    event.consume();
                }
            });
            showNext();
            return root;
        }

        private void showNext() {
            int done = answers.size();
            if (done == questions.size()) {
                showResult(grammar.placement(view.trackId(), answers));
                return;
            }
            GrammarExercise question = questions.get(done);
            Motion.moveTo(progress, progress.progressProperty(), (double) done / questions.size());
            position.setText(texts.get("session.position", done + 1, questions.size()));
            task = new GrammarTask(question, view, texts, answer -> {
                answers.put(question.id(), answer);
                showNext();
            });
            VBox column = Ui.column(16, Ui.label(texts.get("grammar.placement.question",
                            view.text(view.course().instructions().get(question.type()))), "soft", "strong"),
                    task.prompt(), task.input());
            show(column);
        }

        private void showResult(PlacementResult result) {
            task = null;
            progress.setProgress(1);
            position.setText("");
            CefrLevel level = result.recommended();
            Button start = Ui.primary(texts.get("grammar.placement.startAt", level.name()), Icon.PLAY_FILL, () -> {
                grammar.begin(view.trackId(), level);
                view.go().accept(new GrammarPlace.Map(Optional.of(level)));
            });
            start.setDefaultButton(true);
            HBox actions = Ui.row(10, start);
            if (level != CefrLevel.A1) {
                actions.getChildren().add(Ui.secondary(texts.get("grammar.start.zero"), Icon.ARROW_COUNTER_CLOCKWISE,
                        () -> {
                            grammar.begin(view.trackId(), CefrLevel.A1);
                            view.go().accept(GrammarPlace.HOME);
                        }));
            }
            VBox card = Ui.card(14, Ui.roundIcon(Icon.TARGET, "color-amber", 52),
                    Ui.label(texts.get("grammar.placement.result", level.name(), texts.get("grammar.level." + level)),
                            "title"),
                    Ui.paragraph(texts.get("grammar.placement.score", result.correct(), result.total()), "strong"),
                    Ui.paragraph(texts.get("grammar.placement.note"), "soft"), actions);
            card.setAlignment(Pos.CENTER_LEFT);
            show(card);
        }

        private void show(VBox column) {
            column.setMaxWidth(TASK_WIDTH);
            column.setStyle(column.getStyle() + "-fx-padding: 26px;");
            StackPane.setAlignment(column, Pos.TOP_CENTER);
            Motion.dissolve(stage, Color.TRANSPARENT, () -> stage.getChildren().setAll(column));
            Motion.appear(column);
            root.requestFocus();
        }
    }
}
