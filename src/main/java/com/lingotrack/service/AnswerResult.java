package com.lingotrack.service;

import com.lingotrack.domain.LearningItem;
import com.lingotrack.learning.SessionStep;

/**
 * What the user learns after an answer.
 *
 * @param step the question with the saved answer
 * @param item the word with its new review state
 */
public record AnswerResult(SessionStep step, LearningItem item) {

    public boolean isCorrect() {
        return step.answer().rating().isCorrect();
    }
}
