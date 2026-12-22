package com.lingotrack.grammar;

import com.lingotrack.domain.CefrLevel;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A short optional test that recommends a level. It asks the choice tasks of every second lesson of each level, so
 * every level is checked with the same number of questions and on different topics.
 */
public final class PlacementTest {

    /** A level counts as known when this part of its questions is right. */
    static final double KNOWN = 0.75;

    private PlacementTest() {
    }

    public static List<GrammarExercise> questions(GrammarCourse course) {
        List<GrammarExercise> questions = new ArrayList<>();
        for (CefrLevel level : course.levels()) {
            List<GrammarLesson> lessons = course.lessonsOf(level);
            for (int i = 1; i < lessons.size(); i += 2) {
                firstChoice(lessons.get(i)).ifPresent(questions::add);
            }
        }
        return List.copyOf(questions);
    }

    private static Optional<GrammarExercise> firstChoice(GrammarLesson lesson) {
        return lesson.exercises().stream().filter(exercise -> exercise.type() == ExerciseType.CHOICE).findFirst();
    }

    /**
     * The first level that is not known yet; the last level if all are known.
     *
     * @param answers exercise id → whether the answer was right
     */
    public static PlacementResult score(GrammarCourse course, Map<String, Boolean> answers, Instant now) {
        List<GrammarExercise> questions = questions(course);
        CefrLevel recommended = null;
        for (CefrLevel level : course.levels()) {
            List<GrammarExercise> ofLevel = questions.stream()
                    .filter(question -> levelOf(course, question) == level).toList();
            long right = ofLevel.stream().filter(question -> answers.getOrDefault(question.id(), false)).count();
            if (recommended == null && right < Math.ceil(ofLevel.size() * KNOWN)) {
                recommended = level;
            }
        }
        int correct = (int) questions.stream().filter(question -> answers.getOrDefault(question.id(), false)).count();
        return new PlacementResult(recommended == null ? course.levels().getLast() : recommended, correct,
                questions.size(), now);
    }

    private static CefrLevel levelOf(GrammarCourse course, GrammarExercise question) {
        return course.lessons().stream()
                .filter(lesson -> lesson.exercises().contains(question))
                .findFirst().orElseThrow().level();
    }
}
