package com.lingotrack.grammar;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Decides whether a typed answer is right. It is not a comparison of strings: capitals, spaces, punctuation, quotes and
 * apostrophes do not matter, "ё" is the same as "е", English short forms are the same as long ones, and a task may
 * accept several answers or any order of words. A wrong letter, ending or word is still a mistake.
 */
public final class AnswerChecker {

    private static final Pattern PUNCTUATION = Pattern.compile("[\\p{Punct}«»“”„…–—&&[^'\\-]]");
    private static final Pattern SPACES = Pattern.compile("\\s+");
    private static final Pattern APOSTROPHES = Pattern.compile("[’‘ʼ`´]");
    /** Short English forms that mean only one thing; "'s" and "'d" are left out, they may mean two. */
    private static final Map<String, String> ENGLISH_SHORT_FORMS = Map.ofEntries(
            Map.entry("can't", "cannot"), Map.entry("won't", "will not"), Map.entry("shan't", "shall not"),
            Map.entry("i'm", "i am"), Map.entry("n't", " not"), Map.entry("'re", " are"), Map.entry("'ve", " have"),
            Map.entry("'ll", " will"));

    private AnswerChecker() {
    }

    /** @param language code of the language of the answer, for example "tr": Turkish "I" becomes "ı" */
    public static boolean accepts(GrammarExercise exercise, String given, String language) {
        if (given == null || given.isBlank()) {
            return false;
        }
        String answer = normalize(given, language);
        List<String> accepted = acceptedTexts(exercise).stream().map(text -> normalize(text, language)).toList();
        if (accepted.contains(answer)) {
            return true;
        }
        return exercise.anyOrder() && accepted.stream().anyMatch(text -> sameWords(text, answer));
    }

    /** A gap may be answered with the missing part alone or with the whole sentence. */
    private static List<String> acceptedTexts(GrammarExercise exercise) {
        if (exercise.type() != ExerciseType.FILL) {
            return exercise.answers();
        }
        List<String> texts = new java.util.ArrayList<>(exercise.answers());
        exercise.answers().forEach(part -> texts.add(exercise.text().replace(GrammarExercise.GAP, part)));
        return texts;
    }

    static String normalize(String text, String language) {
        String result = APOSTROPHES.matcher(text).replaceAll("'").toLowerCase(Locale.forLanguageTag(language));
        result = PUNCTUATION.matcher(result).replaceAll(" ");
        if ("ru".equals(language)) {
            result = result.replace('ё', 'е');
        }
        if ("en".equals(language)) {
            result = longEnglish(result);
        }
        return SPACES.matcher(result).replaceAll(" ").strip();
    }

    private static String longEnglish(String text) {
        String result = " " + text + " ";
        // "can't" first: otherwise "n't" would leave "ca not"
        for (String shortForm : List.of("can't", "won't", "shan't", "i'm")) {
            result = result.replace(" " + shortForm + " ", " " + ENGLISH_SHORT_FORMS.get(shortForm) + " ");
        }
        for (String ending : List.of("n't", "'re", "'ve", "'ll")) {
            result = result.replace(ending + " ", ENGLISH_SHORT_FORMS.get(ending) + " ");
        }
        return result.replace(" can not ", " cannot ");
    }

    private static boolean sameWords(String first, String second) {
        String[] a = first.split(" ");
        String[] b = second.split(" ");
        Arrays.sort(a);
        Arrays.sort(b);
        return Arrays.equals(a, b);
    }
}
