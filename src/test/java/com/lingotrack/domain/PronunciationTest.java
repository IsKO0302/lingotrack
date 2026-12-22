package com.lingotrack.domain;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.exception.BusinessError;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PronunciationTest {

    @ParameterizedTest
    @CsvSource({
            "ki-TAP, kiˈtap, ki-TAP · /kiˈtap/",
            "ki-TAP, '',     ki-TAP",
            "'',     kiˈtap, /kiˈtap/",
            "'',     '',     ''"})
    void onlyTheKnownPartsAreShown(String reading, String ipa, String shown) {
        assertThat(new Pronunciation(reading, ipa).display()).isEqualTo(shown);
    }

    @Test
    void missingPartsAreEmptyAndSpacesAreRemoved() {
        assertThat(new Pronunciation(null, "  kiˈtap ")).isEqualTo(new Pronunciation("", "kiˈtap"));
    }

    @Test
    void bothPartsAreLimited() {
        String tooLong = "a".repeat(501);

        assertRule(BusinessError.WORD_TEXT_TOO_LONG, () -> new Pronunciation(tooLong, ""));
        assertRule(BusinessError.WORD_TEXT_TOO_LONG, () -> new Pronunciation("", tooLong));
    }
}
