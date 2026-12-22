package com.lingotrack.repository;

import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.TrackDetails;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface LearningTrackRepository {

    /** All tracks including archived ones, the oldest first. */
    List<LearningTrack> findAll();

    Optional<LearningTrack> findById(long id);

    Optional<LearningTrack> findActive();

    Optional<LearningTrack> findByLanguages(LanguagePair languages);

    /** True while the track has neither words nor answers. */
    boolean isEmpty(long id);

    /** Saves a new active track. The previous one has to be deactivated before. */
    LearningTrack insertActive(TrackDetails details, Instant createdAt);

    void update(LearningTrack track);

    /** Deletes an empty track. The database refuses if there are words or answers. */
    void delete(long id);
}
