package com.lingotrack.learning;

import com.lingotrack.review.Rating;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * An answer as it stays in the history.
 *
 * @param text       what the user typed, chose or rated
 * @param answeredOn the local date, so that statistics by days do not depend on the time zone of the database
 */
public record GivenAnswer(String text, Rating rating, int boxBefore, int boxAfter, int seconds,
                          Instant answeredAt, LocalDate answeredOn) {

    private static final int MAX_SECONDS = 60;

    public GivenAnswer {
        Objects.requireNonNull(rating, "rating");
        Objects.requireNonNull(answeredAt, "answeredAt");
        Objects.requireNonNull(answeredOn, "answeredOn");
        // a forgotten window must not spoil the statistics
        seconds = Math.clamp(seconds, 0, MAX_SECONDS);
    }
}
