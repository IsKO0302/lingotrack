package com.lingotrack.ui.session;

import com.lingotrack.learning.QuestionType;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.learning.TrueFalseQuestion;
import com.lingotrack.service.AnswerResult;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Motion;
import com.lingotrack.ui.component.Ui;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

/** The answer is one of several buttons: four translations or "true" and "false". */
class ChoiceCard extends QuestionCard {

    private static final double GAP = 12;

    private final Texts texts;
    private final List<String> answers;
    private final List<Button> buttons = new ArrayList<>();

    ChoiceCard(SessionStep step, AnswerListener listener, Texts texts) {
        super(step, listener);
        this.texts = texts;
        this.answers = isTrueFalse()
                ? List.of(TrueFalseQuestion.TRUE, TrueFalseQuestion.FALSE)
                : step.content().options();
    }

    /** How many buttons stand next to each other. */
    int columns() {
        return 2;
    }

    void fill(Button option, String value, Node number) {
        option.setText(isTrueFalse() ? texts.get("answer." + value) : value);
        option.setGraphic(number);
    }

    private boolean isTrueFalse() {
        return step().type() == QuestionType.TRUE_FALSE;
    }

    @Override
    Node build() {
        GridPane options = new GridPane(GAP, GAP);
        for (int i = 0; i < answers.size(); i++) {
            String value = answers.get(i);
            Button option = new Button();
            option.getStyleClass().add("option");
            fill(option, value, Ui.label(String.valueOf(i + 1), "badge", "color-violet"));
            option.setMaxWidth(Double.MAX_VALUE);
            option.setPrefWidth(0);
            option.setOnAction(event -> answer(value));
            GridPane.setHgrow(option, Priority.ALWAYS);
            buttons.add(option);
            options.add(option, i % columns(), i / columns());
        }
        return options;
    }

    @Override
    void reveal(AnswerResult result) {
        String given = result.step().answer().text();
        String right = result.step().content().expectedAnswer();
        for (int i = 0; i < answers.size(); i++) {
            Button option = buttons.get(i);
            option.setDisable(true);
            if (answers.get(i).equals(right)) {
                option.getStyleClass().add("right");
                Motion.change(option);
            } else if (answers.get(i).equals(given)) {
                option.getStyleClass().add("wrong");
                Motion.change(option);
            }
        }
    }

    @Override
    boolean onKey(KeyCode key) {
        int number = numberOf(key);
        if (number < 0 || number >= answers.size()) {
            return false;
        }
        answer(answers.get(number));
        return true;
    }
}
