package com.lingotrack.learning;

import java.time.LocalDate;
import java.util.Set;

/** Days in a row with at least one answer. */
public final class StudyStreak {

    private StudyStreak() {
    }

    /** While today is not over, the streak of yesterday is still alive. */
    public static int count(Set<LocalDate> studyDays, LocalDate today) {
        LocalDate day = studyDays.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (studyDays.contains(day)) {
            streak++;
            day = day.minusDays(1);
        }
        return streak;
    }
}
