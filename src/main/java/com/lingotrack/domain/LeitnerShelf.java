package com.lingotrack.domain;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * How many words stand in each box of the Leitner system. Archived words are not counted.
 *
 * @param newWords words without a single answer, they have not entered the system yet
 * @param boxes    five numbers, box 1 first
 */
public record LeitnerShelf(int newWords, List<Integer> boxes) {

    public LeitnerShelf {
        boxes = List.copyOf(boxes);
    }

    /** @param wordsByBox "box number → words", empty boxes may be missing */
    public static LeitnerShelf of(int newWords, Map<Integer, Integer> wordsByBox) {
        return new LeitnerShelf(newWords, IntStream.rangeClosed(ReviewState.FIRST_BOX, ReviewState.LAST_BOX)
                .mapToObj(box -> wordsByBox.getOrDefault(box, 0))
                .toList());
    }
}
