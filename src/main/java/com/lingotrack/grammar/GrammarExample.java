package com.lingotrack.grammar;

import java.util.Objects;

/** A correct sentence in the language being learned and its translation into the languages of the explanations. */
public record GrammarExample(String text, LocalizedText translation) {

    public GrammarExample {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("An example needs a sentence");
        }
        Objects.requireNonNull(translation, "translation");
    }
}
