package com.lingotrack.learning;

import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/** Four options, or three in a small vocabulary. */
public final class MultipleChoiceFactory implements QuestionFactory {

    private static final int MIN_WRONG_ANSWERS = 2;
    private static final int MAX_WRONG_ANSWERS = 3;

    @Override
    public QuestionType type() {
        return QuestionType.MULTIPLE_CHOICE;
    }

    @Override
    public Optional<Question> create(LearningItem item, QuestionContext context) {
        List<String> wrongAnswers = context.wrongAnswers(item, MAX_WRONG_ANSWERS);
        if (wrongAnswers.size() < MIN_WRONG_ANSWERS) {
            return Optional.empty();
        }
        Direction direction = context.direction();
        String answer = direction.answer(item.details());
        List<String> options = new ArrayList<>(wrongAnswers);
        options.add(answer);
        Collections.shuffle(options, context.random());
        QuestionContent content =
                new QuestionContent(direction, direction.question(item.details()), "", answer, options);
        return Optional.of(restore(item, content, context.languages()));
    }

    @Override
    public Question restore(LearningItem item, QuestionContent content, LanguagePair languages) {
        return new MultipleChoiceQuestion(type(), item, content);
    }
}
