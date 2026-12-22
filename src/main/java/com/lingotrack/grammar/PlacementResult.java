package com.lingotrack.grammar;

import com.lingotrack.domain.CefrLevel;
import java.time.Instant;
import java.util.Objects;

/** The outcome of the placement test: a recommendation, the user still chooses the level. */
public record PlacementResult(CefrLevel recommended, int correct, int total, Instant takenAt) {

    public PlacementResult {
        Objects.requireNonNull(recommended, "recommended");
        Objects.requireNonNull(takenAt, "takenAt");
        if (total < 1 || correct < 0 || correct > total) {
            throw new IllegalArgumentException("Impossible placement result " + correct + "/" + total);
        }
    }
}
