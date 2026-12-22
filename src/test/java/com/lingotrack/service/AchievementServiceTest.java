package com.lingotrack.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.DatabaseTest;
import com.lingotrack.domain.Achievement;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import com.lingotrack.review.Rating;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class AchievementServiceTest extends DatabaseTest {

    @Autowired
    private AchievementService achievements;

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private StudySessionService sessions;

    private LearningTrack track;

    @BeforeEach
    void startDemo() {
        track = onboarding.startDemo(new ProfileDetails("Deniz", "tr", Theme.LIGHT));
    }

    @Test
    void readyWordsAloneGiveNothing() {
        assertThat(achievements.collectNew()).isEmpty();
        assertThat(achievements.findAll()).hasSize(12).noneMatch(AchievementProgress::isEarned);
    }

    @Test
    void newAchievementIsGivenOnce() {
        study(10, Rating.GOOD);

        assertThat(codes(achievements.collectNew())).containsExactlyInAnyOrder("FIRST_SESSION", "WORDS_10");
        assertThat(achievements.collectNew()).isEmpty();
    }

    @Test
    void halfWayIsShownAsHalf() {
        study(5, Rating.GOOD);

        AchievementProgress tenWords = find("WORDS_10");

        assertThat(tenWords.value()).isEqualTo(5);
        assertThat(tenWords.share()).isEqualTo(0.5);
        assertThat(tenWords.isEarned()).isFalse();
    }

    @Test
    void streakCountsDaysInARow() {
        for (int day = 0; day < 3; day++) {
            study(1, Rating.GOOD);
            clock.setTo(clock.instant().plus(Duration.ofDays(1)));
        }

        assertThat(codes(achievements.collectNew())).contains("STREAK_3").doesNotContain("STREAK_7");
    }

    @Test
    void earnedStreakStaysAfterAPause() {
        for (int day = 0; day < 3; day++) {
            study(1, Rating.GOOD);
            clock.setTo(clock.instant().plus(Duration.ofDays(1)));
        }
        achievements.collectNew();

        clock.setTo(clock.instant().plus(Duration.ofDays(10)));

        assertThat(find("STREAK_3").value()).isZero();
        assertThat(find("STREAK_3").isEarned()).isTrue();
        assertThat(find("STREAK_3").share()).isEqualTo(1);
    }

    private void study(int words, Rating rating) {
        StartedSession started = sessions.start(track.id(), PracticeMode.FLASHCARDS,
                WordSelection.of(WordSource.ALL, words));
        for (SessionStep step : started.steps()) {
            sessions.answer(started.session().id(), step.position(), rating.name());
        }
        sessions.finish(started.session().id());
    }

    private AchievementProgress find(String code) {
        return achievements.findAll().stream()
                .filter(one -> one.achievement().code().equals(code))
                .findFirst()
                .orElseThrow();
    }

    private static List<String> codes(List<Achievement> found) {
        return found.stream().map(Achievement::code).toList();
    }
}
