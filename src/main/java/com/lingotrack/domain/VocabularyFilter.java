package com.lingotrack.domain;

import java.util.Objects;

/**
 * What the user looks for in the vocabulary. A filter starts from {@link #ALL} and is narrowed step by step:
 * {@code ALL.withCategory(5L).withLevel(A1)}. Every change leads back to the first page.
 *
 * @param text         part of the term or of the translation, empty for everything
 * @param categoryId   null for every category
 * @param status       null for everything except the archive
 * @param type         null for words and phrases together
 * @param partOfSpeech null for every part of speech
 * @param level        null for every level
 * @param picturesOnly only words that have their own picture
 * @param pageNumber   starts from 1
 */
public record VocabularyFilter(String text, Long categoryId, LearningStatus status, boolean favoritesOnly,
                               ItemType type, PartOfSpeech partOfSpeech, CefrLevel level, boolean picturesOnly,
                               Sort sort, int pageNumber) {

    public enum Sort {
        NEWEST,
        ALPHABET,
        NEXT_REVIEW
    }

    public static final VocabularyFilter ALL =
            new VocabularyFilter("", null, null, false, null, null, null, false, Sort.NEWEST, 1);

    public VocabularyFilter {
        text = text == null ? "" : text.strip();
        Objects.requireNonNull(sort, "sort");
        pageNumber = Math.max(1, pageNumber);
    }

    public VocabularyFilter withText(String changed) {
        return new VocabularyFilter(changed, categoryId, status, favoritesOnly, type, partOfSpeech, level,
                picturesOnly, sort, 1);
    }

    public VocabularyFilter withCategory(Long changed) {
        return new VocabularyFilter(text, changed, status, favoritesOnly, type, partOfSpeech, level,
                picturesOnly, sort, 1);
    }

    public VocabularyFilter withStatus(LearningStatus changed) {
        return new VocabularyFilter(text, categoryId, changed, favoritesOnly, type, partOfSpeech, level,
                picturesOnly, sort, 1);
    }

    public VocabularyFilter withFavoritesOnly(boolean changed) {
        return new VocabularyFilter(text, categoryId, status, changed, type, partOfSpeech, level,
                picturesOnly, sort, 1);
    }

    /** Both belong together: a phrase has no part of speech. */
    public VocabularyFilter withKind(ItemType changedType, PartOfSpeech changedPart) {
        return new VocabularyFilter(text, categoryId, status, favoritesOnly, changedType, changedPart, level,
                picturesOnly, sort, 1);
    }

    public VocabularyFilter withLevel(CefrLevel changed) {
        return new VocabularyFilter(text, categoryId, status, favoritesOnly, type, partOfSpeech, changed,
                picturesOnly, sort, 1);
    }

    public VocabularyFilter withPicturesOnly(boolean changed) {
        return new VocabularyFilter(text, categoryId, status, favoritesOnly, type, partOfSpeech, level,
                changed, sort, 1);
    }

    public VocabularyFilter withSort(Sort changed) {
        return new VocabularyFilter(text, categoryId, status, favoritesOnly, type, partOfSpeech, level,
                picturesOnly, changed, 1);
    }

    public VocabularyFilter withPage(int changed) {
        return new VocabularyFilter(text, categoryId, status, favoritesOnly, type, partOfSpeech, level,
                picturesOnly, sort, changed);
    }
}
