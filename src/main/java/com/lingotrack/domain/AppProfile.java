package com.lingotrack.domain;

import java.time.Instant;
import java.util.Objects;

/** The only user of this local application. */
public record AppProfile(ProfileDetails details, Instant createdAt) {

    public AppProfile {
        Objects.requireNonNull(details, "details");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public AppProfile withDetails(ProfileDetails changed) {
        return new AppProfile(changed, createdAt);
    }
}
