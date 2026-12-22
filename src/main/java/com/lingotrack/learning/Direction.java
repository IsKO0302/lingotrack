package com.lingotrack.learning;

import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.LanguagePair;
import java.util.Locale;

/** Which side of a word is asked and which one is the answer. */
public enum Direction {

    TARGET_TO_NATIVE {
        @Override
        String question(ItemDetails details) {
            return details.term();
        }

        @Override
        String answer(ItemDetails details) {
            return details.translation();
        }

        @Override
        Locale answerLanguage(LanguagePair languages) {
            return languages.sourceLocale();
        }
    },

    NATIVE_TO_TARGET {
        @Override
        String question(ItemDetails details) {
            return details.translation();
        }

        @Override
        String answer(ItemDetails details) {
            return details.term();
        }

        @Override
        Locale answerLanguage(LanguagePair languages) {
            return languages.targetLocale();
        }
    };

    abstract String question(ItemDetails details);

    abstract String answer(ItemDetails details);

    abstract Locale answerLanguage(LanguagePair languages);
}
