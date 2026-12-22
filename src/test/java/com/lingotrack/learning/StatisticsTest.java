package com.lingotrack.learning;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StatisticsTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 2);

    /** The numbers say how many days ago the user studied. */
    @ParameterizedTest
    @CsvSource({
            "'',            0",
            "'0',           1",
            "'0 1 2',       3",
            "'1 2',         2",
            "'2 3 4',       0",
            "'0 2 3',       1",
            "'0 1 2 3 5',   4"})
    void streakIsDaysInARowAndYesterdayIsStillAlive(String daysAgo, int streak) {
        Set<LocalDate> days = Arrays.stream(daysAgo.split(" "))
                .filter(text -> !text.isEmpty())
                .map(text -> TODAY.minusDays(Long.parseLong(text)))
                .collect(Collectors.toSet());

        assertThat(StudyStreak.count(days, TODAY)).isEqualTo(streak);
    }

    @Test
    void accuracyNeedsTenAnswersAndIsRoundedDown() {
        assertThat(new Accuracy(9, 9).percent()).isEmpty();
        assertThat(new Accuracy(10, 7).percent()).hasValue(70);
        assertThat(new Accuracy(12, 8).percent()).hasValue(66);
        assertThat(new Accuracy(200, 199).percent()).hasValue(99);
        assertThat(new Accuracy(200, 200).percent()).hasValue(100);
        assertThat(new Accuracy(0, 0).percent()).isEmpty();
    }

    @Test
    void impossibleAccuracyIsRejected() {
        assertThatThrownBy(() -> new Accuracy(3, 4)).isInstanceOf(IllegalArgumentException.class);
    }
}
