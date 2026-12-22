package com.lingotrack.domain;

import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;

/** Shared checks for text typed by the user. */
final class TextRules {

    private TextRules() {
    }

    /** Text without outer spaces; empty or too long text is rejected. */
    static String required(String text, int maxLength, BusinessError error) {
        String stripped = optional(text, maxLength, error);
        if (stripped.codePoints().noneMatch(TextRules::isVisible)) {
            throw new BusinessRuleException(error);
        }
        return stripped;
    }

    /** Text without outer spaces; missing text becomes an empty string. */
    static String optional(String text, int maxLength, BusinessError error) {
        String stripped = text == null ? "" : text.strip();
        if (stripped.length() > maxLength) {
            throw new BusinessRuleException(error);
        }
        return stripped;
    }

    /** A non-breaking or zero-width space would look like an empty name. */
    private static boolean isVisible(int character) {
        return !Character.isWhitespace(character)
                && !Character.isSpaceChar(character)
                && Character.getType(character) != Character.FORMAT;
    }
}
