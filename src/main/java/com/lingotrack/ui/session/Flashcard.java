package com.lingotrack.ui.session;

import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ReviewState;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.review.Rating;
import com.lingotrack.service.AnswerResult;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Motion;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.RatingColor;
import com.lingotrack.ui.component.Ui;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;

/** A card with two sides. The picture is only on the back: on the front it would give the answer away. */
class Flashcard extends QuestionCard {

    private static final double WIDTH = 620;
    private static final double HEIGHT = 440;
    private static final int LONG_WORD = 16;

    /** Everything the card shows besides the question itself. */
    record Background(VocabularyEntry entry, Map<Rating, ReviewState> previews, Instant now) {
    }

    private final Background background;
    private final Pictures pictures;
    private final Texts texts;
    private final VBox card = Ui.column(14);
    private final HBox ratings = Ui.row(12);
    private boolean turned;
    /** Read while the user looks at the front side, so the card does not stop halfway. */
    private Node picture;

    Flashcard(SessionStep step, AnswerListener listener, Background background, Pictures pictures, Texts texts) {
        super(step, listener);
        this.background = background;
        this.pictures = pictures;
        this.texts = texts;
    }

    @Override
    Node build() {
        picture = pictures.ofWordLater(background.entry(), 205, 172, 20);
        card.getStyleClass().add("word-card");
        card.setMinSize(WIDTH, HEIGHT);
        card.setMaxSize(WIDTH, HEIGHT);
        card.setOnMouseClicked(event -> turn());
        HBox hint = Ui.row(8, Icon.ARROWS_CLOCKWISE.view(18), Ui.label(texts.get("flashcard.turn"), "soft", "small"));
        hint.setAlignment(Pos.CENTER);
        show(front(), hint);
        for (Rating rating : Rating.values()) {
            ratings.getChildren().add(ratingButton(rating));
        }
        ratings.setMaxWidth(WIDTH);
        ratings.setVisible(false);
        VBox column = Ui.column(20, card, ratings);
        column.setAlignment(Pos.CENTER);
        return column;
    }

    Node front() {
        return word(step().content().prompt());
    }

    /** The second line of the back side, under the answer. */
    String translationOfAnswer() {
        return step().content().prompt();
    }

    final Pictures pictures() {
        return pictures;
    }

    final VocabularyEntry entry() {
        return background.entry();
    }

    private static Node word(String text) {
        Label word = Ui.paragraph(text, "word");
        if (text.length() > LONG_WORD) {
            word.getStyleClass().add("long");
        }
        return word;
    }

    private void turn() {
        if (turned) {
            return;
        }
        turned = true;
        Motion.flip(card, this::showBack);
        ratings.setVisible(true);
        Motion.appear(ratings);
    }

    private void showBack() {
        ItemDetails details = background.entry().item().details();
        card.getStyleClass().add("back");
        List<Node> lines = new ArrayList<>(List.of(
                picture,
                word(step().content().expectedAnswer()),
                centered(Ui.paragraph(translationOfAnswer(), "soft", "subheading"))));
        if (!details.pronunciation().display().isEmpty()) {
            lines.add(centered(Ui.paragraph(details.pronunciation().display(), "soft")));
        }
        if (!details.example().sentence().isEmpty()) {
            lines.add(centered(Ui.paragraph(details.example().withoutMark(), "soft", "small")));
        }
        show(lines.toArray(Node[]::new));
    }

    /** The card always has the same size, so very long texts scroll inside it. */
    private void show(Node... lines) {
        VBox content = Ui.column(14, lines);
        content.setAlignment(Pos.CENTER);
        ScrollPane scroll = Ui.scroll(content);
        // short texts stand in the middle (with "fit to height" the bar of long ones would stay hidden)
        content.minHeightProperty().bind(Bindings.createDoubleBinding(
                () -> scroll.getViewportBounds().getHeight(), scroll.viewportBoundsProperty()));
        VBox.setVgrow(scroll, Priority.ALWAYS);
        card.getChildren().setAll(scroll);
    }

    private static Label centered(Label text) {
        text.setTextAlignment(TextAlignment.CENTER);
        return text;
    }

    /** Under the name of the rating stands the time when the word will return. */
    private Button ratingButton(Rating rating) {
        String returns = texts.until(background.previews().get(rating).dueAt(), background.now());
        VBox content = Ui.column(2, Ui.label(texts.of(rating), "strong"), Ui.label(returns, "small"));
        content.setAlignment(Pos.CENTER);
        Button button = new Button("", content);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setAccessibleText(texts.of(rating) + ", " + returns);
        button.getStyleClass().addAll("rating", RatingColor.of(rating));
        button.setPrefWidth(0);
        button.setOnAction(event -> answer(rating.name()));
        return Ui.grow(button);
    }

    @Override
    void reveal(AnswerResult result) {
        ratings.setDisable(true);
    }

    @Override
    boolean needsFeedback() {
        return false;
    }

    @Override
    boolean onKey(KeyCode key) {
        if (!turned) {
            boolean turns = key == KeyCode.SPACE || key == KeyCode.ENTER;
            if (turns) {
                turn();
            }
            return turns;
        }
        int number = numberOf(key);
        if (number < 0) {
            return false;
        }
        answer(Rating.values()[number].name());
        return true;
    }
}
