package com.lingotrack.learning;

import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import java.util.Objects;

/**
 * Which words the user wants to practise.
 *
 * @param categoryId only for the source CATEGORY
 * @param size       how many questions, fewer words are fine
 * @param shuffled   ask in a random order instead of the most urgent first
 */
public record WordSelection(WordSource source, Long categoryId, int size, boolean shuffled) {

    private static final int MAX_SIZE = 100;

    public WordSelection {
        Objects.requireNonNull(source, "source");
        if (size < 1 || size > MAX_SIZE) {
            throw new BusinessRuleException(BusinessError.SESSION_SIZE_INVALID);
        }
        if (source == WordSource.CATEGORY && categoryId == null) {
            throw new BusinessRuleException(BusinessError.SESSION_CATEGORY_MISSING);
        }
    }

    public WordSelection(WordSource source, Long categoryId, int size) {
        this(source, categoryId, size, false);
    }

    public static WordSelection of(WordSource source, int size) {
        return new WordSelection(source, null, size);
    }
}
