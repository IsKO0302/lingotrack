package com.lingotrack.grammar;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * One pass through the exercises of a lesson.
 *
 * @param finishedAt null while the attempt goes on
 */
public record GrammarAttempt(long id, long trackId, String lessonId, int contentVersion, Instant startedAt,
                             Instant finishedAt, List<AttemptAnswer> answers) {

    public GrammarAttempt {
        Objects.requireNonNull(lessonId, "lessonId");
        Objects.requireNonNull(startedAt, "startedAt");
        answers = List.copyOf(answers);
    }

    public boolean isFinished() {
        return finishedAt != null;
    }

    public int correct() {
        return (int) answers.stream().filter(AttemptAnswer::correct).count();
    }

    public Optional<AttemptAnswer> answerTo(String exerciseId) {
        return answers.stream().filter(answer -> answer.exerciseId().equals(exerciseId)).findFirst();
    }

    /** The first exercise of the lesson without an answer: where the attempt goes on. */
    public Optional<GrammarExercise> nextIn(GrammarLesson lesson) {
        return lesson.exercises().stream().filter(exercise -> answerTo(exercise.id()).isEmpty()).findFirst();
    }
}
