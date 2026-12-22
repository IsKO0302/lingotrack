package com.lingotrack.learning;

import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;

/** The user types the form of the word that is missing in a sentence. */
public final class FillBlankQuestion extends TypedQuestion {

    /** Stands in the sentence instead of the word. */
    public static final String BLANK = "_____";

    public FillBlankQuestion(LearningItem item, QuestionContent content, LanguagePair languages) {
        super(item, content, languages);
    }

    @Override
    public QuestionType type() {
        return QuestionType.FILL_BLANK;
    }
}
