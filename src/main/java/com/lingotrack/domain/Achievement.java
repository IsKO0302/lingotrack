package com.lingotrack.domain;

/** The condition of an achievement: the metric must reach the threshold. */
public record Achievement(String code, AchievementMetric metric, int threshold) {

    public boolean isReachedWith(int value) {
        return value >= threshold;
    }
}
