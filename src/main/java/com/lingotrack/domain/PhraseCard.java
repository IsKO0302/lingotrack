package com.lingotrack.domain;

import java.util.Locale;

/** A phrase or a sentence. Punctuation does not matter: "Nasılsın?" and "nasılsın" are the same answer. */
public final class PhraseCard extends LearningItem {

    public PhraseCard(ItemMetadata metadata, ItemDetails details, ReviewState review) {
        super(metadata, details, review);
    }

    @Override
    public ItemType type() {
        return ItemType.PHRASE;
    }

    @Override
    protected String comparable(String text, Locale language) {
        String withoutApostrophes = text.replaceAll("['’]", "");
        return TextNormalizer.normalize(withoutApostrophes.replaceAll("\\p{P}+", " "), language);
    }

    @Override
    protected LearningItem copy(ItemMetadata metadata, ItemDetails details, ReviewState review) {
        return new PhraseCard(metadata, details, review);
    }
}
