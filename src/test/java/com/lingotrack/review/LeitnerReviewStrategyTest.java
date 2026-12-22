package com.lingotrack.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lingotrack.domain.ReviewState;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class LeitnerReviewStrategyTest {

    private static final ZoneId ISTANBUL = ZoneId.of("Europe/Istanbul");
    private static final ZonedDateTime LATE_EVENING = ZonedDateTime.of(2026, 12, 19, 23, 30, 0, 0, ISTANBUL);
    private static final Instant NOW = LATE_EVENING.toInstant();

    private final ReviewSchedulingStrategy leitner =
            new LeitnerReviewStrategy(List.of(1, 2, 4, 7, 14), Duration.ofMinutes(10));

    @Test
    void firstAnswerIntroducesTheWordAndMayPromoteIt() {
        ReviewState next = leitner.next(ReviewState.fresh(NOW), Rating.GOOD, LATE_EVENING);

        assertThat(next.box()).isEqualTo(2);
        assertThat(next.introducedAt()).isEqualTo(NOW);
        assertThat(next.masteredAt()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"1, 2, 2", "2, 3, 4", "3, 4, 7", "4, 5, 14", "5, 5, 14"})
    void goodMovesOneBoxUpAndWaitsItsInterval(int box, int nextBox, int days) {
        ReviewState next = leitner.next(due(box), Rating.GOOD, LATE_EVENING);

        assertThat(next.box()).isEqualTo(nextBox);
        assertThat(daysUntil(next)).isEqualTo(days);
    }

    @ParameterizedTest
    @CsvSource({"1, 3, 4", "2, 4, 7", "3, 5, 14", "4, 5, 14", "5, 5, 14"})
    void easyMovesTwoBoxesUp(int box, int nextBox, int days) {
        ReviewState next = leitner.next(due(box), Rating.EASY, LATE_EVENING);

        assertThat(next.box()).isEqualTo(nextBox);
        assertThat(daysUntil(next)).isEqualTo(days);
    }

    @ParameterizedTest
    @CsvSource({"1, 1", "2, 1", "3, 2", "4, 3", "5, 7"})
    void hardStaysAndWaitsHalfTheInterval(int box, int days) {
        ReviewState next = leitner.next(due(box), Rating.HARD, LATE_EVENING);

        assertThat(next.box()).isEqualTo(box);
        assertThat(daysUntil(next)).isEqualTo(days);
    }

    @ParameterizedTest
    @CsvSource({"1", "3", "5"})
    void againReturnsToTheFirstBoxInTenMinutes(int box) {
        ReviewState next = leitner.next(due(box), Rating.AGAIN, LATE_EVENING);

        assertThat(next).isEqualTo(new ReviewState(1, NOW.plus(Duration.ofMinutes(10)), due(box).introducedAt(), null));
    }

    // ---------- answering before the date

    @ParameterizedTest
    @EnumSource(value = Rating.class, names = {"HARD", "GOOD", "EASY"})
    void earlyAnswerChangesNothing(Rating rating) {
        ReviewState waiting = new ReviewState(5, NOW.plusSeconds(1), NOW.minusSeconds(60), null);

        assertThat(leitner.next(waiting, rating, LATE_EVENING)).isEqualTo(waiting);
    }

    @Test
    void forgottenWordStartsAgainEvenBeforeItsDate() {
        ReviewState waiting = new ReviewState(5, NOW.plus(Duration.ofDays(9)), NOW.minusSeconds(60), NOW);

        assertThat(leitner.next(waiting, Rating.AGAIN, LATE_EVENING).box()).isEqualTo(1);
    }

    // ---------- learned words

    @Test
    void wordIsLearnedWhenRememberedInTheLastBox() {
        assertThat(leitner.next(due(4), Rating.GOOD, LATE_EVENING).masteredAt()).isNull();
        assertThat(leitner.next(due(5), Rating.GOOD, LATE_EVENING).masteredAt()).isEqualTo(NOW);
        assertThat(leitner.next(due(5), Rating.HARD, LATE_EVENING).masteredAt()).isNull();
    }

    @Test
    void onlyAgainTakesTheLearnedStatusAway() {
        Instant learnedAt = NOW.minus(Duration.ofDays(20));
        ReviewState learned = new ReviewState(5, NOW, learnedAt, learnedAt);

        assertThat(leitner.next(learned, Rating.HARD, LATE_EVENING).masteredAt()).isEqualTo(learnedAt);
        assertThat(leitner.next(learned, Rating.GOOD, LATE_EVENING).masteredAt()).isEqualTo(learnedAt);
        assertThat(leitner.next(learned, Rating.AGAIN, LATE_EVENING).masteredAt()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"GOOD, 5, 27", "EASY, 3, 18"})
    void shortestWayToALearnedWord(Rating rating, int answers, int days) {
        ReviewState state = ReviewState.fresh(NOW);
        ZonedDateTime time = LATE_EVENING;
        int given = 0;
        while (state.masteredAt() == null) {
            time = given == 0 ? LATE_EVENING : state.dueAt().atZone(ISTANBUL).plusHours(9);
            state = leitner.next(state, rating, time);
            given++;
        }

        assertThat(given).isEqualTo(answers);
        assertThat(ChronoUnit.DAYS.between(LATE_EVENING.toLocalDate(), time.toLocalDate())).isEqualTo(days);
    }

    // ---------- time

    @Test
    void dayStartsAtTheLocalMidnight() {
        ReviewState next = leitner.next(ReviewState.fresh(NOW), Rating.HARD, LATE_EVENING);

        assertThat(next.dueAt()).isEqualTo(Instant.parse("2026-12-19T21:00:00Z"));
        assertThat(next.dueAt().atZone(ISTANBUL).toLocalDate()).isEqualTo(LocalDate.of(2026, 12, 20));
    }

    // ---------- settings

    @Test
    void impossibleSettingsAreRejected() {
        Duration delay = Duration.ofMinutes(10);

        assertThatThrownBy(() -> new LeitnerReviewStrategy(List.of(1, 2, 4, 7), delay))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LeitnerReviewStrategy(List.of(0, 2, 4, 7, 14), delay))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LeitnerReviewStrategy(List.of(1, 2, 4, 7, 14), delay.negated()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static ReviewState due(int box) {
        return new ReviewState(box, NOW, NOW.minus(Duration.ofDays(30)), null);
    }

    private static long daysUntil(ReviewState state) {
        return ChronoUnit.DAYS.between(LATE_EVENING.toLocalDate(), state.dueAt().atZone(ISTANBUL).toLocalDate());
    }
}
