package com.lingotrack.learning;

import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import java.util.List;
import java.util.Optional;

/** Shows either the real translation or the one of another word, with equal chances. */
public final class TrueFalseFactory implements QuestionFactory {

    @Override
    public QuestionType type() {
        return QuestionType.TRUE_FALSE;
    }

    @Override
    public Optional<Question> create(LearningItem item, QuestionContext context) {
        return context.wrongAnswers(item, 1).stream()
                .findFirst()
                .map(wrongAnswer -> compose(item, wrongAnswer, context));
    }

    private Question compose(LearningItem item, String wrongAnswer, QuestionContext context) {
        Direction direction = context.direction();
        boolean honest = context.random().nextBoolean();
        QuestionContent content = new QuestionContent(
                direction,
                direction.question(item.details()),
                honest ? direction.answer(item.details()) : wrongAnswer,
                honest ? TrueFalseQuestion.TRUE : TrueFalseQuestion.FALSE,
                List.of());
        return restore(item, content, context.languages());
    }

    @Override
    public Question restore(LearningItem item, QuestionContent content, LanguagePair languages) {
        return new TrueFalseQuestion(item, content);
    }
}
