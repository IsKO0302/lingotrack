package com.lingotrack.grammar;

import com.lingotrack.domain.CefrLevel;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * One lesson: it teaches a single topic and then practises it.
 *
 * @param id       stable name that progress is saved under, for example "tr.a1.plural"
 * @param number   place of the lesson in its level, from 1
 * @param pattern  the structure of the form, for example "noun + -lar / -ler"
 * @param table    forms side by side; empty when the topic does not need one
 * @param steps    how one of the examples is built, step by step
 * @param requires ids of earlier lessons this one builds on
 */
public record GrammarLesson(String id, CefrLevel level, int number, LocalizedText title, LocalizedText goal,
                            LocalizedLines explanation, LocalizedText pattern, Optional<GrammarTable> table,
                            List<GrammarExample> examples, LocalizedLines steps, List<GrammarMistake> mistakes,
                            LocalizedText summary, List<String> requires, List<GrammarExercise> exercises) {

    public static final int MIN_EXAMPLES = 3;
    public static final int MIN_EXERCISES = 5;

    public GrammarLesson {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(level, "level");
        List.of(title, goal, explanation, pattern, steps, summary).forEach(Objects::requireNonNull);
        Objects.requireNonNull(table, "table");
        examples = List.copyOf(examples);
        mistakes = List.copyOf(mistakes);
        requires = List.copyOf(requires);
        exercises = List.copyOf(exercises);
        if (examples.size() < MIN_EXAMPLES || mistakes.isEmpty()) {
            throw new IllegalArgumentException("Lesson " + id + " needs " + MIN_EXAMPLES + " examples and a mistake");
        }
        Set<ExerciseType> kinds = exercises.stream().map(GrammarExercise::type)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(ExerciseType.class)));
        if (exercises.size() < MIN_EXERCISES || !kinds.equals(EnumSet.allOf(ExerciseType.class))) {
            throw new IllegalArgumentException("Lesson " + id + " needs " + MIN_EXERCISES
                    + " exercises of all five kinds, it has " + kinds);
        }
    }

    public Optional<GrammarExercise> exercise(String exerciseId) {
        return exercises.stream().filter(exercise -> exercise.id().equals(exerciseId)).findFirst();
    }

    /** Can the whole lesson be shown in this language? */
    public boolean isExplainedIn(String language) {
        return title.has(language) && goal.has(language) && explanation.has(language) && pattern.has(language)
                && steps.has(language) && summary.has(language)
                && examples.stream().allMatch(example -> example.translation().has(language))
                && mistakes.stream().allMatch(mistake -> mistake.why().has(language))
                && table.map(forms -> forms.columns().has(language)
                        && forms.rows().stream().flatMap(List::stream).allMatch(cell -> cell.has(language)))
                        .orElse(true)
                && exercises.stream().allMatch(exercise -> exercise.hint().has(language) && exercise.why().has(language)
                        && (exercise.cue() == null || exercise.cue().has(language))
                        && (exercise.source() == null || exercise.source().has(language)));
    }
}
