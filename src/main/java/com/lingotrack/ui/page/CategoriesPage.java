package com.lingotrack.ui.page;

import com.lingotrack.domain.Category;
import com.lingotrack.domain.CategoryColor;
import com.lingotrack.domain.CategoryDetails;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.service.CategoryService;
import com.lingotrack.service.ImageCatalog;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.ProgressService;
import com.lingotrack.ui.FormDialog;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.SectionPage;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.Ui;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.DoubleFunction;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Groups of words as large picture cards. */
@Component
class CategoriesPage implements SectionPage {

    private static final double SMALLEST_CARD = 270;
    private static final double PICTURE_SHAPE = 0.62;
    private static final double CORNER = 20;
    private static final double FORM_WIDTH = 520;
    private static final String PICTURES = "categories";

    private final CategoryService categories;
    private final LearningTrackService tracks;
    private final ProgressService progress;
    private final ImageCatalog catalog;
    private final ImageChooser images;
    private final FormDialog dialogs;
    private final Pictures pictures;
    private final Texts texts;

    CategoriesPage(CategoryService categories, LearningTrackService tracks, ProgressService progress,
                   ImageCatalog catalog, ImageChooser images, FormDialog dialogs, Pictures pictures,
                   Texts texts) {
        this.categories = categories;
        this.tracks = tracks;
        this.progress = progress;
        this.catalog = catalog;
        this.images = images;
        this.dialogs = dialogs;
        this.pictures = pictures;
        this.texts = texts;
    }

    @Override
    public Section section() {
        return Section.CATEGORIES;
    }

    @Override
    public Node build(Navigator navigator) {
        LearningTrack track = tracks.findActive().orElseThrow();
        List<Category> all = categories.findByTrack(track.id());
        Map<Long, Integer> words = progress.countWordsByCategory(track.id());
        List<DoubleFunction<Node>> cards = all.stream()
                .<DoubleFunction<Node>>map(category -> width ->
                        card(category, words.getOrDefault(category.id(), 0), width, navigator))
                .toList();
        return PageLayout.page(
                PageLayout.header(texts.get("section.CATEGORIES"),
                        texts.get("category.intro", texts.trackName(track.details())),
                        Ui.primary(texts.get("category.add"), Icon.PLUS, () -> openForm(navigator, null))),
                all.isEmpty()
                        ? Ui.card(8, Ui.paragraph(texts.get("category.empty"), "soft"))
                        : PageLayout.grid(SMALLEST_CARD, cards));
    }

    private Node card(Category category, int words, double width, Navigator navigator) {
        CategoryDetails details = category.details();
        double height = width * PICTURE_SHAPE;
        Node picture = Optional.ofNullable(details.image())
                .flatMap(key -> pictures.findLater(key, width, height, CORNER))
                .orElseGet(() -> pictures.tile(details.name(), details.color(), width, height, CORNER));
        Pictures.joined(picture, Side.BOTTOM);
        HBox bottom = Ui.row(2,
                Ui.grow(Ui.column(1, Ui.label(details.name(), "subheading"),
                        Ui.label(texts.get("category.words", words), "soft", "small"))),
                Ui.iconButton(texts.get("button.edit"), Icon.PENCIL_SIMPLE, () -> openForm(navigator, category)),
                Ui.iconButton(texts.get("button.delete"), Icon.TRASH, () -> askToDelete(category, words, navigator)));
        bottom.setStyle("-fx-padding: 0 8px 0 18px;");
        VBox card = Ui.card(12, picture, bottom);
        card.getStyleClass().addAll("picture-card", "lift-card");
        card.setPrefWidth(width);
        card.setOnMouseClicked(event -> navigator.openVocabulary(
                VocabularyFilter.ALL.withCategory(category.id()).withSort(VocabularyFilter.Sort.ALPHABET)));
        return card;
    }

    private void openForm(Navigator navigator, Category categoryOrNull) {
        CategoryDetails details = categoryOrNull == null ? null : categoryOrNull.details();
        TextField name = new TextField(details == null ? "" : details.name());
        ComboBox<CategoryColor> color = Choices.list(texts::of);
        color.getItems().setAll(CategoryColor.values());
        color.setValue(details == null ? CategoryColor.BLUE : details.color());
        ImageChooser.Choice image = images.build(catalog.findIn(PICTURES),
                details == null ? null : details.image());
        VBox fields = Ui.column(14,
                PageLayout.pair(Ui.field(texts.get("category.name"), name),
                        Ui.field(texts.get("category.color"), color)),
                Ui.field(texts.get("category.image"), image.node()));
        dialogs.open(navigator, texts.get(details == null ? "category.add" : "category.edit"), FORM_WIDTH, fields,
                () -> {
                    save(categoryOrNull, new CategoryDetails(name.getText(), color.getValue(), image.read()));
                    navigator.closeDialog();
                    navigator.refresh();
                    navigator.notify(texts.get("message.saved"));
                });
    }

    private void save(Category categoryOrNull, CategoryDetails details) {
        if (categoryOrNull == null) {
            categories.create(tracks.findActive().orElseThrow().id(), details);
        } else {
            categories.update(categoryOrNull.id(), details);
        }
    }

    private void askToDelete(Category category, int words, Navigator navigator) {
        dialogs.confirm(navigator, texts.get("question.delete", category.details().name()),
                texts.get("category.deleteText", words), texts.get("button.delete"), () -> {
                    categories.delete(category.id());
                    navigator.refresh();
                    navigator.notify(texts.get("category.deleted", category.details().name()));
                });
    }
}
