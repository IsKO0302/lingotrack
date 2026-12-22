package com.lingotrack.domain;

import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import java.time.Instant;
import java.util.Objects;

/**
 * A language pair the user studies. The object never changes: every action returns a new one.
 *
 * @param archivedAt null while the track is not in the archive
 */
public record LearningTrack(long id, TrackDetails details, boolean active, Instant createdAt, Instant archivedAt) {

    /** An archived track that is active at the same time cannot exist. */
    public LearningTrack {
        Objects.requireNonNull(details, "details");
        Objects.requireNonNull(createdAt, "createdAt");
        if (active && archivedAt != null) {
            throw new BusinessRuleException(BusinessError.TRACK_ARCHIVED);
        }
    }

    public boolean isArchived() {
        return archivedAt != null;
    }

    public LearningTrack withDetails(TrackDetails changed) {
        if (isArchived()) {
            throw new BusinessRuleException(BusinessError.TRACK_ARCHIVED);
        }
        return new LearningTrack(id, changed, active, createdAt, null);
    }

    public LearningTrack activate() {
        return new LearningTrack(id, details, true, createdAt, archivedAt);
    }

    public LearningTrack deactivate() {
        return new LearningTrack(id, details, false, createdAt, archivedAt);
    }

    public LearningTrack archive(Instant now) {
        return isArchived() ? this : new LearningTrack(id, details, false, createdAt, now);
    }

    public LearningTrack restore() {
        return new LearningTrack(id, details, active, createdAt, null);
    }
}
