package com.lingotrack.domain;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.exception.BusinessError;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LearningTrackTest {

    private static final Instant CREATED = Instant.parse("2026-12-01T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-19T10:00:00Z");
    private static final TrackDetails DETAILS =
            new TrackDetails("Türkçe", "", new LanguagePair("ru", "tr"), TrackGoals.DEFAULT);

    private final LearningTrack active = new LearningTrack(1, DETAILS, true, CREATED, null);

    @Test
    void archivedTrackCannotBeActive() {
        assertRule(BusinessError.TRACK_ARCHIVED, () -> new LearningTrack(1, DETAILS, true, CREATED, NOW));
        assertRule(BusinessError.TRACK_ARCHIVED, () -> active.archive(NOW).activate());
    }

    @Test
    void archivingTurnsActivityOffAndKeepsTheOriginalUnchanged() {
        LearningTrack archived = active.archive(NOW);

        assertThat(archived.isArchived()).isTrue();
        assertThat(archived.active()).isFalse();
        assertThat(archived.archivedAt()).isEqualTo(NOW);
        assertThat(active.isArchived()).isFalse();
        assertThat(active.active()).isTrue();
    }

    @Test
    void secondArchivingKeepsTheFirstDate() {
        assertThat(active.archive(CREATED).archive(NOW).archivedAt()).isEqualTo(CREATED);
    }

    @Test
    void restoredTrackIsNotActiveYet() {
        LearningTrack restored = active.archive(NOW).restore();

        assertThat(restored.isArchived()).isFalse();
        assertThat(restored.active()).isFalse();
        assertThat(restored.activate().active()).isTrue();
    }

    @Test
    void archivedTrackCannotBeEdited() {
        assertRule(BusinessError.TRACK_ARCHIVED, () -> active.archive(NOW).withDetails(DETAILS));
    }
}
