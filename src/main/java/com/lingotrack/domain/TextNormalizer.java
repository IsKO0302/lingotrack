package com.lingotrack.domain;

import java.text.Normalizer;
import java.util.Locale;

/** Makes texts comparable. The user always sees the original, never the result of this class. */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    /**
     * One form of Unicode, single spaces, straight apostrophes and lower case by the rules of the language:
     * "ISPARTA" becomes "ısparta" in Turkish, but "isparta" in English.
     */
    public static String normalize(String text, Locale language) {
        return Normalizer.normalize(text, Normalizer.Form.NFC)
                .replace('’', '\'')
                // \p{Z} also covers the non-breaking space from web pages and Word
                .replaceAll("[\\s\\p{Z}]+", " ")
                .strip()
                .toLowerCase(language);
    }

    /** For comparing normalized texts: typing "е" instead of "ё" is normal in Russian. */
    public static String withoutYo(String normalized) {
        return normalized.replace('ё', 'е');
    }
}
