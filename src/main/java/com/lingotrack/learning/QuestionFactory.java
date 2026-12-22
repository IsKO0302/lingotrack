package com.lingotrack.learning;

import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import java.util.Optional;

/** Makes questions of one type. A new type needs a new factory, but no changes in the sessions. */
public interface QuestionFactory {

    QuestionType type();

    /** Composes a new question, or nothing if the word or the vocabulary has too little data for it. */
    Optional<Question> create(LearningItem item, QuestionContext context);

    /** Brings back a question that was saved earlier. */
    Question restore(LearningItem item, QuestionContent content, LanguagePair languages);
}
