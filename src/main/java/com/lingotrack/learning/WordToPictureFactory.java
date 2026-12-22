package com.lingotrack.learning;

import com.lingotrack.domain.ItemDetails;

/** "Which picture shows this word?" The options are keys of pictures. */
public final class WordToPictureFactory extends PictureChoiceFactory {

    @Override
    public QuestionType type() {
        return QuestionType.WORD_TO_PICTURE;
    }

    @Override
    protected String promptOf(ItemDetails details) {
        return details.term();
    }

    @Override
    protected String optionOf(ItemDetails details) {
        return details.image().value();
    }
}
