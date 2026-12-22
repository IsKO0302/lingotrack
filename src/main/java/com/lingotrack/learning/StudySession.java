package com.lingotrack.learning;

import java.time.Instant;
import java.util.Objects;

/**
 * One round of flashcards or of a quiz.
 *
 * @param completedAt null while the session is running
 */
public record StudySession(long id, long trackId, SessionType type, Instant startedAt, Instant completedAt) {

    public StudySession {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(startedAt, "startedAt");
    }

    public boolean isCompleted() {
        return completedAt != null;
    }
}
