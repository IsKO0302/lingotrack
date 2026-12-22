package com.lingotrack.domain;

import com.lingotrack.exception.BusinessError;
import java.util.Objects;

/** The part of a learning track that the user fills in and can edit. */
public record TrackDetails(String name, String description, LanguagePair languages, TrackGoals goals) {

    private static final int MAX_NAME_LENGTH = 60;
    private static final int MAX_DESCRIPTION_LENGTH = 300;

    public TrackDetails {
        name = TextRules.required(name, MAX_NAME_LENGTH, BusinessError.TRACK_NAME_INVALID);
        description = TextRules.optional(description, MAX_DESCRIPTION_LENGTH,
                BusinessError.TRACK_DESCRIPTION_TOO_LONG);
        Objects.requireNonNull(languages, "languages");
        Objects.requireNonNull(goals, "goals");
    }
}
