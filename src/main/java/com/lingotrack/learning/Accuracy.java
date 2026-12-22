package com.lingotrack.learning;

import java.util.OptionalInt;

/** Share of correct quiz answers. Flashcards do not count: there the users rate themselves. */
public record Accuracy(int answered, int correct) {

    private static final int ENOUGH_ANSWERS = 10;

    public Accuracy {
        if (correct < 0 || correct > answered) {
            throw new IllegalArgumentException("Impossible accuracy: " + correct + " of " + answered);
        }
    }

    /** Empty while there are too few answers to say anything. Rounded down: 100% means no mistakes at all. */
    public OptionalInt percent() {
        return answered < ENOUGH_ANSWERS
                ? OptionalInt.empty()
                : OptionalInt.of(100 * correct / answered);
    }
}
