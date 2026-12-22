package com.lingotrack.demo;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/** The clock of the demo mode. It goes back to write the example history and then shows the real time again. */
final class DemoClock extends Clock {

    private final Clock real;
    private Duration behind = Duration.ZERO;

    DemoClock(Clock real) {
        this.real = real;
    }

    void goTo(Instant past) {
        behind = Duration.between(past, real.instant());
    }

    void move(Duration duration) {
        behind = behind.minus(duration);
    }

    void returnToNow() {
        behind = Duration.ZERO;
    }

    @Override
    public ZoneId getZone() {
        return real.getZone();
    }

    /** A view of the same moments in another zone. */
    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.offset(real.withZone(zone), behind.negated());
    }

    @Override
    public Instant instant() {
        return real.instant().minus(behind);
    }
}
