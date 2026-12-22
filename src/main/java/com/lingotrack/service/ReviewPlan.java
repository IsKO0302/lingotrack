package com.lingotrack.service;

import com.lingotrack.review.ReviewSchedule;

/**
 * The plan of reviews for a track.
 *
 * @param newWords new words that fit into the rest of the daily limit
 * @param minutes  estimated time for everything until tonight
 */
public record ReviewPlan(ReviewSchedule schedule, int newWords, int minutes) {
}
