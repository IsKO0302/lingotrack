package com.lingotrack.domain;

import java.util.Map;

/** How many words of a track have each status. */
public record WordCounts(int fresh, int learning, int mastered, int archived) {

    public static WordCounts of(Map<LearningStatus, Integer> counts) {
        return new WordCounts(
                counts.getOrDefault(LearningStatus.NEW, 0),
                counts.getOrDefault(LearningStatus.LEARNING, 0),
                counts.getOrDefault(LearningStatus.MASTERED, 0),
                counts.getOrDefault(LearningStatus.ARCHIVED, 0));
    }

    /** The vocabulary without its archive. */
    public int total() {
        return fresh + learning + mastered;
    }
}
