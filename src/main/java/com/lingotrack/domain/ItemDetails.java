package com.lingotrack.domain;

import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import java.util.Objects;

/**
 * The part of a word or phrase that the user fills in and can edit.
 *
 * @param translation one or several variants separated by ";"
 * @param level       null if it is not known
 * @param categoryId  category of the same track or null
 * @param image       picture of exactly this word or null, never the one of its category
 */
public record ItemDetails(String term, String translation, Pronunciation pronunciation, CefrLevel level,
                          Example example, String notes, Long categoryId, ImageKey image, boolean favorite) {

    private static final int MAX_TERM_LENGTH = 200;
    private static final int MAX_TRANSLATION_LENGTH = 300;
    private static final int MAX_TEXT_LENGTH = 500;

    public ItemDetails {
        term = TextRules.required(term, MAX_TERM_LENGTH, BusinessError.WORD_TERM_INVALID);
        translation = TextRules.required(translation, MAX_TRANSLATION_LENGTH, BusinessError.WORD_TRANSLATION_INVALID);
        if (Variants.split(translation).isEmpty()) {
            throw new BusinessRuleException(BusinessError.WORD_TRANSLATION_INVALID);
        }
        notes = TextRules.optional(notes, MAX_TEXT_LENGTH, BusinessError.WORD_TEXT_TOO_LONG);
        Objects.requireNonNull(pronunciation, "pronunciation");
        Objects.requireNonNull(example, "example");
        if (image != null && !image.showsWord()) {
            throw new BusinessRuleException(BusinessError.IMAGE_NOT_FOR_WORDS);
        }
    }

    /** A word with nothing but the two required fields. */
    public static ItemDetails of(String term, String translation) {
        return new ItemDetails(term, translation, Pronunciation.NONE, null, Example.NONE, "", null, null, false);
    }

    /** Keeps everything the user has written. Only missing study information comes from the other description. */
    public ItemDetails withEmptyFieldsFrom(ItemDetails other) {
        return new ItemDetails(term, translation,
                new Pronunciation(
                        pronunciation.reading().isEmpty() ? other.pronunciation.reading() : pronunciation.reading(),
                        pronunciation.ipa().isEmpty() ? other.pronunciation.ipa() : pronunciation.ipa()),
                level == null ? other.level : level,
                example.sentence().isEmpty() ? other.example : example,
                notes.isEmpty() ? other.notes : notes,
                categoryId,
                image == null ? other.image : image,
                favorite);
    }

    public ItemDetails withFavorite(boolean changed) {
        return new ItemDetails(term, translation, pronunciation, level, example, notes, categoryId, image, changed);
    }
}
