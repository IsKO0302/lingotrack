package com.lingotrack.domain;

import com.lingotrack.exception.BusinessError;

/**
 * How a word sounds, both parts may be empty.
 *
 * @param reading written with familiar letters, the stressed syllable in capitals: "ki-TAP"
 * @param ipa     written with the signs of the International Phonetic Alphabet: "kiˈtap"
 */
public record Pronunciation(String reading, String ipa) {

    private static final int MAX_LENGTH = 500;

    public static final Pronunciation NONE = new Pronunciation("", "");

    public Pronunciation {
        reading = TextRules.optional(reading, MAX_LENGTH, BusinessError.WORD_TEXT_TOO_LONG);
        ipa = TextRules.optional(ipa, MAX_LENGTH, BusinessError.WORD_TEXT_TOO_LONG);
    }

    /** "ki-TAP · /kiˈtap/", only one of them or an empty text. */
    public String display() {
        String between = reading.isEmpty() || ipa.isEmpty() ? "" : " · ";
        return reading + between + (ipa.isEmpty() ? "" : "/" + ipa + "/");
    }
}
