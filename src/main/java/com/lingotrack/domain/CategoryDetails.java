package com.lingotrack.domain;

import com.lingotrack.exception.BusinessError;
import java.util.Objects;

/**
 * The part of a category that the user fills in and can edit.
 *
 * @param image built-in illustration or null
 */
public record CategoryDetails(String name, CategoryColor color, ImageKey image) {

    private static final int MAX_NAME_LENGTH = 40;

    public CategoryDetails {
        name = TextRules.required(name, MAX_NAME_LENGTH, BusinessError.CATEGORY_NAME_INVALID);
        Objects.requireNonNull(color, "color");
    }
}
