package com.lingotrack.review;

import com.lingotrack.domain.ReviewState;
import java.time.ZonedDateTime;

/** Decides when a word is shown again. */
public interface ReviewSchedulingStrategy {

    /** @param now with the time zone of the user, because days start at the local midnight */
    ReviewState next(ReviewState current, Rating rating, ZonedDateTime now);
}
