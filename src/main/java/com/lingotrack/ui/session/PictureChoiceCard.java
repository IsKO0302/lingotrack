package com.lingotrack.ui.session;

import com.lingotrack.domain.ImageKey;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.Ui;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;

/** The options are pictures. They are called only by their numbers, a description would be the answer. */
final class PictureChoiceCard extends ChoiceCard {

    private static final double WIDTH = 188;
    private static final double HEIGHT = 170;
    private static final double CORNER = 14;

    private final Pictures pictures;
    private final Texts texts;

    PictureChoiceCard(SessionStep step, AnswerListener listener, Pictures pictures, Texts texts) {
        super(step, listener, texts);
        this.pictures = pictures;
        this.texts = texts;
    }

    @Override
    int columns() {
        return step().content().options().size();
    }

    @Override
    void fill(Button option, String value, Node number) {
        int position = step().content().options().indexOf(value) + 1;
        String name = texts.get("question.pictureNumber", position);
        VBox content = Ui.column(8, pictures.inQuestion(new ImageKey(value), name, WIDTH, HEIGHT, CORNER), number);
        content.setAlignment(Pos.CENTER);
        option.setGraphic(content);
        option.setAccessibleText(name);
        option.getStyleClass().add("picture-option");
    }
}
