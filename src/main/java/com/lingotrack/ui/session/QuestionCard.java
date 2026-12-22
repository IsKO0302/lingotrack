package com.lingotrack.ui.session;

import com.lingotrack.learning.SessionStep;
import com.lingotrack.service.AnswerResult;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;

/** One question on the screen. Every subclass has its own way to take an answer. */
abstract class QuestionCard {

    /** Receives the answer as text, the same for every kind of question. */
    @FunctionalInterface
    interface AnswerListener {

        void onAnswer(String answer);
    }

    private final SessionStep step;
    private final AnswerListener listener;

    QuestionCard(SessionStep step, AnswerListener listener) {
        this.step = step;
        this.listener = listener;
    }

    abstract Node build();

    /** Marks the right and the wrong answer after the check. */
    abstract void reveal(AnswerResult result);

    /** @return true if the key meant something for this question */
    abstract boolean onKey(KeyCode key);

    /** A flashcard is rated by the user, so there is nothing to explain after it. */
    boolean needsFeedback() {
        return true;
    }

    final SessionStep step() {
        return step;
    }

    final void answer(String text) {
        listener.onAnswer(text);
    }

    /** "1" → 0, "2" → 1. Other keys give -1. */
    static int numberOf(KeyCode key) {
        return switch (key) {
            case DIGIT1, NUMPAD1 -> 0;
            case DIGIT2, NUMPAD2 -> 1;
            case DIGIT3, NUMPAD3 -> 2;
            case DIGIT4, NUMPAD4 -> 3;
            default -> -1;
        };
    }
}
