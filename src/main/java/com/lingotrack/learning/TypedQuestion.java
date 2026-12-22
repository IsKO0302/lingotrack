package com.lingotrack.learning;

import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import java.util.Locale;

/** A question with a typed answer. The word itself decides how strictly the text is compared. */
public abstract class TypedQuestion extends Question {

    private final Locale answerLanguage;

    protected TypedQuestion(LearningItem item, QuestionContent content, LanguagePair languages) {
        super(item, content);
        this.answerLanguage = content.direction().answerLanguage(languages);
    }

    @Override
    public final boolean isCorrect(String answer) {
        return item().accepts(answer, expectedAnswer(), answerLanguage);
    }
}
