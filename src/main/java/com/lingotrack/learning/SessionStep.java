package com.lingotrack.learning;

import java.util.Objects;

/**
 * One saved question of a session.
 *
 * @param itemId null if the word was deleted, or archived before the answer
 * @param answer null until the user answers
 */
public record SessionStep(int position, Long itemId, QuestionType type, QuestionContent content, GivenAnswer answer) {

    public SessionStep {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(content, "content");
    }

    public boolean isAnswered() {
        return answer != null;
    }

    /** The question can still be answered: its word is still there and has no answer yet. */
    public boolean isOpen() {
        return !isAnswered() && itemId != null;
    }
}
