package com.lingotrack.grammar;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A text written in several languages, for example an explanation in English and in Russian. A text that is the same
 * in every language, such as a Turkish form in a table, is stored under {@link #ANY}.
 */
public record LocalizedText(Map<String, String> byLanguage) {

    /** The key of a text that does not depend on the language. */
    public static final String ANY = "*";

    public LocalizedText {
        byLanguage = Map.copyOf(byLanguage);
        if (byLanguage.isEmpty() || byLanguage.values().stream().anyMatch(text -> text.isBlank())) {
            throw new IllegalArgumentException("A text needs at least one language and no empty parts: " + byLanguage);
        }
    }

    public static LocalizedText same(String text) {
        return new LocalizedText(Map.of(ANY, Objects.requireNonNull(text, "text")));
    }

    public boolean has(String language) {
        return byLanguage.containsKey(language) || byLanguage.containsKey(ANY);
    }

    /** @throws IllegalArgumentException if the text has no version in this language */
    public String in(String language) {
        String text = byLanguage.getOrDefault(language, byLanguage.get(ANY));
        if (text == null) {
            throw new IllegalArgumentException("No text in " + language + ": " + byLanguage.keySet());
        }
        return text;
    }

    public Set<String> languages() {
        return byLanguage.keySet();
    }
}
