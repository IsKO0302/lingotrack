package com.lingotrack.grammar;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.CefrLevel;
import com.lingotrack.service.GrammarCatalog;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

/**
 * Checks the real lessons that come with the program, not test copies: every course is complete, and every task has a
 * right answer that the checker accepts and wrong options that it refuses.
 */
class GrammarContentTest {

    private static final List<String> LANGUAGES = GrammarCatalog.LANGUAGES;
    private static final List<CefrLevel> LEVELS = List.of(CefrLevel.A1, CefrLevel.A2, CefrLevel.B1, CefrLevel.B2);
    private static final int LESSONS_PER_LEVEL = 8;
    private static final GrammarCatalog CATALOG = new GrammarCatalog();

    private static GrammarCourse course(String language) {
        return CATALOG.courseOf(language).orElseThrow();
    }

    private static Stream<GrammarExercise> exercises(GrammarCourse course) {
        return course.lessons().stream().flatMap(lesson -> lesson.exercises().stream());
    }

    @ParameterizedTest
    @FieldSource("LANGUAGES")
    void everyLevelFromA1ToB2HasEightLessons(String language) {
        GrammarCourse course = course(language);

        assertThat(course.levels()).containsExactlyElementsOf(LEVELS);
        LEVELS.forEach(level -> assertThat(course.lessonsOf(level)).as(language + " " + level)
                .hasSize(LESSONS_PER_LEVEL));
    }

    @ParameterizedTest
    @FieldSource("LANGUAGES")
    void courseIsExplainedInTheOtherTwoLanguages(String language) {
        List<String> others = LANGUAGES.stream().filter(other -> !other.equals(language)).toList();

        assertThat(course(language).explainedIn()).containsExactlyInAnyOrderElementsOf(others);
    }

    @ParameterizedTest
    @FieldSource("LANGUAGES")
    void titlesDoNotRepeatSoNoLessonIsCopied(String language) {
        GrammarCourse course = course(language);
        String explaining = course.explainedIn().getFirst();

        List<String> titles = course.lessons().stream().map(lesson -> lesson.title().in(explaining)).toList();

        assertThat(titles).doesNotHaveDuplicates();
    }

    @ParameterizedTest
    @FieldSource("LANGUAGES")
    void everyWrittenAnswerIsAcceptedByTheChecker(String language) {
        List<String> refused = new ArrayList<>();
        exercises(course(language)).forEach(exercise -> exercise.answers().stream()
                .filter(answer -> !AnswerChecker.accepts(exercise, answer, language))
                .forEach(answer -> refused.add(exercise.id() + ": " + answer)));

        assertThat(refused).isEmpty();
    }

    @ParameterizedTest
    @FieldSource("LANGUAGES")
    void wrongOptionsAndTheWrongSentenceAreRefused(String language) {
        List<String> accepted = new ArrayList<>();
        exercises(course(language)).forEach(exercise -> {
            List<String> wrong = switch (exercise.type()) {
                case CHOICE -> exercise.options().stream().filter(option -> !exercise.answers().contains(option))
                        .toList();
                case CORRECT -> List.of(exercise.text());
                default -> List.of();
            };
            wrong.stream().filter(answer -> AnswerChecker.accepts(exercise, answer, language))
                    .forEach(answer -> accepted.add(exercise.id() + ": " + answer));
        });

        assertThat(accepted).as("a wrong answer would count as right, so the task is disputed").isEmpty();
    }

    @ParameterizedTest
    @FieldSource("LANGUAGES")
    void wordPiecesPutInTheRightOrderGiveARightAnswer(String language) {
        exercises(course(language)).filter(exercise -> exercise.type() == ExerciseType.BUILD).forEach(exercise -> {
            String built = String.join(" ", GrammarExercise.words(exercise.answers().getFirst()));

            assertThat(AnswerChecker.accepts(exercise, built, language)).as(exercise.id()).isTrue();
            assertThat(exercise.pieces()).containsExactlyInAnyOrderElementsOf(
                    GrammarExercise.words(exercise.answers().getFirst()));
        });
    }

    @ParameterizedTest
    @FieldSource("LANGUAGES")
    void everyTaskCanBeExplainedInEveryExplanationLanguage(String language) {
        GrammarCourse course = course(language);
        List<String> missing = new ArrayList<>();
        exercises(course).forEach(exercise -> course.explainedIn().forEach(explaining -> {
            boolean complete = exercise.hint().has(explaining) && exercise.why().has(explaining)
                    && (exercise.cue() == null || exercise.cue().has(explaining))
                    && (exercise.source() == null || exercise.source().has(explaining));
            if (!complete) {
                missing.add(exercise.id() + " " + explaining);
            }
        }));

        assertThat(missing).isEmpty();
    }

    @ParameterizedTest
    @FieldSource("LANGUAGES")
    void placementTestAsksFourQuestionsFromEachLevel(String language) {
        List<GrammarExercise> questions = PlacementTest.questions(course(language));

        assertThat(questions).hasSize(LEVELS.size() * 4)
                .allMatch(question -> question.type() == ExerciseType.CHOICE);
    }

    @ParameterizedTest
    @FieldSource("LANGUAGES")
    void everyLessonFileIsPartOfTheCourse(String language) throws IOException {
        GrammarCourse course = course(language);
        try (Stream<Path> files = Files.list(Path.of("src/main/resources/grammar", language))) {
            long lessonFiles = files.filter(file -> !file.getFileName().toString().equals("course.json")).count();

            assertThat(lessonFiles).isEqualTo(course.lessons().size());
        }
    }

    @ParameterizedTest
    @FieldSource("LANGUAGES")
    void exerciseIdsAreUniqueAcrossAllCourses(String language) {
        Set<String> seen = new HashSet<>();
        LANGUAGES.forEach(each -> exercises(course(each)).forEach(exercise -> seen.add(exercise.id())));

        long total = LANGUAGES.stream().mapToLong(each -> exercises(course(each)).count()).sum();
        assertThat(seen).hasSize((int) total);
        assertThat(exercises(course(language)).count())
                .isGreaterThanOrEqualTo((long) LEVELS.size() * LESSONS_PER_LEVEL * GrammarLesson.MIN_EXERCISES);
    }
}
