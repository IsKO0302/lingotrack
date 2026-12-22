package com.lingotrack.service;

import com.lingotrack.domain.CefrLevel;
import com.lingotrack.grammar.ExerciseType;
import com.lingotrack.grammar.GrammarCourse;
import com.lingotrack.grammar.GrammarExample;
import com.lingotrack.grammar.GrammarExercise;
import com.lingotrack.grammar.GrammarLesson;
import com.lingotrack.grammar.GrammarMistake;
import com.lingotrack.grammar.GrammarTable;
import com.lingotrack.grammar.LocalizedLines;
import com.lingotrack.grammar.LocalizedText;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Reads a grammar course from the JSON files in "grammar/&lt;language&gt;". The file "course.json" lists the lessons in
 * the order of learning, every lesson has its own file. Unknown keys are refused: a typing mistake in a key would
 * otherwise quietly lose a part of a lesson.
 */
final class GrammarContentReader {

    private static final Set<String> COURSE_KEYS = Set.of("language", "version", "explainedIn", "instructions",
            "lessons");
    private static final Set<String> LESSON_KEYS = Set.of("id", "level", "title", "goal", "explanation", "pattern",
            "table", "examples", "steps", "mistakes", "summary", "requires", "exercises");
    private static final Set<String> EXERCISE_KEYS = Set.of("type", "text", "cue", "source", "options", "answers",
            "anyOrder", "hint", "why");

    private final ObjectMapper json = new ObjectMapper();

    GrammarCourse read(String language) {
        String folder = "/grammar/" + language + "/";
        JsonNode course = tree(folder + "course.json");
        allowOnly(course, COURSE_KEYS, folder + "course.json");
        List<String> explainedIn = strings(course.get("explainedIn"));
        List<GrammarLesson> lessons = new ArrayList<>();
        Map<CefrLevel, Integer> numbers = new EnumMap<>(CefrLevel.class);
        for (JsonNode file : course.get("lessons")) {
            String name = folder + file.asString();
            try {
                lessons.add(lesson(tree(name), explainedIn, numbers));
            } catch (RuntimeException e) {
                throw new IllegalStateException("Grammar lesson " + name + ": " + e.getMessage(), e);
            }
        }
        Map<ExerciseType, LocalizedText> instructions = new EnumMap<>(ExerciseType.class);
        course.get("instructions").properties().forEach(entry ->
                instructions.put(ExerciseType.valueOf(entry.getKey().toUpperCase(Locale.ROOT)), text(entry.getValue())));
        return new GrammarCourse(course.get("language").asString(), course.get("version").asInt(), explainedIn,
                lessons, instructions);
    }

    private GrammarLesson lesson(JsonNode node, List<String> explainedIn, Map<CefrLevel, Integer> numbers) {
        allowOnly(node, LESSON_KEYS, node.path("id").asString());
        String id = node.get("id").asString();
        CefrLevel level = CefrLevel.valueOf(node.get("level").asString());
        int number = numbers.merge(level, 1, Integer::sum);
        List<GrammarExample> examples = new ArrayList<>();
        for (JsonNode example : node.get("examples")) {
            examples.add(new GrammarExample(example.get("text").asString(), translations(example, explainedIn)));
        }
        List<GrammarMistake> mistakes = new ArrayList<>();
        for (JsonNode mistake : node.get("mistakes")) {
            mistakes.add(new GrammarMistake(mistake.get("wrong").asString(), mistake.get("right").asString(),
                    translations(mistake, explainedIn)));
        }
        List<GrammarExercise> exercises = new ArrayList<>();
        for (JsonNode exercise : node.get("exercises")) {
            exercises.add(exercise(id + "." + (exercises.size() + 1), exercise));
        }
        return new GrammarLesson(id, level, number, text(node.get("title")), text(node.get("goal")),
                lines(node.get("explanation")), text(node.get("pattern")), table(node.get("table")), examples,
                lines(node.get("steps")), mistakes, text(node.get("summary")), strings(node.get("requires")),
                exercises);
    }

    private GrammarExercise exercise(String id, JsonNode node) {
        allowOnly(node, EXERCISE_KEYS, id);
        ExerciseType type = ExerciseType.valueOf(node.get("type").asString().toUpperCase(Locale.ROOT));
        return new GrammarExercise(id, type, node.path("text").asString(""), optionalText(node.get("cue")),
                optionalText(node.get("source")), strings(node.get("options")), strings(node.get("answers")),
                node.path("anyOrder").asBoolean(false), text(node.get("hint")), text(node.get("why")));
    }

    private static Optional<GrammarTable> table(JsonNode node) {
        if (node == null) {
            return Optional.empty();
        }
        List<List<LocalizedText>> rows = new ArrayList<>();
        for (JsonNode row : node.get("rows")) {
            List<LocalizedText> cells = new ArrayList<>();
            row.forEach(cell -> cells.add(cell.isString() ? LocalizedText.same(cell.asString()) : text(cell)));
            rows.add(cells);
        }
        return Optional.of(new GrammarTable(lines(node.get("columns")), rows));
    }

    /** The translations of an example or the reasons of a mistake: one key for each language of the course. */
    private static LocalizedText translations(JsonNode node, List<String> explainedIn) {
        Map<String, String> byLanguage = new LinkedHashMap<>();
        explainedIn.forEach(language -> byLanguage.put(language, required(node, language).asString()));
        return new LocalizedText(byLanguage);
    }

    private static LocalizedText text(JsonNode node) {
        if (node == null || !node.isObject()) {
            throw new IllegalArgumentException("A text in several languages is missing: " + node);
        }
        Map<String, String> byLanguage = new LinkedHashMap<>();
        node.properties().forEach(entry -> byLanguage.put(entry.getKey(), entry.getValue().asString()));
        return new LocalizedText(byLanguage);
    }

    private static LocalizedText optionalText(JsonNode node) {
        return node == null ? null : text(node);
    }

    private static LocalizedLines lines(JsonNode node) {
        if (node == null || !node.isObject()) {
            throw new IllegalArgumentException("Lines in several languages are missing: " + node);
        }
        Map<String, List<String>> byLanguage = new LinkedHashMap<>();
        node.properties().forEach(entry -> byLanguage.put(entry.getKey(), strings(entry.getValue())));
        return new LocalizedLines(byLanguage);
    }

    private static List<String> strings(JsonNode node) {
        List<String> values = new ArrayList<>();
        if (node != null) {
            node.forEach(value -> values.add(value.asString()));
        }
        return values;
    }

    private static JsonNode required(JsonNode node, String key) {
        JsonNode value = node.get(key);
        if (value == null || value.asString("").isBlank()) {
            throw new IllegalArgumentException("\"" + key + "\" is missing in " + node);
        }
        return value;
    }

    private static void allowOnly(JsonNode node, Set<String> keys, String where) {
        node.propertyNames().forEach(key -> {
            if (!keys.contains(key)) {
                throw new IllegalArgumentException("Unknown key \"" + key + "\" in " + where);
            }
        });
    }

    private JsonNode tree(String resource) {
        try (InputStream file = GrammarContentReader.class.getResourceAsStream(resource)) {
            if (file == null) {
                throw new IllegalStateException("No grammar file " + resource);
            }
            return json.readTree(file);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + resource, e);
        }
    }
}
