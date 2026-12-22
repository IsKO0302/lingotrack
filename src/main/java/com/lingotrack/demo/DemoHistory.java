package com.lingotrack.demo;

import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import com.lingotrack.service.AchievementService;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.OnboardingService;
import com.lingotrack.service.ProfileService;
import com.lingotrack.service.ProgressService;
import com.lingotrack.service.ReviewPlan;
import com.lingotrack.service.StartedSession;
import com.lingotrack.service.StudySessionService;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Random;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Four weeks of study by an imaginary learner, so that every screen has something to show in a presentation.
 * Nothing is written to the tables directly: the real services do the work, only their clock stands in the past.
 */
@Component
@Profile(DemoConfig.DEMO)
public class DemoHistory {

    private static final String LEARNER = "Deniz";
    /** The last nine days without a break are the streak. Today is left for the presentation. */
    private static final List<Integer> STUDY_DAYS_AGO = List.of(26, 25, 23, 20, 18, 15, 12, 9, 8, 7, 6, 5, 4, 3, 2, 1);
    private static final LocalTime STUDY_TIME = LocalTime.of(19, 30);
    private static final Duration TIME_PER_ANSWER = Duration.ofSeconds(8);
    private static final int CARDS = 8;
    private static final int QUIZ_QUESTIONS = 5;
    private static final int QUIZ_EVERY_DAYS = 2;
    private static final int OTHER_LANGUAGES_EVERY_DAYS = 3;
    private static final long SEED = 2026;

    private final OnboardingService onboarding;
    private final ProfileService profiles;
    private final LearningTrackService tracks;
    private final ProgressService progress;
    private final StudySessionService sessions;
    private final AchievementService achievements;
    private final DemoClock clock;

    DemoHistory(OnboardingService onboarding, ProfileService profiles, LearningTrackService tracks,
                ProgressService progress, StudySessionService sessions, AchievementService achievements,
                DemoClock clock) {
        this.onboarding = onboarding;
        this.profiles = profiles;
        this.tracks = tracks;
        this.progress = progress;
        this.sessions = sessions;
        this.achievements = achievements;
        this.clock = clock;
    }

    /** Writes the history once. A database that already has a profile stays as it is. */
    @Transactional
    public void writeIfEmpty() {
        if (profiles.find().isPresent()) {
            return;
        }
        ZonedDateTime now = ZonedDateTime.now(clock);
        try {
            write(now);
        } finally {
            clock.returnToNow();
        }
    }

    private void write(ZonedDateTime now) {
        DemoLearner learner = new DemoLearner(new Random(SEED));
        clock.goTo(evening(now, STUDY_DAYS_AGO.getFirst()));
        LearningTrack main = onboarding.startDemo(new ProfileDetails(LEARNER, "tr", Theme.LIGHT));
        List<LearningTrack> others = tracks.findAll().stream().filter(track -> track.id() != main.id()).toList();
        for (int daysAgo : STUDY_DAYS_AGO) {
            clock.goTo(evening(now, daysAgo));
            study(main, PracticeMode.FLASHCARDS, CARDS, learner);
            if (daysAgo % QUIZ_EVERY_DAYS == 0) {
                study(main, PracticeMode.MIXED, QUIZ_QUESTIONS, learner);
            }
            if (daysAgo % OTHER_LANGUAGES_EVERY_DAYS == 0) {
                others.forEach(track -> study(track, PracticeMode.VISUAL_REVIEW, CARDS, learner));
            }
            achievements.collectNew();
        }
    }

    private void study(LearningTrack track, PracticeMode mode, int size, DemoLearner learner) {
        StartedSession started = sessions.start(track.id(), mode, WordSelection.of(sourceFor(track), size));
        for (SessionStep step : started.steps()) {
            clock.move(TIME_PER_ANSWER);
            sessions.answer(started.session().id(), step.position(), learner.answer(step));
        }
        sessions.finish(started.session().id());
    }

    /** The plan of a day can be empty, the whole vocabulary cannot. */
    private WordSource sourceFor(LearningTrack track) {
        ReviewPlan plan = progress.getReviewPlan(track.id());
        return plan.schedule().ready() + plan.newWords() > 0 ? WordSource.TODAY : WordSource.ALL;
    }

    private static Instant evening(ZonedDateTime now, int daysAgo) {
        return now.toLocalDate().minusDays(daysAgo).atTime(STUDY_TIME).atZone(now.getZone()).toInstant();
    }
}
