package com.lingotrack.learning;

import com.lingotrack.domain.ItemDetails;

/** "What is in the picture?" The options are words of the language being learned. */
public final class PictureToWordFactory extends PictureChoiceFactory {

    @Override
    public QuestionType type() {
        return QuestionType.PICTURE_TO_WORD;
    }

    @Override
    protected String promptOf(ItemDetails details) {
        return details.image().value();
    }

    @Override
    protected String optionOf(ItemDetails details) {
        return details.term();
    }
}
