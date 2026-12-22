package com.lingotrack.ui.session;

import com.lingotrack.learning.SessionStep;
import com.lingotrack.service.AnswerResult;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;

/** The answer is typed: a translation or the missing word of a sentence. */
final class TypedCard extends QuestionCard {

    private final Texts texts;
    private final TextField field = new TextField();
    private Button check;

    TypedCard(SessionStep step, AnswerListener listener, Texts texts) {
        super(step, listener);
        this.texts = texts;
    }

    @Override
    Node build() {
        field.setPromptText(texts.get("answer.prompt"));
        field.setOnAction(event -> answer(field.getText()));
        check = Ui.primary(texts.get("answer.check"), Icon.CHECK_CIRCLE, () -> answer(field.getText()));
        check.disableProperty().bind(field.textProperty().map(String::isBlank));
        Platform.runLater(field::requestFocus);
        return Ui.row(12, Ui.grow(field), check);
    }

    @Override
    void reveal(AnswerResult result) {
        field.setEditable(false);
        field.setOnAction(null);
        check.setVisible(false);
        check.setManaged(false);
        if (!result.isCorrect()) {
            field.getStyleClass().add("wrong");
        }
    }

    /** Every key belongs to the text field. */
    @Override
    boolean onKey(KeyCode key) {
        return false;
    }
}
