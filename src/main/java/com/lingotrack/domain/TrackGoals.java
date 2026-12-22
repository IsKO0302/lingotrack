package com.lingotrack.domain;

import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;

/** How many answers a day the user wants to give and how many new words to meet. */
public record TrackGoals(int dailyAnswers, int dailyNewWords) {

    public static final TrackGoals DEFAULT = new TrackGoals(10, 10);

    private static final int MAX_DAILY_ANSWERS = 200;
    private static final int MAX_DAILY_NEW_WORDS = 100;

    public TrackGoals {
        if (dailyAnswers < 1 || dailyAnswers > MAX_DAILY_ANSWERS) {
            throw new BusinessRuleException(BusinessError.TRACK_DAILY_GOAL_INVALID);
        }
        if (dailyNewWords < 0 || dailyNewWords > MAX_DAILY_NEW_WORDS) {
            throw new BusinessRuleException(BusinessError.TRACK_NEW_WORD_LIMIT_INVALID);
        }
    }
}
