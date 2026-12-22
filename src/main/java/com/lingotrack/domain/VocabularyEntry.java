package com.lingotrack.domain;

import java.util.Objects;

/**
 * An item together with its category, as the vocabulary shows it.
 *
 * @param category null if the item has no category
 */
public record VocabularyEntry(LearningItem item, Category category) {

    public VocabularyEntry {
        Objects.requireNonNull(item, "item");
    }
}
