package com.lingotrack.grammar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.lingotrack.domain.CefrLevel;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CoursePlanTest {

    private static final Instant NOW = Instant.parse("2026-12-21T10:00:00Z");
    private static final GrammarCourse COURSE = Lessons.course();

    @Test
    void fromZeroTheFirstLessonComesFirst() {
        CoursePlan plan = new CoursePlan(COURSE, CefrLevel.A1, Map.of());

        assertThat(plan.next()).map(GrammarLesson::id).contains("tr.a1.l1");
        assertThat(plan.percent()).isZero();
        assertThat(plan.currentLevel()).isEqualTo(CefrLevel.A1);
    }

    @Test
    void chosenLevelSkipsTheLowerOnesUntilTheyAreTheOnlyOnesLeft() {
        Map<String, LessonProgress> done = Map.of(
                "tr.b1.l1", passed("tr.b1.l1"), "tr.b1.l2", passed("tr.b1.l2"),
                "tr.b2.l1", passed("tr.b2.l1"), "tr.b2.l2", passed("tr.b2.l2"));

        assertThat(new CoursePlan(COURSE, CefrLevel.B1, Map.of()).next()).map(GrammarLesson::id).contains("tr.b1.l1");
        assertThat(new CoursePlan(COURSE, CefrLevel.B1, done).next()).map(GrammarLesson::id).contains("tr.a1.l1");
        assertThat(new CoursePlan(COURSE, CefrLevel.B1, done).levelProgress(CefrLevel.B1).percent()).isEqualTo(100);
        assertThat(new CoursePlan(COURSE, CefrLevel.B1, done).percent()).isEqualTo(50);
    }

    @Test
    void courseIsFinishedWhenEveryLessonIsPassed() {
        Map<String, LessonProgress> all = COURSE.lessons().stream()
                .collect(java.util.stream.Collectors.toMap(GrammarLesson::id, lesson -> passed(lesson.id())));

        CoursePlan plan = new CoursePlan(COURSE, CefrLevel.A1, all);

        assertThat(plan.next()).isEmpty();
        assertThat(plan.currentLevel()).isEqualTo(CefrLevel.B2);
        assertThat(plan.percent()).isEqualTo(100);
    }

    @Test
    void skippedBaseIsReported() {
        GrammarLesson base = Lessons.lesson("tr.a1.base", CefrLevel.A1, 1);
        GrammarLesson advanced = Lessons.lesson("tr.b1.next", CefrLevel.B1, 1, "tr.a1.base");
        GrammarCourse course = new GrammarCourse("tr", 1, List.of("en", "ru"), List.of(base, advanced),
                Lessons.course().instructions());

        assertThat(new CoursePlan(course, CefrLevel.B1, Map.of()).missingBase(advanced)).containsExactly(base);
        assertThat(new CoursePlan(course, CefrLevel.B1, Map.of(base.id(), passed(base.id()))).missingBase(advanced))
                .isEmpty();
    }

    @Test
    void lessonCannotBuildOnALaterOne() {
        GrammarLesson early = Lessons.lesson("tr.a1.early", CefrLevel.A1, 1, "tr.a1.late");
        GrammarLesson late = Lessons.lesson("tr.a1.late", CefrLevel.A1, 2);

        assertThatIllegalArgumentException().isThrownBy(() -> new GrammarCourse("tr", 1, List.of("en"),
                List.of(early, late), Lessons.course().instructions()));
    }

    @Test
    void lessonMissingALanguageOfTheCourseIsRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> new GrammarCourse("tr", 1, List.of("en", "de"),
                Lessons.course().lessons(), Lessons.course().instructions()));
    }

    @Test
    void explanationsFollowTheInterfaceThenTheUsersOwnLanguage() {
        assertThat(COURSE.explanationLanguage("ru", "en")).isEqualTo("ru");
        assertThat(COURSE.explanationLanguage("tr", "en")).isEqualTo("en");
        assertThat(COURSE.explanationLanguage("tr", "de")).isEqualTo("en");
    }

    @Test
    void progressRemembersTheBestAndTheFirstPass() {
        Instant later = NOW.plusSeconds(60);
        LessonProgress progress = LessonProgress.none("tr.a1.l1").after(3, 6, NOW);

        assertThat(progress.isCompleted()).isFalse();
        assertThat(progress.needsReview()).isTrue();

        LessonProgress passedOnce = progress.after(5, 6, later).after(4, 6, later.plusSeconds(60));

        assertThat(passedOnce.completedAt()).isEqualTo(later);
        assertThat(passedOnce.bestPercent()).isEqualTo(83);
        assertThat(passedOnce.attempts()).isEqualTo(3);
        assertThat(passedOnce.needsReview()).as("passed only just").isTrue();
        assertThat(passedOnce.after(6, 6, later).needsReview()).isFalse();
    }

    @Test
    void placementRecommendsTheFirstLevelThatIsNotKnown() {
        List<GrammarExercise> questions = PlacementTest.questions(COURSE);
        assertThat(questions).hasSize(4).extracting(GrammarExercise::id)
                .containsExactly("tr.a1.l2.1", "tr.a2.l2.1", "tr.b1.l2.1", "tr.b2.l2.1");

        PlacementResult result = PlacementTest.score(COURSE, Map.of("tr.a1.l2.1", true, "tr.a2.l2.1", true,
                "tr.b2.l2.1", true), NOW);

        assertThat(result.recommended()).isEqualTo(CefrLevel.B1);
        assertThat(result.correct()).isEqualTo(3);
        assertThat(PlacementTest.score(COURSE, Map.of(), NOW).recommended()).isEqualTo(CefrLevel.A1);
    }

    private static LessonProgress passed(String id) {
        return LessonProgress.none(id).after(6, 6, NOW);
    }
}
