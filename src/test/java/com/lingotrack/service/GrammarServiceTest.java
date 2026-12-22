package com.lingotrack.service;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.DatabaseTest;
import com.lingotrack.domain.CefrLevel;
import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.grammar.ExerciseType;
import com.lingotrack.grammar.GrammarAttempt;
import com.lingotrack.grammar.GrammarExercise;
import com.lingotrack.grammar.GrammarLesson;
import com.lingotrack.grammar.LessonProgress;
import com.lingotrack.grammar.PlacementResult;
import com.lingotrack.grammar.Verdict;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Grammar progress on a real database: it is saved at once, survives a restart and belongs to one track. */
class GrammarServiceTest extends DatabaseTest {

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private LearningTrackService tracks;

    @Autowired
    private ProfileService profiles;

    @Autowired
    private GrammarService grammar;

    private long turkish;
    private GrammarLesson first;

    @BeforeEach
    void createTrack() {
        turkish = onboarding.start(new ProfileDetails("Test", "ru", Theme.LIGHT),
                new TrackDetails("Türkçe", "", new LanguagePair("ru", "tr"), new TrackGoals(10, 2)), false).id();
        first = grammar.requireCourse(turkish).lessons().getFirst();
    }

    @Test
    void courseFollowsTheLanguageOfTheTrack() {
        assertThat(grammar.requireCourse(turkish).language()).isEqualTo("tr");
        assertThat(grammar.state(turkish)).isEmpty();
        assertThat(grammar.summary(turkish)).hasValueSatisfying(summary -> {
            assertThat(summary.started()).isFalse();
            assertThat(summary.next()).contains(first);
            assertThat(summary.percent()).isZero();
        });
    }

    @Test
    void languageWithoutACourseSaysSo() {
        long german = tracks.create(new TrackDetails("Deutsch", "", new LanguagePair("ru", "de"),
                new TrackGoals(10, 2))).id();

        assertThat(grammar.courseOf(german)).isEmpty();
        assertThat(grammar.summary(german)).isEmpty();
        assertRule(BusinessError.GRAMMAR_UNAVAILABLE, () -> grammar.begin(german, CefrLevel.A1));
    }

    @Test
    void startFromZeroRecommendsTheFirstLesson() {
        assertThat(grammar.begin(turkish, CefrLevel.A1).nextLesson()).contains(first.id());
        assertThat(grammar.state(turkish)).hasValueSatisfying(state -> assertThat(state.startLevel())
                .isEqualTo(CefrLevel.A1));
    }

    @Test
    void explanationsAreInTheInterfaceLanguageWhenTheCourseHasIt() {
        assertThat(grammar.explanationLanguage(turkish)).as("Turkish is not explained in Turkish").isEqualTo("ru");

        profiles.update(new ProfileDetails("Test", "ru", Theme.LIGHT, InterfaceLanguage.EN, false));

        assertThat(grammar.explanationLanguage(turkish)).isEqualTo("en");
    }

    @Test
    void answersAreSavedAtOnceAndThePracticeGoesOnAfterARestart() {
        GrammarAttempt attempt = grammar.practise(turkish, first.id());
        GrammarExercise one = first.exercises().get(0);
        GrammarExercise two = first.exercises().get(1);

        Verdict right = grammar.answer(attempt.id(), one.id(), one.answers().getFirst());
        Verdict wrong = grammar.answer(attempt.id(), two.id(), "yanlış");

        assertThat(right.correct()).isTrue();
        assertThat(wrong.correct()).isFalse();
        assertThat(wrong.expected()).isEqualTo(two.answers().getFirst());
        assertThat(grammar.answer(attempt.id(), two.id(), two.answers().getFirst()).correct())
                .as("the first answer stays").isFalse();

        GrammarAttempt again = grammar.practise(turkish, first.id());

        assertThat(again.id()).isEqualTo(attempt.id());
        assertThat(again.nextIn(first)).contains(first.exercises().get(2));
        assertThat(again.correct()).isEqualTo(1);
    }

    @Test
    void finishedPracticeIsKeptAndTheNextLessonIsRecommended() {
        grammar.begin(turkish, CefrLevel.A1);
        LessonProgress progress = passAll(first);

        assertThat(progress.isCompleted()).isTrue();
        assertThat(progress.bestPercent()).isEqualTo(100);
        assertThat(grammar.plan(turkish).of(first).attempts()).isEqualTo(1);
        assertThat(grammar.state(turkish)).hasValueSatisfying(state -> {
            assertThat(state.lastLesson()).contains(first.id());
            assertThat(state.nextLesson()).isEqualTo(grammar.plan(turkish).next().map(GrammarLesson::id));
        });
        assertThat(grammar.summary(turkish)).hasValueSatisfying(summary -> {
            assertThat(summary.completedLessons()).isEqualTo(1);
            assertThat(summary.lastActive()).contains(NOW);
        });
    }

    @Test
    void anotherAttemptKeepsTheBestResult() {
        passAll(first);
        clock.move(Duration.ofHours(1));
        GrammarAttempt second = grammar.practise(turkish, first.id());

        LessonProgress after = grammar.finish(second.id());

        assertThat(after.attempts()).isEqualTo(2);
        assertThat(after.lastCorrect()).isZero();
        assertThat(after.bestPercent()).isEqualTo(100);
        assertThat(after.isCompleted()).isTrue();
        assertThat(after.needsReview()).isTrue();
        assertRule(BusinessError.GRAMMAR_ATTEMPT_FINISHED, () -> grammar.answer(second.id(),
                first.exercises().getFirst().id(), "x"));
    }

    @Test
    void everyTrackHasItsOwnGrammarProgress() {
        long fromEnglish = tracks.create(new TrackDetails("Turkish", "", new LanguagePair("en", "tr"),
                new TrackGoals(10, 2))).id();

        passAll(first);

        assertThat(grammar.plan(turkish).of(first).isCompleted()).isTrue();
        assertThat(grammar.plan(fromEnglish).of(first).isStarted()).isFalse();
        assertThat(grammar.openAttempt(fromEnglish, first.id())).isEmpty();
    }

    @Test
    void trackWithGrammarHistoryIsNotEmpty() {
        assertThat(tracks.isEmpty(turkish)).isTrue();

        grammar.practise(turkish, first.id());

        assertThat(tracks.isEmpty(turkish)).isFalse();
    }

    @Test
    void placementOnlyRecommendsTheLevelStaysTheUsersChoice() {
        grammar.begin(turkish, CefrLevel.A1);
        Map<String, String> answers = new HashMap<>();
        List<GrammarExercise> questions = grammar.placementQuestions(turkish);
        questions.forEach(question -> answers.put(question.id(), question.answers().getFirst()));

        PlacementResult result = grammar.placement(turkish, answers);

        assertThat(questions).allMatch(question -> question.type() == ExerciseType.CHOICE);
        assertThat(result.correct()).isEqualTo(questions.size());
        assertThat(grammar.state(turkish)).hasValueSatisfying(state -> {
            assertThat(state.placement()).contains(result);
            assertThat(state.startLevel()).isEqualTo(CefrLevel.A1);
        });
    }

    @Test
    void unknownLessonIsRefused() {
        assertRule(BusinessError.GRAMMAR_LESSON_UNKNOWN, () -> grammar.practise(turkish, "tr.a1.nothing"));
    }

    private LessonProgress passAll(GrammarLesson lesson) {
        GrammarAttempt attempt = grammar.practise(turkish, lesson.id());
        lesson.exercises().forEach(exercise -> grammar.answer(attempt.id(), exercise.id(),
                exercise.answers().getFirst()));
        return grammar.finish(attempt.id());
    }
}
