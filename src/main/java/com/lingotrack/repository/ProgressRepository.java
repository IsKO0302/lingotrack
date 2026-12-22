package com.lingotrack.repository;

import com.lingotrack.domain.LeitnerShelf;
import com.lingotrack.domain.WordCounts;
import com.lingotrack.learning.Accuracy;
import com.lingotrack.learning.SessionOverview;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;

/** Read-only numbers for the dashboard and the review plan. */
public interface ProgressRepository {

    WordCounts countWords(long trackId);

    LeitnerShelf findShelf(long trackId);

    /** "Category id → words" without archived words. Categories without words are missing. */
    Map<Long, Integer> countWordsByCategory(long trackId);

    /** Dates of known words that are not archived and come back before this moment. */
    List<Instant> findDueDates(long trackId, Instant before);

    /** Archived words count too, otherwise the archive would reset the daily limit. */
    int countIntroducedSince(long trackId, Instant moment);

    /** Days without answers are missing. */
    Map<LocalDate, Integer> countAnswersByDay(long trackId, LocalDate from);

    /** Days with at least one answer in any track. */
    Set<LocalDate> findStudyDays();

    Accuracy findQuizAccuracy(long trackId);

    OptionalDouble findAverageAnswerSeconds(long trackId);

    int countCompletedSessions(long trackId);

    /** Finished sessions, the latest first. */
    List<SessionOverview> findLastSessions(long trackId, int limit);
}
