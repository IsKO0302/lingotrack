package com.lingotrack.grammar;

import java.time.Instant;
import java.util.Objects;

/** An answer given in an attempt. It is saved at once, so a lesson can go on after a restart. */
public record AttemptAnswer(String exerciseId, String answer, boolean correct, Instant answeredAt) {

    public AttemptAnswer {
        Objects.requireNonNull(exerciseId, "exerciseId");
        Objects.requireNonNull(answer, "answer");
        Objects.requireNonNull(answeredAt, "answeredAt");
    }
}
