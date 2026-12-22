package com.lingotrack.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * What the application itself knows about a saved word.
 *
 * @param id         0 until the word is saved
 * @param archivedAt null while the word is not in the archive
 */
public record ItemMetadata(long id, long trackId, Instant createdAt, Instant updatedAt, Instant archivedAt) {

    public ItemMetadata {
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    static ItemMetadata forNewItem(long trackId, Instant now) {
        return new ItemMetadata(0, trackId, now, now, null);
    }

    ItemMetadata withId(long newId) {
        return new ItemMetadata(newId, trackId, createdAt, updatedAt, archivedAt);
    }

    ItemMetadata updatedAt(Instant now) {
        return new ItemMetadata(id, trackId, createdAt, now, archivedAt);
    }

    ItemMetadata archivedAt(Instant momentOrNull) {
        return new ItemMetadata(id, trackId, createdAt, updatedAt, momentOrNull);
    }
}
