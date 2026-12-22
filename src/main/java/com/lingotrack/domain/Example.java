package com.lingotrack.domain;

import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An example sentence with its translation, both may be empty. The studied form can be marked with brackets,
 * because Turkish words change: "Yarın okula [gidiyorum]" for "gitmek".
 */
public record Example(String sentence, String translation) {

    private static final int MAX_LENGTH = 500;
    private static final Pattern MARK = Pattern.compile("\\[([^\\[\\]]*)]");

    /** Stands after the pattern, because the constructor already needs it. */
    public static final Example NONE = new Example("", "");

    public Example {
        sentence = TextRules.optional(sentence, MAX_LENGTH, BusinessError.WORD_TEXT_TOO_LONG);
        translation = TextRules.optional(translation, MAX_LENGTH, BusinessError.WORD_TEXT_TOO_LONG);
        requireOneCorrectMark(sentence);
    }

    /** The marked form without brackets or an empty string. */
    public String markedForm() {
        Matcher mark = MARK.matcher(sentence);
        return mark.find() ? mark.group(1).strip() : "";
    }

    /** The sentence as the user should read it. */
    public String withoutMark() {
        return MARK.matcher(sentence).replaceAll("$1");
    }

    private static void requireOneCorrectMark(String sentence) {
        String rest = MARK.matcher(sentence).replaceFirst("");
        boolean emptyMark = MARK.matcher(sentence).results().anyMatch(mark -> mark.group(1).isBlank());
        if (emptyMark || rest.contains("[") || rest.contains("]")) {
            throw new BusinessRuleException(BusinessError.WORD_EXAMPLE_MARK_INVALID);
        }
    }
}
