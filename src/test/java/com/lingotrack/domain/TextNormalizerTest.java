package com.lingotrack.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import org.junit.jupiter.api.Test;

class TextNormalizerTest {

    private static final Locale TURKISH = Locale.forLanguageTag("tr");

    @Test
    void lowerCaseFollowsTheRulesOfTheLanguage() {
        assertThat(TextNormalizer.normalize("ISPARTA İzmir", TURKISH)).isEqualTo("ısparta izmir");
        assertThat(TextNormalizer.normalize("ISPARTA", Locale.ENGLISH)).isEqualTo("isparta");
    }

    @Test
    void extraSpacesDisappear() {
        assertThat(TextNormalizer.normalize("  iyi \t\n günler ", TURKISH)).isEqualTo("iyi günler");
    }

    /** Looks like a space and comes with texts copied from web pages. */
    @Test
    void nonBreakingSpaceIsASpace() {
        assertThat(TextNormalizer.normalize("\u00a0te\u015fekk\u00fcr\u00a0ederim", TURKISH))
                .isEqualTo("te\u015fekk\u00fcr ederim");
    }

    @Test
    void sameLetterTypedInTwoWaysIsTheSameText() {
        String oneCharacter = "\u00e7ay";
        String letterAndCedilla = "c\u0327ay";

        assertThat(TextNormalizer.normalize(letterAndCedilla, TURKISH)).isEqualTo(oneCharacter);
    }

    @Test
    void typographicApostropheEqualsTheStraightOne() {
        assertThat(TextNormalizer.normalize("don\u2019t", Locale.ENGLISH)).isEqualTo("don't");
    }
}
