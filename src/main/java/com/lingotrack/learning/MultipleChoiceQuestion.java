package com.lingotrack.learning;

import com.lingotrack.domain.LearningItem;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;

/** The user chooses one of the shown options: texts or pictures. */
public final class MultipleChoiceQuestion extends Question {

    private final QuestionType type;

    public MultipleChoiceQuestion(QuestionType type, LearningItem item, QuestionContent content) {
        super(item, content);
        this.type = type;
        if (!content.options().contains(content.expectedAnswer())) {
            throw new IllegalArgumentException("The correct answer must be among the options");
        }
    }

    @Override
    public QuestionType type() {
        return type;
    }

    @Override
    public boolean isCorrect(String answer) {
        if (answer == null || !options().contains(answer)) {
            throw new BusinessRuleException(BusinessError.ANSWER_INVALID);
        }
        return expectedAnswer().equals(answer);
    }
}
