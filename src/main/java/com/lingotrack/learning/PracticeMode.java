package com.lingotrack.learning;

import java.util.List;

/** What the user can choose on the practice screen. */
public enum PracticeMode {

    FLASHCARDS(QuestionType.FLASHCARD, Direction.TARGET_TO_NATIVE),
    FLASHCARDS_REVERSED(QuestionType.FLASHCARD, Direction.NATIVE_TO_TARGET),
    PICTURE_CARDS(QuestionType.PICTURE_CARD, Direction.NATIVE_TO_TARGET),
    CHOOSE_TRANSLATION(QuestionType.MULTIPLE_CHOICE, Direction.TARGET_TO_NATIVE),
    CHOOSE_WORD(QuestionType.MULTIPLE_CHOICE, Direction.NATIVE_TO_TARGET),
    TYPE_TRANSLATION(QuestionType.TRANSLATION, Direction.TARGET_TO_NATIVE),
    FILL_BLANK(QuestionType.FILL_BLANK, Direction.NATIVE_TO_TARGET),
    TRUE_FALSE(QuestionType.TRUE_FALSE, Direction.TARGET_TO_NATIVE),
    PICTURE_TO_WORD(QuestionType.PICTURE_TO_WORD, Direction.NATIVE_TO_TARGET),
    WORD_TO_PICTURE(QuestionType.WORD_TO_PICTURE, Direction.TARGET_TO_NATIVE),
    /** Every kind of quiz in turn. */
    MIXED(null, null),
    /** Cards with pictures. A word that has none is asked by its translation. */
    VISUAL_REVIEW(null, null);

    private static final List<PracticeMode> QUIZ_MODES = List.of(CHOOSE_TRANSLATION, CHOOSE_WORD, TYPE_TRANSLATION,
            FILL_BLANK, TRUE_FALSE, PICTURE_TO_WORD, WORD_TO_PICTURE);
    private static final List<PracticeMode> CARDS_WITH_PICTURES_FIRST = List.of(PICTURE_CARDS, FLASHCARDS_REVERSED);

    private final QuestionType questionType;
    private final Direction direction;

    PracticeMode(QuestionType questionType, Direction direction) {
        this.questionType = questionType;
        this.direction = direction;
    }

    /** The simple modes that this one consists of. */
    public List<PracticeMode> parts() {
        return switch (this) {
            case MIXED -> QUIZ_MODES;
            case VISUAL_REVIEW -> CARDS_WITH_PICTURES_FIRST;
            default -> List.of(this);
        };
    }

    /** Whether the next question starts from the next part. Otherwise the first part is always tried first. */
    boolean takesTurns() {
        return this == MIXED;
    }

    public SessionType sessionType() {
        return switch (parts().getFirst().questionType) {
            case FLASHCARD, PICTURE_CARD -> SessionType.FLASHCARD;
            case MULTIPLE_CHOICE, TRANSLATION, FILL_BLANK, TRUE_FALSE, PICTURE_TO_WORD, WORD_TO_PICTURE ->
                    SessionType.QUIZ;
        };
    }

    QuestionType questionType() {
        return questionType;
    }

    Direction direction() {
        return direction;
    }
}
