package com.lingotrack.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.DatabaseTest;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LeitnerShelf;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.domain.WordCounts;
import com.lingotrack.learning.Accuracy;
import com.lingotrack.learning.DayActivity;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.SessionOverview;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.learning.SessionType;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Every number is checked against answers that were really given through the services. */
class ProgressServiceTest extends DatabaseTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 19);

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private LearningTrackService tracks;

    @Autowired
    private VocabularyService vocabulary;

    @Autowired
    private StudySessionService sessions;

    @Autowired
    private ProgressService progress;

    private long turkish;
    private long english;

    @BeforeEach
    void createTracksWithWords() {
        english = onboarding.start(new ProfileDetails("Test", "ru", Theme.LIGHT),
                new TrackDetails("İngilizce", "", new LanguagePair("ru", "en"), TrackGoals.DEFAULT), false).id();
        turkish = tracks.create(
                new TrackDetails("Türkçe", "", new LanguagePair("ru", "tr"), new TrackGoals(3, 4))).id();
        IntStream.rangeClosed(1, 6).forEach(i -> add(turkish, "kelime" + i));
        add(english, "word");
    }

    @Test
    void newProgramShowsZerosAndNoDebts() {
        Dashboard dashboard = progress.getDashboard(turkish);

        assertThat(dashboard.overview().words()).isEqualTo(new WordCounts(6, 0, 0, 0));
        assertThat(dashboard.overview().ready()).isZero();
        assertThat(dashboard.overview().answeredToday()).isZero();
        assertThat(dashboard.streak()).isZero();
        assertThat(dashboard.accuracy().percent()).isEmpty();
        assertThat(dashboard.completedSessions()).isZero();
        assertThat(dashboard.week()).hasSize(7).allMatch(day -> day.answers() == 0);
        assertThat(dashboard.lastSessions()).isEmpty();
    }

    @Test
    void wordsAreCountedByTheirStatus() {
        practise(turkish, PracticeMode.FLASHCARDS, 2, "GOOD");
        vocabulary.archive(add(turkish, "arşiv"));
        jdbc.sql("UPDATE review_progress SET box = 5, mastered_at = introduced_at WHERE introduced_at IS NOT NULL "
                + "AND vocabulary_item_id = (SELECT MIN(id) FROM vocabulary_items WHERE term = 'kelime1')").update();

        WordCounts words = progress.getDashboard(turkish).overview().words();

        assertThat(words).isEqualTo(new WordCounts(4, 1, 1, 1));
        assertThat(words.total()).isEqualTo(6);
    }

    @Test
    void goalCountsEveryAnswerOfThisTrackToday() {
        practise(turkish, PracticeMode.FLASHCARDS, 1, "GOOD");
        practise(turkish, PracticeMode.TYPE_TRANSLATION, 1, "неверно");
        practise(english, PracticeMode.FLASHCARDS, 1, "GOOD");
        assertThat(progress.getDashboard(turkish).overview().answeredToday()).isEqualTo(2);
        assertThat(progress.getDashboard(turkish).overview().isGoalReached()).isFalse();

        practise(turkish, PracticeMode.FLASHCARDS, 1, "AGAIN");

        assertThat(progress.getDashboard(turkish).overview().isGoalReached()).isTrue();
        clock.move(Duration.ofDays(1));
        assertThat(progress.getDashboard(turkish).overview().answeredToday()).isZero();
    }

    @Test
    void streakIsCommonForAllTracks() {
        practise(turkish, PracticeMode.FLASHCARDS, 1, "GOOD");
        clock.move(Duration.ofDays(1));
        practise(english, PracticeMode.FLASHCARDS, 1, "GOOD");
        clock.move(Duration.ofDays(1));

        assertThat(progress.getDashboard(turkish).streak()).isEqualTo(2);

        clock.move(Duration.ofDays(1));
        assertThat(progress.getDashboard(turkish).streak()).isZero();
    }

    @Test
    void weekShowsEveryDayWithItsAnswers() {
        practise(turkish, PracticeMode.FLASHCARDS, 3, "GOOD");
        clock.move(Duration.ofDays(2));
        practise(turkish, PracticeMode.FLASHCARDS, 1, "GOOD");

        List<DayActivity> week = progress.getDashboard(turkish).week();

        assertThat(week).extracting(DayActivity::answers).containsExactly(0, 0, 0, 0, 3, 0, 1);
        assertThat(week.getLast().day()).isEqualTo(TODAY.plusDays(2));
    }

    @Test
    void accuracyIgnoresFlashcards() {
        practise(turkish, PracticeMode.FLASHCARDS, 6, "AGAIN");
        practise(turkish, PracticeMode.TYPE_TRANSLATION, 6, "x");
        practise(turkish, PracticeMode.TYPE_TRANSLATION, 4, "неверно");

        Accuracy accuracy = progress.getDashboard(turkish).accuracy();

        assertThat(accuracy).isEqualTo(new Accuracy(10, 6));
        assertThat(accuracy.percent()).hasValue(60);
    }

    @Test
    void lastSessionsAreListedFromTheNewest() {
        practise(turkish, PracticeMode.FLASHCARDS, 2, "AGAIN");
        IntStream.range(0, 4).forEach(i -> practise(turkish, PracticeMode.FLASHCARDS, 1, "GOOD"));
        practise(turkish, PracticeMode.TYPE_TRANSLATION, 3, "x");
        sessions.start(turkish, PracticeMode.FLASHCARDS, WordSelection.of(WordSource.ALL, 5));

        Dashboard dashboard = progress.getDashboard(turkish);

        assertThat(dashboard.completedSessions()).isEqualTo(6);
        assertThat(dashboard.lastSessions()).hasSize(5);
        SessionOverview latest = dashboard.lastSessions().getFirst();
        assertThat(latest.session().type()).isEqualTo(SessionType.QUIZ);
        assertThat(latest.answered()).isEqualTo(3);
        assertThat(latest.correct()).isEqualTo(3);
    }

    @Test
    void tracksDoNotShareTheirStatistics() {
        practise(turkish, PracticeMode.TYPE_TRANSLATION, 2, "x");
        practise(english, PracticeMode.TYPE_TRANSLATION, 1, "неверно");

        Dashboard first = progress.getDashboard(turkish);
        Dashboard second = progress.getDashboard(english);

        assertThat(first.accuracy()).isEqualTo(new Accuracy(2, 2));
        assertThat(second.accuracy()).isEqualTo(new Accuracy(1, 0));
        assertThat(first.completedSessions()).isEqualTo(1);
        assertThat(first.lastSessions()).extracting(SessionOverview::answered).containsExactly(2);
        assertThat(second.lastSessions()).extracting(SessionOverview::answered).containsExactly(1);
        assertThat(first.week()).extracting(DayActivity::answers).endsWith(0, 2);
        assertThat(progress.getReviewPlan(turkish).newWords()).isEqualTo(2);
        assertThat(progress.getReviewPlan(turkish).schedule().nextDays()).startsWith(0, 2);
    }

    @Test
    void shelfShowsWordsByBox() {
        assertThat(progress.getShelf(turkish)).isEqualTo(new LeitnerShelf(6, List.of(0, 0, 0, 0, 0)));

        practise(turkish, PracticeMode.FLASHCARDS, 1, "EASY");
        assertThat(progress.getShelf(turkish)).isEqualTo(new LeitnerShelf(5, List.of(0, 0, 1, 0, 0)));

        long known = vocabulary.search(turkish, VocabularyFilter.ALL).items().stream()
                .filter(entry -> !entry.item().review().isNew()).findFirst().orElseThrow().item().id();
        vocabulary.archive(known);
        assertThat(progress.getShelf(turkish)).isEqualTo(new LeitnerShelf(5, List.of(0, 0, 0, 0, 0)));
        assertThat(progress.getShelf(english)).isEqualTo(new LeitnerShelf(1, List.of(0, 0, 0, 0, 0)));
    }

    @Test
    void historyIsLongerThanTheDashboard() {
        IntStream.range(0, 7).forEach(i -> practise(turkish, PracticeMode.FLASHCARDS, 1, "AGAIN"));

        assertThat(progress.getDashboard(turkish).lastSessions()).hasSize(5);
        assertThat(progress.getHistory(turkish, 20)).hasSize(7)
                .extracting(overview -> overview.session().id()).isSortedAccordingTo(Comparator.reverseOrder());
        assertThat(progress.getHistory(english, 20)).isEmpty();
    }

    /** In Istanbul the new day starts at 21:00 UTC. */
    @Test
    void dayChangesAtTheLocalMidnight() {
        clock.setTo(Instant.parse("2026-12-19T20:30:00Z"));
        practise(turkish, PracticeMode.FLASHCARDS, 2, "GOOD");
        assertThat(progress.getDashboard(turkish).overview().answeredToday()).isEqualTo(2);
        assertThat(progress.getReviewPlan(turkish).newWords()).isEqualTo(2);

        clock.setTo(Instant.parse("2026-12-19T21:30:00Z"));

        assertThat(progress.getDashboard(turkish).overview().answeredToday()).isZero();
        assertThat(progress.getDashboard(turkish).week().getLast().day()).isEqualTo(TODAY.plusDays(1));
        assertThat(progress.getDashboard(turkish).streak()).isEqualTo(1);
        assertThat(progress.getReviewPlan(turkish).newWords()).isEqualTo(4);
    }

    // ---------- review plan

    @Test
    void archivedWordLeavesThePlanButUsesTheLimitOfTheDay() {
        practise(turkish, PracticeMode.FLASHCARDS, 2, "AGAIN");
        clock.move(Duration.ofMinutes(10));
        assertThat(progress.getReviewPlan(turkish).schedule().ready()).isEqualTo(2);

        vocabulary.search(turkish, VocabularyFilter.ALL).items().stream()
                .filter(entry -> !entry.item().review().isNew())
                .forEach(entry -> vocabulary.archive(entry.item().id()));

        assertThat(progress.getReviewPlan(turkish).schedule().untilTonight()).isZero();
        assertThat(progress.getReviewPlan(turkish).newWords()).isEqualTo(2);
    }

    @Test
    void planSeparatesReviewsFromNewWords() {
        ReviewPlan before = progress.getReviewPlan(turkish);
        assertThat(before.schedule().untilTonight()).isZero();
        assertThat(before.newWords()).isEqualTo(4);

        practise(turkish, PracticeMode.FLASHCARDS, 1, "AGAIN");
        practise(turkish, PracticeMode.FLASHCARDS, 2, "GOOD");

        ReviewPlan after = progress.getReviewPlan(turkish);
        assertThat(after.schedule().untilTonight()).isPositive();
        assertThat(after.newWords()).isEqualTo(4 - known(turkish));
    }

    @Test
    void wordsComeBackOnTheirDays() {
        practise(turkish, PracticeMode.FLASHCARDS, 2, "GOOD");

        assertThat(progress.getReviewPlan(turkish).schedule().nextDays()).containsExactly(0, 2, 0, 0, 0, 0, 0);

        clock.move(Duration.ofDays(3));
        assertThat(progress.getReviewPlan(turkish).schedule().overdue()).isEqualTo(2);
        assertThat(progress.getReviewPlan(turkish).schedule().ready()).isEqualTo(2);
    }

    /** Until there are answers the plan counts with ten seconds, later with the real speed. */
    @Test
    void timeIsEstimatedFromRealAnswers() {
        assertThat(progress.getReviewPlan(turkish).minutes()).isEqualTo(1);

        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, WordSelection.of(WordSource.ALL, 1)).session().id();
        clock.move(Duration.ofSeconds(60));
        sessions.answer(id, 1, "GOOD");

        assertThat(progress.getReviewPlan(turkish).newWords()).isEqualTo(3);
        assertThat(progress.getReviewPlan(turkish).minutes()).isEqualTo(3);
    }

    @Test
    void everyTrackHasItsOwnNumbers() {
        practise(turkish, PracticeMode.FLASHCARDS, 2, "AGAIN");
        clock.move(Duration.ofMinutes(10));

        List<TrackOverview> overviews = progress.getTracks();

        assertThat(overviews).extracting(overview -> overview.track().id()).containsExactly(english, turkish);
        assertThat(overviews).extracting(TrackOverview::ready).containsExactly(0, 2);
        assertThat(overviews).extracting(overview -> overview.words().total()).containsExactly(1, 6);
        assertThat(overviews).extracting(TrackOverview::answeredToday).containsExactly(0, 2);
    }

    private long add(long track, String term) {
        return vocabulary.create(track, ItemDraft.word(null, ItemDetails.of(term, "x"))).id();
    }

    /** Gives the same answer to several questions of one session. */
    private void practise(long track, PracticeMode mode, int questions, String answer) {
        StartedSession started = sessions.start(track, mode, WordSelection.of(WordSource.ALL, questions));
        for (SessionStep step : started.steps()) {
            sessions.answer(started.session().id(), step.position(), answer);
        }
        sessions.finish(started.session().id());
    }

    private int known(long track) {
        WordCounts words = progress.getDashboard(track).overview().words();
        return words.learning() + words.mastered();
    }
}
