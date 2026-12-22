package com.lingotrack.learning;

import com.lingotrack.domain.LearningItem;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.review.Rating;
import java.util.Arrays;

/**
 * A card with two sides, the front one shows a text or a picture. The user turns it over and rates themselves, so the
 * answer is a rating.
 */
public final class FlashcardQuestion extends Question {

    private final QuestionType type;

    public FlashcardQuestion(QuestionType type, LearningItem item, QuestionContent content) {
        super(item, content);
        this.type = type;
    }

    @Override
    public QuestionType type() {
        return type;
    }

    @Override
    public boolean isCorrect(String answer) {
        return rate(answer).isCorrect();
    }

    @Override
    public Rating rate(String answer) {
        return Arrays.stream(Rating.values())
                .filter(rating -> rating.name().equals(answer))
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException(BusinessError.ANSWER_INVALID));
    }
}
