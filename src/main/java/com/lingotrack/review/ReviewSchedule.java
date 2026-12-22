package com.lingotrack.review;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.IntStream;

/**
 * How many known words are waiting. New words are not here: adding 500 words must not look like 500 debts.
 *
 * @param ready    can be reviewed right now
 * @param overdue  should have been reviewed before today
 * @param today    the whole plan of this day, some of it may be due later today
 * @param nextDays the following seven days, tomorrow first
 */
public record ReviewSchedule(int ready, int overdue, int today, List<Integer> nextDays) {

    private static final int DAYS_AHEAD = 7;

    public ReviewSchedule {
        nextDays = List.copyOf(nextDays);
    }

    public static ReviewSchedule of(List<Instant> dueDates, ZonedDateTime now) {
        LocalDate today = now.toLocalDate();
        List<LocalDate> days = dueDates.stream().map(due -> due.atZone(now.getZone()).toLocalDate()).toList();
        return new ReviewSchedule(
                (int) dueDates.stream().filter(due -> !due.isAfter(now.toInstant())).count(),
                (int) days.stream().filter(day -> day.isBefore(today)).count(),
                (int) days.stream().filter(day -> day.equals(today)).count(),
                IntStream.rangeClosed(1, DAYS_AHEAD)
                        .mapToObj(today::plusDays)
                        .map(day -> (int) days.stream().filter(day::equals).count())
                        .toList());
    }

    /** The last moment that matters for the schedule. */
    public static Instant horizon(ZonedDateTime now) {
        return now.toLocalDate().plusDays(DAYS_AHEAD + 1L).atStartOfDay(now.getZone()).toInstant();
    }

    /** Everything to do until the end of the day. */
    public int untilTonight() {
        return overdue + today;
    }
}
