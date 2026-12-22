package com.lingotrack.grammar;

import java.util.Objects;

/**
 * What the user sees after an answer.
 *
 * @param expected the best right answer, shown when the given one is wrong
 */
public record Verdict(boolean correct, String given, String expected, LocalizedText why) {

    public Verdict {
        Objects.requireNonNull(given, "given");
        Objects.requireNonNull(expected, "expected");
        Objects.requireNonNull(why, "why");
    }
}
