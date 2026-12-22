package com.lingotrack.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * Where a word stands in the Leitner system. Only a review strategy produces the next state.
 *
 * @param introducedAt first answer to this word, null for a new word
 * @param masteredAt   when the word was learned, null until then
 */
public record ReviewState(int box, Instant dueAt, Instant introducedAt, Instant masteredAt) {

    public static final int FIRST_BOX = 1;
    public static final int LAST_BOX = 5;

    public ReviewState {
        if (box < FIRST_BOX || box > LAST_BOX) {
            throw new IllegalArgumentException("Box must be from 1 to 5, but was " + box);
        }
        Objects.requireNonNull(dueAt, "dueAt");
        if (masteredAt != null && introducedAt == null) {
            throw new IllegalArgumentException("A word cannot be mastered before it was introduced");
        }
    }

    /** State of a word that has just been added. */
    public static ReviewState fresh(Instant now) {
        return new ReviewState(FIRST_BOX, now, null, null);
    }

    public boolean isNew() {
        return introducedAt == null;
    }

    public LearningStatus status() {
        if (masteredAt != null) {
            return LearningStatus.MASTERED;
        }
        return isNew() ? LearningStatus.NEW : LearningStatus.LEARNING;
    }
}
