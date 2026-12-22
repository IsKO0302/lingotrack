package com.lingotrack.ui.session;

import com.lingotrack.domain.ImageKey;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Pictures;
import javafx.scene.Node;

/** A card with a picture on the front side. The word, its reading and an example are on the back. */
final class PictureFlashcard extends Flashcard {

    private static final double WIDTH = 370;
    private static final double HEIGHT = 340;
    private static final double CORNER = 24;

    private final Texts texts;

    PictureFlashcard(SessionStep step, AnswerListener listener, Background background, Pictures pictures,
                     Texts texts) {
        super(step, listener, background, pictures, texts);
        this.texts = texts;
    }

    @Override
    Node front() {
        return pictures().inQuestion(new ImageKey(step().content().prompt()), texts.get("question.picture"),
                WIDTH, HEIGHT, CORNER);
    }

    @Override
    String translationOfAnswer() {
        return entry().item().details().translation();
    }
}
