package com.lingotrack.domain;

import java.util.List;

/** One page of a long list. */
public record Page<T>(List<T> items, int number, int size, long total) {

    public Page {
        items = List.copyOf(items);
    }

    /** How many pages there are, at least one. */
    public int count() {
        return (int) Math.max(1, (total + size - 1) / size);
    }
}
