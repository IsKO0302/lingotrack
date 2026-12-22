package com.lingotrack.ui.page;

import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.service.VocabularyService;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.Ui;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** A word of the visual dictionary: the small card in the grid and the large one that opens after a press. */
@Component
class DictionaryCard {

    private static final double CORNER = 18;
    /** Height to width. The pictures are square, and a flatter frame would cut off heads and feet. */
    private static final double PICTURE_SHAPE = 0.88;
    private static final double TEXT_HEIGHT = 120;
    private static final double LARGE_PICTURE = 380;
    private static final double FACTS_WIDTH = 410;

    private final VocabularyService vocabulary;
    private final WordFacts facts;
    private final StudyViews views;
    private final Pictures pictures;
    private final Texts texts;

    DictionaryCard(VocabularyService vocabulary, WordFacts facts, StudyViews views, Pictures pictures, Texts texts) {
        this.vocabulary = vocabulary;
        this.facts = facts;
        this.views = views;
        this.pictures = pictures;
        this.texts = texts;
    }

    /** A button, so the grid can also be used with the keyboard. */
    Node small(VocabularyEntry entry, double width, Navigator navigator) {
        ItemDetails details = entry.item().details();
        VBox words = Ui.column(3,
                Ui.label(details.term(), "heading"),
                Ui.label(details.pronunciation().reading(), "soft", "small"),
                Ui.label(details.translation()),
                Ui.spacer(),
                Ui.row(6, views.boxScale(entry.item()), Ui.spacer(), level(details)));
        words.getStyleClass().add("card-words");
        words.setMinHeight(TEXT_HEIGHT);
        words.setMaxWidth(width);
        VBox content = Ui.column(0, picture(entry, width), words);
        Button card = new Button("", content);
        card.getStyleClass().addAll("dictionary-card", "lift-card");
        card.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        card.setAccessibleText(details.term() + " – " + details.translation());
        Ui.hint(card, details.term() + " – " + details.translation());
        card.setMinWidth(width);
        card.setMaxWidth(width);
        card.setOnAction(event -> open(entry, navigator));
        return card;
    }

    private Node picture(VocabularyEntry entry, double width) {
        StackPane picture = new StackPane(Pictures.joined(
                pictures.ofWordLater(entry, width, width * PICTURE_SHAPE, CORNER), Side.BOTTOM));
        if (entry.item().details().favorite()) {
            Node star = Ui.styled(Icon.STAR_FILL.view(20), "favorite-mark");
            StackPane.setAlignment(star, Pos.TOP_RIGHT);
            star.setTranslateX(-10);
            star.setTranslateY(10);
            picture.getChildren().add(star);
        }
        return picture;
    }

    private static Node level(ItemDetails details) {
        return details.level() == null ? Ui.label("") : Ui.label(details.level().name(), "badge", "color-mint");
    }

    private void open(VocabularyEntry entry, Navigator navigator) {
        Runnable openAgain = () -> {
            navigator.refresh();
            open(vocabulary.get(entry.item().id()), navigator);
        };
        VBox words = facts.build(entry);
        words.getChildren().addAll(Ui.spacer(), Ui.row(6, facts.star(entry.item(), openAgain), Ui.spacer(),
                Ui.quiet(texts.get("dictionary.openWord"), Icon.BOOKS, () -> {
                    navigator.closeDialog();
                    navigator.openVocabulary(VocabularyFilter.ALL.withText(entry.item().details().term()));
                }),
                Ui.secondary(texts.get("button.close"), Icon.X, navigator::closeDialog)));
        words.setMinWidth(FACTS_WIDTH);
        words.setMaxWidth(FACTS_WIDTH);
        HBox card = Ui.row(28, pictures.ofWord(entry, LARGE_PICTURE, LARGE_PICTURE, CORNER), words);
        navigator.showDialog(card);
    }
}
