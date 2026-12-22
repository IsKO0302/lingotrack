package com.lingotrack.service;

import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.WordCounts;

/**
 * Numbers on the card of a track.
 *
 * @param ready         known words that can be reviewed right now
 * @param answeredToday progress towards the daily goal
 */
public record TrackOverview(LearningTrack track, WordCounts words, int ready, int answeredToday) {

    public boolean isGoalReached() {
        return answeredToday >= track.details().goals().dailyAnswers();
    }
}
