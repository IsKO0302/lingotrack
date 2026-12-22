package com.lingotrack.repository;

import com.lingotrack.domain.Achievement;
import com.lingotrack.domain.AchievementMetric;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public interface AchievementRepository {

    /** All conditions in the order of the migration: related ones together, the easiest first. */
    List<Achievement> findAll();

    /** "Code → when it was earned". */
    Map<String, Instant> findEarned();

    void insertEarned(String code, Instant moment);

    /**
     * The value of a metric over all tracks.
     *
     * @throws IllegalArgumentException for STREAK: days in a row are counted in Java
     */
    int count(AchievementMetric metric);
}
