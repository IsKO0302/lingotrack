package com.lingotrack.service;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lingotrack.DatabaseTest;
import com.lingotrack.domain.AppProfile;
import com.lingotrack.domain.Language;
import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** The first start, the profile and the list of languages. */
class ProfileServiceTest extends DatabaseTest {

    private static final ProfileDetails AYSE = new ProfileDetails("Ayşe Işık", "ru", Theme.LIGHT);
    private static final TrackDetails TURKISH =
            new TrackDetails("Türkçe", "", new LanguagePair("ru", "tr"), TrackGoals.DEFAULT);

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private ProfileService profiles;

    @Autowired
    private LearningTrackService tracks;

    @Autowired
    private LanguageService languages;

    @Test
    void thereIsNoProfileBeforeTheFirstStart() {
        assertThat(profiles.find()).isEmpty();
        assertThatThrownBy(() -> profiles.update(AYSE)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void firstStartSavesTheProfileAndAnActiveTrack() {
        LearningTrack track = onboarding.start(AYSE, TURKISH, false);

        assertThat(profiles.find()).contains(new AppProfile(AYSE, NOW));
        assertThat(tracks.findActive()).contains(track);
    }

    @Test
    void profileIsNotSavedWhenTheFirstTrackIsRejected() {
        TrackDetails unsupported =
                new TrackDetails("Bilinmeyen", "", new LanguagePair("ru", "zz"), TrackGoals.DEFAULT);

        assertRule(BusinessError.LANGUAGE_UNKNOWN, () -> onboarding.start(AYSE, unsupported, false));

        assertThat(profiles.find()).isEmpty();
        assertThat(tracks.findAll()).isEmpty();
    }

    @Test
    void firstStartHappensOnlyOnce() {
        onboarding.start(AYSE, TURKISH, false);

        assertRule(BusinessError.PROFILE_ALREADY_EXISTS, () -> onboarding.start(AYSE, TURKISH, false));
    }

    @Test
    void demoStartCreatesThreeTracksWithWords() {
        ProfileDetails deniz = new ProfileDetails("Deniz", "tr", Theme.LIGHT);

        LearningTrack active = onboarding.startDemo(deniz);

        assertThat(tracks.findAll()).extracting(track -> track.details().name())
                .containsExactlyInAnyOrder("Türkçe → İngilizce", "Rusça → Türkçe", "Türkçe → Rusça");
        assertThat(tracks.findActive()).contains(active);
        assertThat(active.details().languages()).isEqualTo(new LanguagePair("tr", "ru"));
        assertThat(tracks.findAll()).noneMatch(track -> tracks.isEmpty(track.id()));
        assertRule(BusinessError.PROFILE_ALREADY_EXISTS, () -> onboarding.startDemo(deniz));
    }

    @Test
    void profileCanBeChanged() {
        onboarding.start(AYSE, TURKISH, false);
        ProfileDetails changed = new ProfileDetails("Ayşe", "tr", Theme.DARK, InterfaceLanguage.EN, true);

        profiles.update(changed);

        assertThat(profiles.find()).contains(new AppProfile(changed, NOW));
    }

    @Test
    void unsupportedNativeLanguageIsRejected() {
        onboarding.start(AYSE, TURKISH, false);

        assertRule(BusinessError.LANGUAGE_UNKNOWN,
                () -> profiles.update(new ProfileDetails("Ayşe", "zz", Theme.LIGHT)));
        assertThat(profiles.find()).map(AppProfile::details).contains(AYSE);
    }

    @Test
    void languagesFollowTheTurkishAlphabet() {
        assertThat(languages.findAll()).extracting(Language::turkishName).containsExactly(
                "Almanca", "Arapça", "Fransızca", "İngilizce", "İspanyolca", "İtalyanca", "Rusça", "Türkçe");
    }
}
