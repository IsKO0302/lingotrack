package com.lingotrack.ui.page;

import com.lingotrack.domain.CategoryColor;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.service.ImageAsset;
import com.lingotrack.service.ImageCatalog;
import com.lingotrack.service.WordPictureService;
import com.lingotrack.ui.FileDialogs;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.Ui;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** The picture of one word: shows it next to the word, replaces or removes it. */
@Component
class WordPictureChooser {

    private static final double WIDTH = 168;
    private static final double HEIGHT = 126;
    private static final double CORNER = 14;

    private final WordPictureService wordPictures;
    private final ImageCatalog catalog;
    private final ImageChooser library;
    private final Pictures pictures;
    private final FileDialogs files;
    private final Texts texts;

    WordPictureChooser(WordPictureService wordPictures, ImageCatalog catalog, ImageChooser library,
                       Pictures pictures, FileDialogs files, Texts texts) {
        this.wordPictures = wordPictures;
        this.catalog = catalog;
        this.library = library;
        this.pictures = pictures;
        this.files = files;
        this.texts = texts;
    }

    /**
     * @param term     what is typed in the form now, so it is always clear whose picture this is
     * @param selected picture of the saved word or null
     */
    Field build(long trackId, ObservableValue<String> term, ImageKey selected) {
        return new Field(trackId, term, selected);
    }

    final class Field {

        private final long trackId;
        private final ImageKey saved;
        private final StackPane preview = new StackPane();
        private final VBox offered = Ui.column(8);
        private final Label error = Ui.paragraph("", "form-error");
        private final Button remove = Ui.quiet(texts.get("picture.remove"), Icon.TRASH, () -> choose(null));
        private final VBox node;
        private ImageKey chosen;

        private Field(long trackId, ObservableValue<String> term, ImageKey selected) {
            this.trackId = trackId;
            this.saved = selected;
            Label word = Ui.label("", "heading");
            word.textProperty().bind(Bindings.createStringBinding(() -> term.getValue() == null
                    || term.getValue().isBlank() ? texts.get("picture.newWord") : term.getValue().strip(), term));
            FlowPane actions = new FlowPane(8, 8,
                    Ui.quiet(texts.get("picture.library"), Icon.IMAGE, this::toggleLibrary),
                    Ui.quiet(texts.get("picture.file"), Icon.UPLOAD_SIMPLE, this::addFile), remove);
            VBox side = Ui.column(10, word, Ui.paragraph(texts.get("picture.hint"), "soft"), actions);
            node = Ui.column(12, Ui.row(16, preview, Ui.grow(side)), error, offered);
            explain("");
            choose(selected);
        }

        Node node() {
            return node;
        }

        /** Null if the word stays without a picture. */
        ImageKey read() {
            return chosen;
        }

        private void choose(ImageKey keyOrNull) {
            show(keyOrNull);
            offered.getChildren().clear();
        }

        private void show(ImageKey keyOrNull) {
            Optional<Node> picture = Optional.ofNullable(keyOrNull)
                    .flatMap(key -> pictures.find(key, WIDTH, HEIGHT, CORNER));
            chosen = picture.isPresent() ? keyOrNull : null;
            preview.getChildren().setAll(
                    picture.orElseGet(() -> pictures.tile("?", CategoryColor.BLUE, WIDTH, HEIGHT, CORNER)));
            remove.setVisible(chosen != null);
            remove.setManaged(chosen != null);
            explain("");
        }

        private void toggleLibrary() {
            if (!offered.getChildren().isEmpty()) {
                offered.getChildren().clear();
                return;
            }
            // the picture the word had before can be taken back
            Stream<ImageAsset> before = Stream.ofNullable(saved).filter(key -> !key.isOwn())
                    .flatMap(key -> catalog.find(key).stream());
            List<ImageAsset> free = Stream.concat(before, wordPictures.findFree(trackId).stream()).toList();
            ImageChooser.Choice choice = library.build(free, chosen);
            choice.value().selectedToggleProperty().addListener((observed, old, now) -> show(choice.read()));
            offered.getChildren().setAll(Ui.paragraph(texts.get("picture.libraryHint"), "soft"), choice.node());
        }

        private void addFile() {
            Optional<Path> file = files.choosePicture(node, texts.get("picture.file"));
            if (file.isEmpty()) {
                return;
            }
            try {
                choose(wordPictures.add(file.get()));
            } catch (BusinessRuleException e) {
                explain(texts.of(e));
            }
        }

        private void explain(String text) {
            error.setText(text);
            error.setVisible(!text.isEmpty());
            error.setManaged(!text.isEmpty());
        }
    }
}
