package com.lingotrack.learning;

import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import java.util.List;
import java.util.Optional;

public final class TranslationFactory implements QuestionFactory {

    @Override
    public QuestionType type() {
        return QuestionType.TRANSLATION;
    }

    @Override
    public Optional<Question> create(LearningItem item, QuestionContext context) {
        Direction direction = context.direction();
        QuestionContent content = new QuestionContent(
                direction, direction.question(item.details()), "", direction.answer(item.details()), List.of());
        return Optional.of(restore(item, content, context.languages()));
    }

    @Override
    public Question restore(LearningItem item, QuestionContent content, LanguagePair languages) {
        return new TranslationQuestion(item, content, languages);
    }
}
