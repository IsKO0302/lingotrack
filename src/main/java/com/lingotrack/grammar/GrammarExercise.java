package com.lingotrack.grammar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * One task of a lesson.
 *
 * @param id       lesson id and the number of the task, for example "tr.a1.plural.3"
 * @param text     the sentence in the language being learned; a gap is "___". Empty for a translation
 * @param cue      a short note next to the sentence in the language of the explanations, for example "(plural)"
 * @param source   the sentence to translate, in the languages of the explanations; only for a translation
 * @param options  the forms to choose from; only for a choice
 * @param answers  every accepted answer, the best one first
 * @param anyOrder a translation may put the words in any order, because the language allows it
 * @param hint     shown when the user asks for help
 * @param why      shown after the answer: why the right form is right and the usual wrong one is wrong
 */
public record GrammarExercise(String id, ExerciseType type, String text, LocalizedText cue, LocalizedText source,
                              List<String> options, List<String> answers, boolean anyOrder, LocalizedText hint,
                              LocalizedText why) {

    public static final String GAP = "___";

    public GrammarExercise {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
        text = text == null ? "" : text;
        options = List.copyOf(options);
        answers = List.copyOf(answers);
        Objects.requireNonNull(hint, "hint");
        Objects.requireNonNull(why, "why");
        if (answers.isEmpty() || answers.stream().anyMatch(String::isBlank)) {
            throw invalid(id, "needs answers");
        }
        checkKind(id, type, text, source, options, answers);
    }

    private static void checkKind(String id, ExerciseType type, String text, LocalizedText source,
                                  List<String> options, List<String> answers) {
        switch (type) {
            case CHOICE -> {
                if (options.size() < 2 || answers.size() != 1 || !options.contains(answers.getFirst())
                        || options.stream().distinct().count() != options.size()) {
                    throw invalid(id, "needs different options and exactly one right one among them");
                }
                requireGap(id, text);
            }
            case FILL -> requireGap(id, text);
            case BUILD -> {
                if (words(answers.getFirst()).size() < 3) {
                    throw invalid(id, "needs a sentence of at least three words");
                }
            }
            case CORRECT -> {
                if (text.isBlank() || answers.contains(text)) {
                    throw invalid(id, "needs a wrong sentence that is not among the answers");
                }
            }
            case TRANSLATE -> {
                if (source == null || !text.isEmpty()) {
                    throw invalid(id, "needs a sentence to translate and no text of its own");
                }
            }
        }
    }

    private static void requireGap(String id, String text) {
        if (text.indexOf(GAP) < 0 || text.indexOf(GAP) != text.lastIndexOf(GAP)) {
            throw invalid(id, "needs exactly one gap " + GAP);
        }
    }

    private static IllegalArgumentException invalid(String id, String problem) {
        return new IllegalArgumentException("Exercise " + id + " " + problem);
    }

    /** The words of a sentence without the punctuation around them. */
    static List<String> words(String sentence) {
        return Arrays.stream(sentence.trim().split("\\s+"))
                .map(word -> word.replaceAll("^[\\p{Punct}«»“”„…—–]+|[\\p{Punct}«»“”„…—–]+$", ""))
                .filter(word -> !word.isEmpty())
                .toList();
    }

    /**
     * The words of the sentence to build, mixed. The order is the same at every visit, so a task looks the same after
     * a restart, and it is never the right order itself.
     */
    public List<String> pieces() {
        List<String> right = words(answers.getFirst());
        List<String> mixed = new ArrayList<>(right);
        Random random = new Random(id.hashCode());
        do {
            java.util.Collections.shuffle(mixed, random);
        } while (mixed.equals(right) && right.stream().distinct().count() > 1);
        return List.copyOf(mixed);
    }
}
