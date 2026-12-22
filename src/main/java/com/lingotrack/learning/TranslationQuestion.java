package com.lingotrack.learning;

import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;

/** The user types the translation. */
public final class TranslationQuestion extends TypedQuestion {

    public TranslationQuestion(LearningItem item, QuestionContent content, LanguagePair languages) {
        super(item, content, languages);
    }

    @Override
    public QuestionType type() {
        return QuestionType.TRANSLATION;
    }
}
