package com.lingotrack.grammar;

import java.util.Objects;

/** A typical mistake: the wrong form, the right one and why. */
public record GrammarMistake(String wrong, String right, LocalizedText why) {

    public GrammarMistake {
        if (wrong == null || right == null || wrong.isBlank() || wrong.equals(right)) {
            throw new IllegalArgumentException("A mistake needs a wrong and a different right form: " + wrong);
        }
        Objects.requireNonNull(why, "why");
    }
}
