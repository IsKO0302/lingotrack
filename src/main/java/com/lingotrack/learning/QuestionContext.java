package com.lingotrack.learning;

import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.Variants;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.random.RandomGenerator;

/**
 * What a factory needs besides the word itself.
 *
 * @param items  all words of the track, wrong options are taken from them
 * @param random comes from outside, so tests can repeat the same order
 */
public record QuestionContext(Direction direction, LanguagePair languages, List<LearningItem> items,
                              RandomGenerator random) {

    public QuestionContext {
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(languages, "languages");
        Objects.requireNonNull(random, "random");
        items = List.copyOf(items);
    }

    /**
     * Wrong answers for this word in random order. None of them fits the question or repeats another one.
     * Words go with words and phrases with phrases while there are enough of them: the odd one out would be a hint.
     */
    List<String> wrongAnswers(LearningItem item, int limit) {
        Comparator<LearningItem> similarFirst = Comparator.comparing(candidate -> candidate.type() != item.type());
        BiPredicate<LearningItem, LearningItem> repeats = (candidate, other) -> haveCommonVariant(
                candidate, other, direction::answer, direction.answerLanguage(languages));
        return choose(item, items, similarFirst, repeats, limit).stream()
                .map(word -> direction.answer(word.details()))
                .toList();
    }

    /**
     * Words with pictures that cannot be taken for the picture of this word. Other topics come first: next to an
     * apple a door is clearly wrong, but "fruit" would be a matter of opinion.
     */
    List<LearningItem> wordsWithOtherPictures(LearningItem item, int limit) {
        List<LearningItem> candidates = items.stream()
                .filter(candidate -> candidate.details().image() != null && !haveSamePicture(candidate, item))
                .toList();
        Comparator<LearningItem> clearlyDifferentFirst = Comparator
                .comparing((LearningItem candidate) -> haveSameTopic(candidate, item))
                .thenComparing(candidate -> candidate.type() != item.type());
        return choose(item, candidates, clearlyDifferentFirst,
                (candidate, other) -> haveSamePicture(candidate, other) || meansTheSame(candidate, other), limit);
    }

    private List<LearningItem> choose(LearningItem item, List<LearningItem> from, Comparator<LearningItem> bestFirst,
                                      BiPredicate<LearningItem, LearningItem> repeats, int limit) {
        List<LearningItem> candidates = new ArrayList<>(from);
        Collections.shuffle(candidates, random);
        candidates.sort(bestFirst);
        List<LearningItem> chosen = new ArrayList<>();
        for (LearningItem candidate : candidates) {
            if (chosen.size() == limit) {
                break;
            }
            boolean repeated = chosen.stream().anyMatch(other -> repeats.test(candidate, other));
            if (!meansTheSame(item, candidate) && !repeated) {
                chosen.add(candidate);
            }
        }
        return chosen;
    }

    private static boolean haveSamePicture(LearningItem first, LearningItem second) {
        return first.details().image().equals(second.details().image());
    }

    private static boolean haveSameTopic(LearningItem first, LearningItem second) {
        Long topic = first.details().categoryId();
        return topic != null && topic.equals(second.details().categoryId());
    }

    /** Synonyms would be a second correct answer, whichever side is asked. */
    private boolean meansTheSame(LearningItem item, LearningItem other) {
        return haveCommonVariant(item, other, ItemDetails::translation, languages.sourceLocale())
                || haveCommonVariant(item, other, ItemDetails::term, languages.targetLocale());
    }

    /** A word and a phrase compare differently, so the opinion of both counts. */
    private static boolean haveCommonVariant(LearningItem first, LearningItem second,
                                             Function<ItemDetails, String> side, Locale language) {
        return acceptsAny(first, second, side, language) || acceptsAny(second, first, side, language);
    }

    private static boolean acceptsAny(LearningItem judge, LearningItem other, Function<ItemDetails, String> side,
                                      Locale language) {
        String expected = side.apply(judge.details());
        return Variants.split(side.apply(other.details())).stream()
                .anyMatch(variant -> judge.accepts(variant, expected, language));
    }
}
