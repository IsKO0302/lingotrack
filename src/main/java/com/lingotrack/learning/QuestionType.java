package com.lingotrack.learning;

public enum QuestionType {
    FLASHCARD,
    MULTIPLE_CHOICE,
    TRANSLATION,
    FILL_BLANK,
    TRUE_FALSE,
    /** A card with a picture on its front side. */
    PICTURE_CARD,
    /** One picture, several words. */
    PICTURE_TO_WORD,
    /** One word, several pictures. */
    WORD_TO_PICTURE;

    /** The prompt of such a question is the key of a picture and not a text to read. */
    public boolean asksWithPicture() {
        return this == PICTURE_CARD || this == PICTURE_TO_WORD;
    }
}
