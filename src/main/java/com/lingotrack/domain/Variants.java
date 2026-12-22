package com.lingotrack.domain;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Several meanings typed in one field: "лицо; сто". */
public final class Variants {

    private static final String SEPARATOR = ";";
    private static final String NOT_LETTERS = "[^\\p{L}]+";
    private static final int SHORT_WORD = 2;

    private Variants() {
    }

    /** Separate meanings without empty ones. */
    public static List<String> split(String text) {
        return Arrays.stream(text.split(SEPARATOR))
                .map(String::strip)
                .filter(variant -> !variant.isEmpty())
                .toList();
    }

    /** "моя книга" and "книга; том" speak about the same thing, "ой" and "луна" do not. */
    public static boolean haveCommonWord(String first, String second, Locale language) {
        return !Collections.disjoint(words(first, language), words(second, language));
    }

    /** Whole meanings and their single words. Short words like "to" stand everywhere, so alone they do not count. */
    private static Set<String> words(String text, Locale language) {
        Set<String> words = new HashSet<>();
        for (String meaning : split(TextNormalizer.withoutYo(TextNormalizer.normalize(text, language)))) {
            words.add(meaning);
            Arrays.stream(meaning.split(NOT_LETTERS)).filter(word -> word.length() > SHORT_WORD).forEach(words::add);
        }
        return words;
    }
}
