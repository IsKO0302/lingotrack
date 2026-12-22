package com.lingotrack.learning;

import com.lingotrack.domain.Example;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.ReviewState;
import java.time.Instant;

/** Short ways to make words for tests of the learning package. */
final class Words {

    static final Instant NOW = Instant.parse("2026-12-19T10:00:00Z");
    static final LanguagePair RU_TR = new LanguagePair("ru", "tr");

    private Words() {
    }

    static LearningItem word(long id, String term, String translation) {
        return ItemDraft.word(null, ItemDetails.of(term, translation)).toNewItem(1, NOW).withId(id);
    }

    static LearningItem phrase(long id, String term, String translation) {
        return ItemDraft.phrase(ItemDetails.of(term, translation)).toNewItem(1, NOW).withId(id);
    }

    static LearningItem withExample(long id, String term, String sentence, String sentenceTranslation) {
        ItemDetails details = new ItemDetails(
                term, "x", Pronunciation.NONE, null, new Example(sentence, sentenceTranslation), "", null, null, false);
        return ItemDraft.word(null, details).toNewItem(1, NOW).withId(id);
    }

    /** The picture is called "vocabulary/tr/word-1" for the word with id 1. */
    static LearningItem withPicture(long id, String term, String translation, long category) {
        ItemDetails details = new ItemDetails(term, translation, Pronunciation.NONE, null, Example.NONE, "",
                category, new ImageKey("vocabulary/tr/word-" + id), false);
        return ItemDraft.word(null, details).toNewItem(1, NOW).withId(id);
    }

    static LearningItem known(long id, Instant dueAt, Instant introducedAt) {
        return word(id, "kelime" + id, "слово" + id).withReview(new ReviewState(2, dueAt, introducedAt, null));
    }
}
