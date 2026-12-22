package com.lingotrack.grammar;

import com.lingotrack.domain.CefrLevel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Small lessons and courses for the tests of the rules. Explained in English and Russian. */
final class Lessons {

    static final LocalizedText TEXT = new LocalizedText(Map.of("en", "text", "ru", "текст"));
    static final LocalizedLines LINES = new LocalizedLines(Map.of("en", List.of("one"), "ru", List.of("один")));

    private Lessons() {
    }

    static GrammarExercise choice(String id, String text, String answer, String... options) {
        return new GrammarExercise(id, ExerciseType.CHOICE, text, null, null, Arrays.asList(options),
                List.of(answer), false, TEXT, TEXT);
    }

    static GrammarExercise typed(String id, ExerciseType type, String text, boolean anyOrder, String... answers) {
        return new GrammarExercise(id, type, text, null, type == ExerciseType.TRANSLATE ? TEXT : null, List.of(),
                Arrays.asList(answers), anyOrder, TEXT, TEXT);
    }

    static List<GrammarExercise> allKinds(String lessonId) {
        return List.of(
                choice(lessonId + ".1", "Kitap___ masada.", "lar", "lar", "ler"),
                typed(lessonId + ".2", ExerciseType.FILL, "Ev___ büyük.", false, "ler"),
                typed(lessonId + ".3", ExerciseType.BUILD, "", false, "Ben her gün kitap okuyorum."),
                typed(lessonId + ".4", ExerciseType.CORRECT, "Evlar büyük.", false, "Evler büyük."),
                typed(lessonId + ".5", ExerciseType.TRANSLATE, "", true, "Kitap okuyorum.", "Ben kitap okuyorum."));
    }

    static GrammarLesson lesson(String id, CefrLevel level, int number, String... requires) {
        List<GrammarExample> examples = List.of(new GrammarExample("Evler.", TEXT), new GrammarExample("Kitaplar.", TEXT),
                new GrammarExample("Kediler.", TEXT));
        return new GrammarLesson(id, level, number, TEXT, TEXT, LINES, TEXT, Optional.empty(), examples, LINES,
                List.of(new GrammarMistake("evlar", "evler", TEXT)), TEXT, List.of(requires), allKinds(id));
    }

    /** Two lessons on each of the four levels: "tr.a1.l1", "tr.a1.l2", "tr.a2.l1" … */
    static GrammarCourse course() {
        List<GrammarLesson> lessons = new ArrayList<>();
        for (CefrLevel level : List.of(CefrLevel.A1, CefrLevel.A2, CefrLevel.B1, CefrLevel.B2)) {
            String prefix = "tr." + level.name().toLowerCase() + ".";
            lessons.add(lesson(prefix + "l1", level, 1));
            lessons.add(lesson(prefix + "l2", level, 2));
        }
        Map<ExerciseType, LocalizedText> instructions = new EnumMap<>(ExerciseType.class);
        for (ExerciseType type : ExerciseType.values()) {
            instructions.put(type, TEXT);
        }
        return new GrammarCourse("tr", 1, List.of("en", "ru"), lessons, instructions);
    }
}
