package com.lingotrack.repository;

import com.lingotrack.grammar.AttemptAnswer;
import com.lingotrack.grammar.CourseState;
import com.lingotrack.grammar.GrammarAttempt;
import com.lingotrack.grammar.LessonProgress;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/** Grammar progress of the tracks. The lessons themselves are not in the database. */
public interface GrammarProgressRepository {

    Optional<CourseState> findState(long trackId);

    /** Creates the state of the track or replaces it. */
    void saveState(CourseState state);

    /** Lesson id → progress, only lessons with at least one finished attempt. */
    Map<String, LessonProgress> findProgress(long trackId);

    void saveProgress(long trackId, LessonProgress progress);

    GrammarAttempt startAttempt(long trackId, String lessonId, int contentVersion, Instant startedAt);

    Optional<GrammarAttempt> findAttempt(long id);

    /** The attempt of the lesson that was started and not finished, if there is one. */
    Optional<GrammarAttempt> findOpenAttempt(long trackId, String lessonId);

    /** The newest finished attempt of the track: its last grammar activity. */
    Optional<GrammarAttempt> findLastFinished(long trackId);

    /** Returns false if the exercise already has an answer in this attempt: the first one stays. */
    boolean saveAnswer(long attemptId, AttemptAnswer answer);

    void finishAttempt(long attemptId, int correct, int total, Instant finishedAt);
}
