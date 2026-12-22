package com.lingotrack.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * A filled-in form for a word or a phrase.
 *
 * @param partOfSpeech only for words, may be null
 */
public record ItemDraft(ItemType type, PartOfSpeech partOfSpeech, ItemDetails details) {

    public ItemDraft {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(details, "details");
    }

    public static ItemDraft word(PartOfSpeech partOfSpeech, ItemDetails details) {
        return new ItemDraft(ItemType.WORD, partOfSpeech, details);
    }

    public static ItemDraft phrase(ItemDetails details) {
        return new ItemDraft(ItemType.PHRASE, null, details);
    }

    public LearningItem toNewItem(long trackId, Instant now) {
        return toItem(ItemMetadata.forNewItem(trackId, now), ReviewState.fresh(now));
    }

    /** The saved item with the new contents. Its learning progress does not change. */
    public LearningItem applyTo(LearningItem saved, Instant now) {
        return toItem(saved.metadata().updatedAt(now), saved.review());
    }

    /** The only place that decides which class represents the item. */
    public LearningItem toItem(ItemMetadata metadata, ReviewState review) {
        return switch (type) {
            case WORD -> new WordCard(metadata, details, review, partOfSpeech);
            case PHRASE -> new PhraseCard(metadata, details, review);
        };
    }
}
