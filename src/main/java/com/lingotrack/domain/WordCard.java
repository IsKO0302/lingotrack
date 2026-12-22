package com.lingotrack.domain;

import java.util.Locale;

/** A single word. It has a part of speech and has to be typed exactly. */
public final class WordCard extends LearningItem {

    private final PartOfSpeech partOfSpeech;

    /** @param partOfSpeech null if the user has not chosen it */
    public WordCard(ItemMetadata metadata, ItemDetails details, ReviewState review, PartOfSpeech partOfSpeech) {
        super(metadata, details, review);
        this.partOfSpeech = partOfSpeech;
    }

    public PartOfSpeech partOfSpeech() {
        return partOfSpeech;
    }

    @Override
    public ItemType type() {
        return ItemType.WORD;
    }

    @Override
    protected String comparable(String text, Locale language) {
        return TextNormalizer.normalize(text, language);
    }

    @Override
    protected LearningItem copy(ItemMetadata metadata, ItemDetails details, ReviewState review) {
        return new WordCard(metadata, details, review, partOfSpeech);
    }
}
