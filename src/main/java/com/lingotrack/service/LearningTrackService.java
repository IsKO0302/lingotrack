package com.lingotrack.service;

import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.exception.NotFoundException;
import com.lingotrack.repository.LearningTrackRepository;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Learning tracks. After the first start exactly one track is active. */
@Service
public class LearningTrackService {

    private final LearningTrackRepository tracks;
    private final LanguageService languages;
    private final Clock clock;

    LearningTrackService(LearningTrackRepository tracks, LanguageService languages, Clock clock) {
        this.tracks = tracks;
        this.languages = languages;
        this.clock = clock;
    }

    /** All tracks including archived ones, the oldest first. */
    public List<LearningTrack> findAll() {
        return tracks.findAll();
    }

    public LearningTrack get(long id) {
        return tracks.findById(id).orElseThrow(() -> new NotFoundException("No learning track with id " + id));
    }

    /** The track, if its words may be changed now. An archived track has to be restored first. */
    LearningTrack requireEditable(long id) {
        LearningTrack track = get(id);
        if (track.isArchived()) {
            throw new BusinessRuleException(BusinessError.TRACK_ARCHIVED);
        }
        return track;
    }

    public Optional<LearningTrack> findActive() {
        return tracks.findActive();
    }

    /** An empty track may change its languages or be deleted, any other track may not. */
    public boolean isEmpty(long id) {
        return tracks.isEmpty(id);
    }

    /** Text for the name field of a new track: "Rusça → Türkçe". */
    public String suggestName(LanguagePair pair) {
        return languages.requireSupported(pair.source()).turkishName()
                + " → " + languages.requireSupported(pair.target()).turkishName();
    }

    /** The new track becomes active at once: the user is going to add words to it. */
    @Transactional
    public LearningTrack create(TrackDetails details) {
        requireAvailable(details.languages());
        deactivateCurrent();
        return tracks.insertActive(details, clock.instant());
    }

    @Transactional
    public LearningTrack update(long id, TrackDetails details) {
        LearningTrack track = get(id);
        LearningTrack changed = track.withDetails(details);
        if (!details.languages().equals(track.details().languages())) {
            requireEmpty(id, BusinessError.TRACK_LANGUAGES_LOCKED);
            requireAvailable(details.languages());
        }
        tracks.update(changed);
        return changed;
    }

    @Transactional
    public LearningTrack activate(long id) {
        LearningTrack activated = get(id).activate();
        deactivateCurrent();
        tracks.update(activated);
        return activated;
    }

    /** Words and history stay. If the track was active, the oldest remaining one becomes active. */
    @Transactional
    public LearningTrack archive(long id) {
        LearningTrack track = get(id);
        handOverActivity(track);
        LearningTrack archived = track.archive(clock.instant());
        tracks.update(archived);
        return archived;
    }

    @Transactional
    public LearningTrack restore(long id) {
        LearningTrack restored = get(id).restore();
        tracks.update(restored);
        return restored;
    }

    /** Only an empty track can be deleted, so learning history is never lost. */
    @Transactional
    public void delete(long id) {
        LearningTrack track = get(id);
        requireEmpty(id, BusinessError.TRACK_NOT_EMPTY);
        handOverActivity(track);
        tracks.delete(id);
    }

    private void deactivateCurrent() {
        tracks.findActive().ifPresent(current -> tracks.update(current.deactivate()));
    }

    /** Makes another track active before this one leaves. */
    private void handOverActivity(LearningTrack leaving) {
        if (!leaving.active()) {
            return;
        }
        LearningTrack next = tracks.findAll().stream()
                .filter(track -> !track.isArchived() && track.id() != leaving.id())
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException(BusinessError.TRACK_LAST_ONE));
        tracks.update(leaving.deactivate());
        tracks.update(next.activate());
    }

    private void requireEmpty(long id, BusinessError error) {
        if (!tracks.isEmpty(id)) {
            throw new BusinessRuleException(error);
        }
    }

    /** Both languages are supported and no other track uses this pair. */
    private void requireAvailable(LanguagePair pair) {
        languages.requireSupported(pair.source());
        languages.requireSupported(pair.target());
        tracks.findByLanguages(pair).ifPresent(existing -> {
            throw new BusinessRuleException(existing.isArchived()
                    ? BusinessError.TRACK_PAIR_ARCHIVED
                    : BusinessError.TRACK_PAIR_EXISTS);
        });
    }
}
