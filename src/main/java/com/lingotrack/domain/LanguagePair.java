package com.lingotrack.domain;

import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import java.util.Locale;

/** From which language the user learns and which one. Codes: "ru", "tr". */
public record LanguagePair(String source, String target) {

    public LanguagePair {
        if (source == null || target == null) {
            throw new BusinessRuleException(BusinessError.LANGUAGE_UNKNOWN);
        }
        if (source.equals(target)) {
            throw new BusinessRuleException(BusinessError.LANGUAGES_SAME);
        }
    }

    /** Rules of the user's own language, in which translations are written. */
    public Locale sourceLocale() {
        return Locale.forLanguageTag(source);
    }

    /** Rules of the language being learned, in which terms are written. */
    public Locale targetLocale() {
        return Locale.forLanguageTag(target);
    }
}
