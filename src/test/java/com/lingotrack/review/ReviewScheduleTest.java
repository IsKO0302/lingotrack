package com.lingotrack.review;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReviewScheduleTest {

    private static final ZonedDateTime NOON =
            ZonedDateTime.of(2026, 12, 19, 12, 0, 0, 0, ZoneId.of("Europe/Istanbul"));

    @Test
    void wordsAreDividedByLocalDays() {
        List<Instant> dates = List.of(
                at(NOON.minusDays(3)),
                at(NOON.withHour(0)),
                at(NOON),
                at(NOON.plusMinutes(10)),
                at(NOON.withHour(23).withMinute(59)),
                at(NOON.plusDays(1).withHour(0)),
                at(NOON.plusDays(7).withHour(0)));

        ReviewSchedule schedule = ReviewSchedule.of(dates, NOON);

        assertThat(schedule).isEqualTo(new ReviewSchedule(3, 1, 4, List.of(1, 0, 0, 0, 0, 0, 1)));
        assertThat(schedule.untilTonight()).isEqualTo(5);
    }

    /** 21:30 UTC is already the next day in Istanbul. */
    @Test
    void dayOfAWordDoesNotDependOnUtc() {
        ReviewSchedule schedule = ReviewSchedule.of(List.of(Instant.parse("2026-12-19T21:30:00Z")), NOON);

        assertThat(schedule.today()).isZero();
        assertThat(schedule.nextDays()).startsWith(1);
    }

    @Test
    void horizonIsTheEndOfTheSeventhDay() {
        assertThat(ReviewSchedule.horizon(NOON)).isEqualTo(Instant.parse("2026-12-26T21:00:00Z"));
    }

    private static Instant at(ZonedDateTime time) {
        return time.toInstant();
    }
}
