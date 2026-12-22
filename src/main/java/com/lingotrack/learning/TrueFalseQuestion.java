package com.lingotrack.learning;

import com.lingotrack.domain.LearningItem;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.review.Rating;

/** The user decides whether the shown translation belongs to the word. */
public final class TrueFalseQuestion extends Question {

    public static final String TRUE = "true";
    public static final String FALSE = "false";

    public TrueFalseQuestion(LearningItem item, QuestionContent content) {
        super(item, content);
    }

    @Override
    public QuestionType type() {
        return QuestionType.TRUE_FALSE;
    }

    @Override
    public boolean isCorrect(String answer) {
        if (!TRUE.equals(answer) && !FALSE.equals(answer)) {
            throw new BusinessRuleException(BusinessError.ANSWER_INVALID);
        }
        return expectedAnswer().equals(answer);
    }

    /** Half of the answers can be guessed, so a correct one does not move the word to a higher box. */
    @Override
    public Rating rate(String answer) {
        return isCorrect(answer) ? Rating.HARD : Rating.AGAIN;
    }
}
