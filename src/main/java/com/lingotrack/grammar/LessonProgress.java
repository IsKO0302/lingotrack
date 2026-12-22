package com.lingotrack.grammar;

import java.time.Instant;
import java.util.Objects;

/**
 * What the user has done with one lesson of one track. Only finished attempts count.
 *
 * @param completedAt when the lesson was passed for the first time; null while it is not
 */
public record LessonProgress(String lessonId, int attempts, int bestCorrect, int bestTotal, int lastCorrect,
                             int lastTotal, Instant completedAt, Instant lastAttemptAt) {

    /** Part of right answers needed to pass a lesson. */
    public static final double PASS = 0.7;
    /** Below this a passed lesson is still worth repeating. */
    public static final double SOLID = 0.85;

    public LessonProgress {
        Objects.requireNonNull(lessonId, "lessonId");
        if (attempts < 0 || bestCorrect > bestTotal || lastCorrect > lastTotal) {
            throw new IllegalArgumentException("Impossible progress of " + lessonId);
        }
    }

    public static LessonProgress none(String lessonId) {
        return new LessonProgress(lessonId, 0, 0, 0, 0, 0, null, null);
    }

    public static boolean passes(int correct, int total) {
        return total > 0 && correct >= Math.ceil(total * PASS);
    }

    public boolean isCompleted() {
        return completedAt != null;
    }

    public boolean isStarted() {
        return attempts > 0;
    }

    /** The last attempt failed, or the lesson was passed only just. */
    public boolean needsReview() {
        return isStarted() && (!passes(lastCorrect, lastTotal) || (isCompleted() && bestCorrect < bestTotal * SOLID));
    }

    /** A new finished attempt; the object itself does not change. */
    public LessonProgress after(int correct, int total, Instant finishedAt) {
        boolean better = attempts == 0 || (double) correct / total > (double) bestCorrect / bestTotal;
        Instant completed = completedAt == null && passes(correct, total) ? finishedAt : completedAt;
        return new LessonProgress(lessonId, attempts + 1, better ? correct : bestCorrect, better ? total : bestTotal,
                correct, total, completed, finishedAt);
    }

    public int bestPercent() {
        return bestTotal == 0 ? 0 : (int) Math.round(100.0 * bestCorrect / bestTotal);
    }
}
