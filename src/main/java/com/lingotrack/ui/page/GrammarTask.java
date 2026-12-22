package com.lingotrack.ui.page;

import com.lingotrack.grammar.ExerciseType;
import com.lingotrack.grammar.GrammarExercise;
import com.lingotrack.grammar.Verdict;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Motion;
import com.lingotrack.ui.component.Ui;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** One exercise on the screen: the task, the way to answer and, after the check, the right and wrong parts. */
final class GrammarTask {

    private static final double GAP = 12;
    private static final String BLANK = "_____";
    private static final List<KeyCode> DIGITS = List.of(KeyCode.DIGIT1, KeyCode.DIGIT2, KeyCode.DIGIT3, KeyCode.DIGIT4);
    private static final List<KeyCode> NUMPAD = List.of(KeyCode.NUMPAD1, KeyCode.NUMPAD2, KeyCode.NUMPAD3,
            KeyCode.NUMPAD4);

    private final GrammarExercise exercise;
    private final GrammarView view;
    private final Texts texts;
    private final Consumer<String> check;
    private final List<Button> options = new ArrayList<>();
    private final TextField field = new TextField();
    private final FlowPane built = new FlowPane(8, 8);
    private final FlowPane pieces = new FlowPane(8, 8);
    private Button checkButton;

    GrammarTask(GrammarExercise exercise, GrammarView view, Texts texts, Consumer<String> check) {
        this.exercise = exercise;
        this.view = view;
        this.texts = texts;
        this.check = check;
    }

    GrammarExercise exercise() {
        return exercise;
    }

    /** The sentence, the sentence with a mistake or the sentence to translate. */
    Node prompt() {
        VBox prompt = Ui.column(8);
        if (exercise.type() == ExerciseType.TRANSLATE) {
            prompt.getChildren().add(Ui.paragraph(view.text(exercise.source()), "grammar-task"));
        } else if (exercise.type() == ExerciseType.BUILD) {
            prompt.getChildren().add(Ui.paragraph(texts.get("grammar.build.prompt"), "soft"));
        } else {
            prompt.getChildren().add(Ui.paragraph(exercise.text().replace(GrammarExercise.GAP, BLANK),
                    exercise.type() == ExerciseType.CORRECT ? "grammar-task-wrong" : "grammar-task"));
        }
        if (exercise.cue() != null) {
            prompt.getChildren().add(Ui.paragraph(view.text(exercise.cue()), "soft"));
        }
        prompt.getStyleClass().addAll("card", "grammar-prompt");
        return prompt;
    }

    Node input() {
        return switch (exercise.type()) {
            case CHOICE -> choices();
            case BUILD -> builder();
            case FILL, CORRECT, TRANSLATE -> typed();
        };
    }

    private Node choices() {
        GridPane grid = new GridPane(GAP, GAP);
        List<String> values = exercise.options();
        for (int i = 0; i < values.size(); i++) {
            String value = values.get(i);
            Button option = new Button(value, Ui.label(String.valueOf(i + 1), "badge", "color-violet"));
            option.getStyleClass().add("option");
            option.setMaxWidth(Double.MAX_VALUE);
            option.setPrefWidth(0);
            option.setOnAction(event -> check.accept(value));
            GridPane.setHgrow(option, Priority.ALWAYS);
            options.add(option);
            grid.add(option, i % 2, i / 2);
        }
        return grid;
    }

    private Node typed() {
        field.setPromptText(texts.get("grammar.type.prompt"));
        if (exercise.type() == ExerciseType.CORRECT) {
            field.setText(exercise.text());
        }
        field.setOnAction(event -> check.accept(field.getText()));
        checkButton = Ui.primary(texts.get("answer.check"), Icon.CHECK_CIRCLE, () -> check.accept(field.getText()));
        checkButton.disableProperty().bind(field.textProperty().map(String::isBlank));
        Platform.runLater(() -> {
            field.requestFocus();
            field.end();
        });
        return Ui.row(12, Ui.grow(field), checkButton);
    }

    /** Pressed words move into the sentence; a press in the sentence gives the word back. */
    private Node builder() {
        built.getStyleClass().add("grammar-built");
        built.setMinHeight(56);
        exercise.pieces().forEach(word -> pieces.getChildren().add(piece(word)));
        checkButton = Ui.primary(texts.get("answer.check"), Icon.CHECK_CIRCLE, () -> check.accept(sentence()));
        checkButton.setDisable(true);
        return Ui.column(14, built, pieces, Ui.row(10, Ui.spacer(),
                Ui.quiet(texts.get("grammar.build.clear"), Icon.ARROW_COUNTER_CLOCKWISE, this::clear), checkButton));
    }

    private Button piece(String word) {
        Button piece = new Button(word);
        piece.getStyleClass().add("grammar-piece");
        piece.setOnAction(event -> {
            if (pieces.getChildren().remove(piece)) {
                built.getChildren().add(piece);
            } else if (built.getChildren().remove(piece)) {
                pieces.getChildren().add(piece);
            }
            checkButton.setDisable(!pieces.getChildren().isEmpty());
        });
        return piece;
    }

    private void clear() {
        pieces.getChildren().addAll(0, built.getChildren());
        built.getChildren().clear();
        checkButton.setDisable(true);
    }

    private String sentence() {
        return String.join(" ", built.getChildren().stream().map(node -> ((Button) node).getText()).toList());
    }

    /** Number keys choose an option. Every other key belongs to the text field. */
    boolean onKey(KeyCode key) {
        if (exercise.type() != ExerciseType.CHOICE) {
            return false;
        }
        int number = Math.max(DIGITS.indexOf(key), NUMPAD.indexOf(key));
        if (number < 0 || number >= options.size()) {
            return false;
        }
        check.accept(exercise.options().get(number));
        return true;
    }

    void reveal(Verdict verdict) {
        for (Button option : options) {
            option.setDisable(true);
            if (option.getText().equals(verdict.expected())) {
                option.getStyleClass().add("right");
                Motion.change(option);
            } else if (option.getText().equals(verdict.given())) {
                option.getStyleClass().add("wrong");
                Motion.change(option);
            }
        }
        field.setEditable(false);
        field.setOnAction(null);
        if (!verdict.correct()) {
            field.getStyleClass().add("wrong");
            built.getStyleClass().add("wrong");
        }
        if (checkButton != null) {
            checkButton.disableProperty().unbind();
            checkButton.setVisible(false);
            checkButton.setManaged(false);
        }
        pieces.setDisable(true);
        built.setDisable(true);
    }
}
