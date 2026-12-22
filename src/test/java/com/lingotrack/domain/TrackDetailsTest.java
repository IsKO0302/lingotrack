package com.lingotrack.domain;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.exception.BusinessError;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class TrackDetailsTest {

    private static final LanguagePair PAIR = new LanguagePair("ru", "tr");

    @Test
    void removesOuterSpaces() {
        TrackDetails details = new TrackDetails("  Türkçem ", " Üniversite için ", PAIR, TrackGoals.DEFAULT);

        assertThat(details.name()).isEqualTo("Türkçem");
        assertThat(details.description()).isEqualTo("Üniversite için");
    }

    @Test
    void descriptionIsOptional() {
        assertThat(new TrackDetails("Türkçe", null, PAIR, TrackGoals.DEFAULT).description()).isEmpty();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\u00a0", "\u200b",
            "1234567890123456789012345678901234567890123456789012345678901"})
    void nameIsRequiredAndLimited(String name) {
        assertRule(BusinessError.TRACK_NAME_INVALID, () -> new TrackDetails(name, "", PAIR, TrackGoals.DEFAULT));
    }

    @Test
    void descriptionIsLimited() {
        assertThat(new TrackDetails("a", "x".repeat(300), PAIR, TrackGoals.DEFAULT).description()).hasSize(300);
        assertRule(BusinessError.TRACK_DESCRIPTION_TOO_LONG,
                () -> new TrackDetails("a", "x".repeat(301), PAIR, TrackGoals.DEFAULT));
    }

    @Test
    void languagesMustDiffer() {
        assertRule(BusinessError.LANGUAGES_SAME, () -> new LanguagePair("tr", "tr"));
        assertRule(BusinessError.LANGUAGE_UNKNOWN, () -> new LanguagePair("tr", null));
        assertRule(BusinessError.LANGUAGE_UNKNOWN, () -> new LanguagePair(null, "tr"));
    }

    @ParameterizedTest
    @CsvSource({"1, 0", "200, 100"})
    void goalsOnTheBorderAreAllowed(int answers, int newWords) {
        assertThat(new TrackGoals(answers, newWords).dailyAnswers()).isEqualTo(answers);
    }

    @ParameterizedTest
    @CsvSource({"0, 10, TRACK_DAILY_GOAL_INVALID", "201, 10, TRACK_DAILY_GOAL_INVALID",
            "10, -1, TRACK_NEW_WORD_LIMIT_INVALID", "10, 101, TRACK_NEW_WORD_LIMIT_INVALID"})
    void goalsOutsideTheBorderAreRejected(int answers, int newWords, BusinessError error) {
        assertRule(error, () -> new TrackGoals(answers, newWords));
    }
}
