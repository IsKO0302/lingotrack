package com.lingotrack.review;

import com.lingotrack.domain.ReviewState;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;

/**
 * The Leitner system: a remembered word moves to a higher box and returns later, a forgotten one starts again.
 * An answer given before the date is due changes nothing, unless the word was forgotten.
 */
public class LeitnerReviewStrategy implements ReviewSchedulingStrategy {

    private final List<Integer> daysByBox;
    private final Duration againDelay;

    /** @param daysByBox interval of every box, the first one first */
    public LeitnerReviewStrategy(List<Integer> daysByBox, Duration againDelay) {
        if (daysByBox.size() != ReviewState.LAST_BOX || daysByBox.stream().anyMatch(days -> days < 1)) {
            throw new IllegalArgumentException("Every box needs an interval of at least one day: " + daysByBox);
        }
        if (againDelay.isNegative()) {
            throw new IllegalArgumentException("The delay after AGAIN cannot be negative: " + againDelay);
        }
        this.daysByBox = List.copyOf(daysByBox);
        this.againDelay = againDelay;
    }

    @Override
    public ReviewState next(ReviewState current, Rating rating, ZonedDateTime now) {
        Instant moment = now.toInstant();
        Instant introducedAt = current.isNew() ? moment : current.introducedAt();
        if (rating == Rating.AGAIN) {
            return new ReviewState(ReviewState.FIRST_BOX, moment.plus(againDelay), introducedAt, null);
        }
        if (isTooEarly(current, moment)) {
            return current;
        }
        if (rating == Rating.HARD) {
            int halfInterval = Math.max(1, daysOf(current.box()) / 2);
            return new ReviewState(current.box(), startOfDay(now, halfInterval), introducedAt, current.masteredAt());
        }
        int box = Math.min(ReviewState.LAST_BOX, current.box() + (rating == Rating.EASY ? 2 : 1));
        return new ReviewState(box, startOfDay(now, daysOf(box)), introducedAt, masteredAt(current, moment));
    }

    private static boolean isTooEarly(ReviewState current, Instant moment) {
        return !current.isNew() && current.dueAt().isAfter(moment);
    }

    /** A word is learned when it is remembered once more in the last box. */
    private static Instant masteredAt(ReviewState current, Instant moment) {
        if (current.masteredAt() != null) {
            return current.masteredAt();
        }
        return current.box() == ReviewState.LAST_BOX ? moment : null;
    }

    private int daysOf(int box) {
        return daysByBox.get(box - 1);
    }

    /** A word answered in the evening is ready in the morning, not at the same evening hour. */
    private static Instant startOfDay(ZonedDateTime now, int daysLater) {
        return now.toLocalDate().plusDays(daysLater).atStartOfDay(now.getZone()).toInstant();
    }
}
