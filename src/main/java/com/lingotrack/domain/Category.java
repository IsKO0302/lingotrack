package com.lingotrack.domain;

import java.util.Objects;

/** A group of words inside one learning track. */
public record Category(long id, long trackId, CategoryDetails details) {

    public Category {
        Objects.requireNonNull(details, "details");
    }

    public Category withDetails(CategoryDetails changed) {
        return new Category(id, trackId, changed);
    }
}
