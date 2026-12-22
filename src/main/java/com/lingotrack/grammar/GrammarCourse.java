package com.lingotrack.grammar;

import com.lingotrack.domain.CefrLevel;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The grammar of one language from A1 to B2. Lessons go in the order of learning: level by level.
 *
 * @param language     code of the language being learned, for example "tr"
 * @param version      grows when the content changes; saved with every attempt
 * @param explainedIn  languages in which every lesson is explained
 * @param instructions what to do in each kind of exercise, in the languages of the explanations
 */
public record GrammarCourse(String language, int version, List<String> explainedIn, List<GrammarLesson> lessons,
                            Map<ExerciseType, LocalizedText> instructions) {

    public GrammarCourse {
        Objects.requireNonNull(language, "language");
        explainedIn = List.copyOf(explainedIn);
        lessons = List.copyOf(lessons);
        instructions = Map.copyOf(instructions);
        if (version < 1 || explainedIn.isEmpty() || lessons.isEmpty()) {
            throw new IllegalArgumentException("Course " + language + " needs a version, languages and lessons");
        }
        checkOrder(language, lessons);
        for (GrammarLesson lesson : lessons) {
            for (String explaining : explainedIn) {
                if (!lesson.isExplainedIn(explaining)) {
                    throw new IllegalArgumentException("Lesson " + lesson.id() + " is not complete in " + explaining);
                }
            }
        }
        if (!instructions.keySet().containsAll(List.of(ExerciseType.values()))) {
            throw new IllegalArgumentException("Course " + language + " needs instructions for every kind of task");
        }
    }

    /** Ids are unique and known, levels never go back, a lesson builds only on earlier ones. */
    private static void checkOrder(String language, List<GrammarLesson> lessons) {
        Set<String> earlier = new HashSet<>();
        CefrLevel level = CefrLevel.A1;
        for (GrammarLesson lesson : lessons) {
            if (!lesson.id().startsWith(language + "." + lesson.level().name().toLowerCase() + ".")) {
                throw new IllegalArgumentException("Lesson id " + lesson.id() + " does not name its course and level");
            }
            if (lesson.level().compareTo(level) < 0 || !earlier.containsAll(lesson.requires())) {
                throw new IllegalArgumentException("Lesson " + lesson.id() + " stands before what it builds on");
            }
            if (!earlier.add(lesson.id())) {
                throw new IllegalArgumentException("Lesson id " + lesson.id() + " is used twice");
            }
            level = lesson.level();
        }
    }

    public Optional<GrammarLesson> lesson(String id) {
        return lessons.stream().filter(lesson -> lesson.id().equals(id)).findFirst();
    }

    public List<GrammarLesson> lessonsOf(CefrLevel level) {
        return lessons.stream().filter(lesson -> lesson.level() == level).toList();
    }

    /** Levels that have lessons, from the lowest. */
    public List<CefrLevel> levels() {
        return lessons.stream().map(GrammarLesson::level).distinct().toList();
    }

    public Optional<GrammarLesson> after(GrammarLesson lesson) {
        int index = lessons.indexOf(lesson);
        return index + 1 < lessons.size() ? Optional.of(lessons.get(index + 1)) : Optional.empty();
    }

    public Optional<GrammarLesson> before(GrammarLesson lesson) {
        int index = lessons.indexOf(lesson);
        return index > 0 ? Optional.of(lessons.get(index - 1)) : Optional.empty();
    }

    /**
     * The language of the explanations: the language of the interface if the course has it, otherwise the user's own
     * language, otherwise the first one the course has.
     */
    public String explanationLanguage(String interfaceLanguage, String ownLanguage) {
        if (explainedIn.contains(interfaceLanguage)) {
            return interfaceLanguage;
        }
        return explainedIn.contains(ownLanguage) ? ownLanguage : explainedIn.getFirst();
    }
}
