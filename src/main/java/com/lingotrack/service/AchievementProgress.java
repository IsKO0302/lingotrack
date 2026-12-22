package com.lingotrack.service;

import com.lingotrack.domain.Achievement;
import java.time.Instant;

/**
 * How close the user is to an achievement.
 *
 * @param earnedAt null until it is earned. An earned achievement stays even if the value falls later.
 */
public record AchievementProgress(Achievement achievement, int value, Instant earnedAt) {

    public boolean isEarned() {
        return earnedAt != null;
    }

    /** 0.0 at the start, 1.0 when the threshold is reached. */
    public double share() {
        return isEarned() ? 1 : Math.min(1, (double) value / achievement.threshold());
    }
}
