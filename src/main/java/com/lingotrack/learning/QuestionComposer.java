package com.lingotrack.learning;

import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

/** Turns words into questions. It knows the factories only by their common interface. */
public class QuestionComposer {

    private final Map<QuestionType, QuestionFactory> factories;
    private final RandomGenerator random;

    public QuestionComposer(List<QuestionFactory> factories, RandomGenerator random) {
        this.factories = factories.stream()
                .collect(Collectors.toUnmodifiableMap(QuestionFactory::type, Function.identity()));
        this.random = random;
    }

    /**
     * Makes up to {@code size} questions, at most one for each word. Words that do not suit the mode are skipped.
     *
     * @param words      words to ask, the most important first
     * @param vocabulary all words of the track, wrong options are taken from them
     */
    public List<Question> compose(PracticeMode mode, List<LearningItem> words, int size,
                                  List<LearningItem> vocabulary, LanguagePair languages) {
        List<Question> questions = new ArrayList<>();
        for (LearningItem word : words) {
            if (questions.size() == size) {
                break;
            }
            composeOne(mode, questions.size(), word, vocabulary, languages).ifPresent(questions::add);
        }
        return List.copyOf(questions);
    }

    /** Whether at least one word suits the mode. */
    public boolean isAvailable(PracticeMode mode, List<LearningItem> vocabulary, LanguagePair languages) {
        return !compose(mode, vocabulary, 1, vocabulary, languages).isEmpty();
    }

    public Question restore(QuestionType type, LearningItem item, QuestionContent content, LanguagePair languages) {
        return factoryOf(type).restore(item, content, languages);
    }

    /** Takes the first part of the mode that works for this word. */
    private Optional<Question> composeOne(PracticeMode mode, int number, LearningItem word,
                                          List<LearningItem> vocabulary, LanguagePair languages) {
        List<PracticeMode> parts = mode.parts();
        int start = mode.takesTurns() ? number : 0;
        for (int i = 0; i < parts.size(); i++) {
            PracticeMode part = parts.get((start + i) % parts.size());
            QuestionContext context = new QuestionContext(part.direction(), languages, vocabulary, random);
            Optional<Question> question = factoryOf(part.questionType()).create(word, context);
            if (question.isPresent()) {
                return question;
            }
        }
        return Optional.empty();
    }

    private QuestionFactory factoryOf(QuestionType type) {
        return Optional.ofNullable(factories.get(type))
                .orElseThrow(() -> new IllegalStateException("No factory for questions of type " + type));
    }
}
