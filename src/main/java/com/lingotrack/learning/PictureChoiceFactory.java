package com.lingotrack.learning;

import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Four options, where either the question or the options are pictures. The steps are the same for both kinds,
 * a subclass only says which side of the word is asked and which one is offered.
 */
abstract class PictureChoiceFactory implements QuestionFactory {

    private static final int MIN_WRONG_ANSWERS = 2;
    private static final int MAX_WRONG_ANSWERS = 3;

    /** The text or the key of the picture that is asked. */
    protected abstract String promptOf(ItemDetails details);

    /** The text or the key of the picture that is offered. */
    protected abstract String optionOf(ItemDetails details);

    @Override
    public final Optional<Question> create(LearningItem item, QuestionContext context) {
        if (item.details().image() == null) {
            return Optional.empty();
        }
        List<LearningItem> others = context.wordsWithOtherPictures(item, MAX_WRONG_ANSWERS);
        if (others.size() < MIN_WRONG_ANSWERS) {
            return Optional.empty();
        }
        List<String> options = new ArrayList<>(others.stream().map(other -> optionOf(other.details())).toList());
        options.add(optionOf(item.details()));
        Collections.shuffle(options, context.random());
        QuestionContent content = new QuestionContent(
                context.direction(), promptOf(item.details()), "", optionOf(item.details()), options);
        return Optional.of(restore(item, content, context.languages()));
    }

    @Override
    public final Question restore(LearningItem item, QuestionContent content, LanguagePair languages) {
        return new MultipleChoiceQuestion(type(), item, content);
    }
}
