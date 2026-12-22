package com.lingotrack.learning;

import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import java.util.List;
import java.util.Optional;

/** Cards whose front side is a picture: the word is remembered without a translation. */
public final class PictureCardFactory implements QuestionFactory {

    @Override
    public QuestionType type() {
        return QuestionType.PICTURE_CARD;
    }

    @Override
    public Optional<Question> create(LearningItem item, QuestionContext context) {
        ImageKey picture = item.details().image();
        if (picture == null) {
            return Optional.empty();
        }
        QuestionContent content = new QuestionContent(
                context.direction(), picture.value(), "", item.details().term(), List.of());
        return Optional.of(restore(item, content, context.languages()));
    }

    @Override
    public Question restore(LearningItem item, QuestionContent content, LanguagePair languages) {
        return new FlashcardQuestion(type(), item, content);
    }
}
