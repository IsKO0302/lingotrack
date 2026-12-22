package com.lingotrack.ui.page;

import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.service.VocabularyService;
import com.lingotrack.ui.FormDialog;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.Ui;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Everything about one word next to the list: picture, example, progress and actions. */
@Component
class WordDetails {

    private static final double PICTURE_WIDTH = 348;
    private static final double PICTURE_HEIGHT = 260;

    private final VocabularyService vocabulary;
    private final WordFacts facts;
    private final WordFormDialog form;
    private final FormDialog dialogs;
    private final Pictures pictures;
    private final Texts texts;

    WordDetails(VocabularyService vocabulary, WordFacts facts, WordFormDialog form, FormDialog dialogs,
                Pictures pictures, Texts texts) {
        this.vocabulary = vocabulary;
        this.facts = facts;
        this.form = form;
        this.dialogs = dialogs;
        this.pictures = pictures;
        this.texts = texts;
    }

    Node build(VocabularyEntry entry, Navigator navigator) {
        VBox words = facts.build(entry);
        words.getChildren().add(actions(entry.item(), navigator));
        words.setStyle("-fx-padding: 0 22px 10px 22px;");
        VBox card = Ui.card(18, Pictures.joined(
                pictures.ofWord(entry, PICTURE_WIDTH, PICTURE_HEIGHT, 20), Side.BOTTOM), words);
        card.getStyleClass().add("picture-card");
        card.setMaxHeight(Region.USE_PREF_SIZE);
        return card;
    }

    private Node actions(LearningItem item, Navigator navigator) {
        HBox actions = Ui.row(4, facts.star(item, navigator::refresh));
        if (item.isArchived()) {
            actions.getChildren().add(Ui.iconButton(texts.get("button.restore"), Icon.ARROW_COUNTER_CLOCKWISE, () -> {
                vocabulary.restore(item.id());
                done(navigator, "word.restored", item);
            }));
        } else {
            actions.getChildren().add(Ui.iconButton(texts.get("button.archive"), Icon.ARCHIVE, () -> {
                vocabulary.archive(item.id());
                done(navigator, "word.archived", item);
            }));
        }
        actions.getChildren().addAll(
                Ui.iconButton(texts.get("button.delete"), Icon.TRASH, () -> askToDelete(item, navigator)),
                Ui.spacer(),
                Ui.secondary(texts.get("button.edit"), Icon.PENCIL_SIMPLE, () -> form.edit(navigator, item)));
        return actions;
    }

    private void askToDelete(LearningItem item, Navigator navigator) {
        dialogs.confirm(navigator, texts.get("question.delete", item.details().term()), texts.get("word.deleteText"),
                texts.get("button.delete"), () -> {
                    vocabulary.delete(item.id());
                    done(navigator, "word.deleted", item);
                });
    }

    private void done(Navigator navigator, String message, LearningItem item) {
        navigator.refresh();
        navigator.notify(texts.get(message, item.details().term()));
    }
}
