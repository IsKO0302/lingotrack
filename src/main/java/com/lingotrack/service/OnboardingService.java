package com.lingotrack.service;

import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The first start of the application. */
@Service
public class OnboardingService {

    /** Every language is learned from one of the two others. */
    private static final List<LanguagePair> DEMO_PAIRS = List.of(
            new LanguagePair("tr", "en"), new LanguagePair("ru", "tr"), new LanguagePair("tr", "ru"));

    private final ProfileService profiles;
    private final LearningTrackService tracks;
    private final LanguagePackService packs;

    OnboardingService(ProfileService profiles, LearningTrackService tracks, LanguagePackService packs) {
        this.profiles = profiles;
        this.tracks = tracks;
        this.packs = packs;
    }

    /**
     * A track with a full collection for each of the three languages, for a first look at the program.
     *
     * @return the Russian track, which becomes active
     */
    @Transactional
    public LearningTrack startDemo(ProfileDetails profile) {
        profiles.create(profile);
        return DEMO_PAIRS.stream()
                .map(this::createDemoTrack)
                .reduce((previous, last) -> last)
                .orElseThrow();
    }

    /** Everything is saved together or not at all: a profile without a track is useless. */
    @Transactional
    public LearningTrack start(ProfileDetails profile, TrackDetails firstTrack, boolean withReadyWords) {
        profiles.create(profile);
        LearningTrack track = tracks.create(firstTrack);
        if (withReadyWords) {
            packs.addTo(track.id());
        }
        return track;
    }

    private LearningTrack createDemoTrack(LanguagePair pair) {
        LearningTrack track = tracks.create(new TrackDetails(tracks.suggestName(pair), "", pair, TrackGoals.DEFAULT));
        packs.addTo(track.id());
        return track;
    }
}
