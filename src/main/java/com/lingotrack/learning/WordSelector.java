package com.lingotrack.learning;

import com.lingotrack.domain.LearningItem;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

/** Finds the words for a session and puts the most urgent ones first. */
public final class WordSelector {

    private enum Urgency { DUE, WAITING, NEW }

    private final List<LearningItem> vocabulary;
    private final Instant now;

    /**
     * @param vocabulary all words of the track, archived ones are ignored
     * @param random     mixes the words that are not due yet, otherwise every quiz would ask the same ones
     */
    public WordSelector(List<LearningItem> vocabulary, Instant now, RandomGenerator random) {
        this.now = now;
        List<LearningItem> words = new ArrayList<>(vocabulary);
        words.removeIf(LearningItem::isArchived);
        Collections.shuffle(words, random);
        words.sort(Comparator.comparing(this::urgencyOf)
                .thenComparing(this::dateOrNever)
                .thenComparing(word -> urgencyOf(word) == Urgency.WAITING ? 0 : word.id()));
        this.vocabulary = List.copyOf(words);
    }

    /** Words to review, then as many new ones as the daily limit still allows. */
    public List<LearningItem> forToday(int newWordsLeft) {
        return Stream.concat(
                vocabulary.stream().filter(word -> urgencyOf(word) == Urgency.DUE),
                vocabulary.stream().filter(word -> urgencyOf(word) == Urgency.NEW).limit(newWordsLeft)).toList();
    }

    public List<LearningItem> all() {
        return vocabulary;
    }

    public List<LearningItem> ofCategory(long categoryId) {
        return vocabulary.stream()
                .filter(word -> word.details().categoryId() != null && word.details().categoryId() == categoryId)
                .toList();
    }

    public List<LearningItem> favorites() {
        return vocabulary.stream().filter(word -> word.details().favorite()).toList();
    }

    public List<LearningItem> withIds(Set<Long> ids) {
        return vocabulary.stream().filter(word -> ids.contains(word.id())).toList();
    }

    private Urgency urgencyOf(LearningItem word) {
        if (word.review().isNew()) {
            return Urgency.NEW;
        }
        return word.review().dueAt().isAfter(now) ? Urgency.WAITING : Urgency.DUE;
    }

    /** Waiting words keep their random order, the others go by date. */
    private Instant dateOrNever(LearningItem word) {
        return urgencyOf(word) == Urgency.WAITING ? Instant.MAX : word.review().dueAt();
    }
}
