package com.lingotrack.ui.page;

import com.lingotrack.domain.Category;
import com.lingotrack.domain.CefrLevel;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.ItemType;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.PartOfSpeech;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.WordCard;
import com.lingotrack.service.CategoryService;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.VocabularyService;
import com.lingotrack.ui.FormDialog;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Ui;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import org.springframework.stereotype.Component;

/** Creating and editing of a word or a phrase. */
@Component
class WordFormDialog {

    private static final double WIDTH = 620;

    private final VocabularyService vocabulary;
    private final CategoryService categories;
    private final LearningTrackService tracks;
    private final WordPictureChooser pictures;
    private final FormDialog dialogs;
    private final Texts texts;

    WordFormDialog(VocabularyService vocabulary, CategoryService categories, LearningTrackService tracks,
                   WordPictureChooser pictures, FormDialog dialogs, Texts texts) {
        this.vocabulary = vocabulary;
        this.categories = categories;
        this.tracks = tracks;
        this.pictures = pictures;
        this.dialogs = dialogs;
        this.texts = texts;
    }

    /** @param categoryId category to choose in the form, may be null */
    void add(Navigator navigator, Long categoryId) {
        add(navigator, categoryId, created -> {
        });
    }

    /** @param added runs before the page is built again, so the page can prepare itself for the new word */
    void add(Navigator navigator, Long categoryId, Consumer<LearningItem> added) {
        LearningTrack track = tracks.findActive().orElseThrow();
        long trackId = track.id();
        Fields fields = new Fields(track, categoryId);
        dialogs.open(navigator, texts.get("word.add"), WIDTH, fields.build(null), () -> {
            LearningItem created = vocabulary.create(trackId, fields.read(false));
            added.accept(created);
            finish(navigator, texts.get("word.added", created.details().term()));
        });
    }

    void edit(Navigator navigator, LearningItem item) {
        Fields fields = new Fields(tracks.get(item.metadata().trackId()), item.details().categoryId());
        dialogs.open(navigator, texts.get("word.edit"), WIDTH, fields.build(item), () -> {
            vocabulary.update(item.id(), fields.read(item.details().favorite()));
            finish(navigator, texts.get("message.saved"));
        });
    }

    private static void finish(Navigator navigator, String message) {
        navigator.closeDialog();
        navigator.refresh();
        navigator.notify(message);
    }

    private final class Fields {

        private final ComboBox<ItemType> type = Choices.list(texts::of);
        private final ComboBox<Optional<PartOfSpeech>> partOfSpeech = Choices.optional(
                texts.get("word.noPartOfSpeech"), List.of(PartOfSpeech.values()), texts::of, null);
        private final ComboBox<Optional<Category>> category;
        private final TextField term = new TextField();
        private final TextField translation = new TextField();
        private final TextField pronunciation = new TextField();
        private final TextField ipa = new TextField();
        private final ComboBox<Optional<CefrLevel>> level = Choices.optional(
                texts.get("word.noLevel"), List.of(CefrLevel.values()), CefrLevel::name, null);
        private final TextField example = new TextField();
        private final TextField exampleTranslation = new TextField();
        private final TextField notes = new TextField();
        private final long trackId;
        private WordPictureChooser.Field picture;

        private Fields(LearningTrack track, Long categoryId) {
            trackId = track.id();
            List<Category> all = categories.findByTrack(track.id());
            type.getItems().setAll(ItemType.values());
            type.setValue(ItemType.WORD);
            partOfSpeech.disableProperty().bind(type.valueProperty().isNotEqualTo(ItemType.WORD));
            Category chosen = all.stream().filter(choice -> Long.valueOf(choice.id()).equals(categoryId))
                    .findFirst().orElse(null);
            category = Choices.optional(texts.get("word.noCategory"), all, choice -> choice.details().name(), chosen);
            example.setPromptText(texts.get("word.examplePrompt"));
            translation.setPromptText(texts.get("word.translationPrompt"));
        }

        private Node build(LearningItem itemOrNull) {
            if (itemOrNull != null) {
                fill(itemOrNull);
            }
            picture = pictures.build(trackId, term.textProperty(),
                    itemOrNull == null ? null : itemOrNull.details().image());
            return Ui.column(14,
                    PageLayout.pair(Ui.field(texts.get("word.term"), term),
                            Ui.field(texts.get("word.translation"), translation)),
                    Ui.field(texts.get("word.image"), picture.node()),
                    PageLayout.pair(Ui.field(texts.get("word.type"), type),
                            Ui.field(texts.get("word.partOfSpeech"), partOfSpeech)),
                    PageLayout.pair(Ui.field(texts.get("word.pronunciation"), pronunciation),
                            Ui.field(texts.get("word.ipa"), ipa)),
                    PageLayout.pair(Ui.field(texts.get("word.category"), category),
                            Ui.field(texts.get("word.level"), level)),
                    Ui.field(texts.get("word.example"), example),
                    Ui.field(texts.get("word.exampleTranslation"), exampleTranslation),
                    Ui.field(texts.get("word.notes"), notes));
        }

        private void fill(LearningItem item) {
            ItemDetails details = item.details();
            type.setValue(item.type());
            if (item instanceof WordCard word) {
                partOfSpeech.setValue(Optional.ofNullable(word.partOfSpeech()));
            }
            term.setText(details.term());
            translation.setText(details.translation());
            pronunciation.setText(details.pronunciation().reading());
            ipa.setText(details.pronunciation().ipa());
            level.setValue(Optional.ofNullable(details.level()));
            example.setText(details.example().sentence());
            exampleTranslation.setText(details.example().translation());
            notes.setText(details.notes());
        }

        private ItemDraft read(boolean favorite) {
            ItemDetails details = new ItemDetails(term.getText(), translation.getText(),
                    new Pronunciation(pronunciation.getText(), ipa.getText()), level.getValue().orElse(null),
                    new Example(example.getText(), exampleTranslation.getText()), notes.getText(),
                    category.getValue().map(Category::id).orElse(null), picture.read(), favorite);
            return type.getValue() == ItemType.WORD
                    ? ItemDraft.word(partOfSpeech.getValue().orElse(null), details)
                    : ItemDraft.phrase(details);
        }
    }
}
