package com.lingotrack.ui.page;

import com.lingotrack.domain.Category;
import com.lingotrack.domain.LearningStatus;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.Page;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.domain.VocabularyFilter.Sort;
import com.lingotrack.service.CategoryService;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.ScreenIllustration;
import com.lingotrack.service.VocabularyService;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.SectionPage;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Motion;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.Ui;
import java.util.List;
import java.util.Optional;
import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.springframework.stereotype.Component;

/** Words and phrases: search, filters, the list and the details of the chosen word. */
@Component
public class VocabularyPage implements SectionPage {

    /** The list follows the typing, but not every single letter. */
    private static final Duration TYPING_PAUSE = Duration.millis(220);
    private static final VocabularyFilter EVERYTHING =
            VocabularyFilter.ALL.withSort(Sort.ALPHABET);
    private static final double THUMBNAIL = 46;
    private static final double DETAILS_WIDTH = 348;

    private final VocabularyService vocabulary;
    private final CategoryService categories;
    private final LearningTrackService tracks;
    private final WordFormDialog wordForm;
    private final WordDetails details;
    private final Pager pager;
    private final StudyViews views;
    private final Pictures pictures;
    private final Texts texts;

    private VocabularyFilter filter = EVERYTHING;
    private Long selectedId;
    /** A word that was just written. The list is long, so it may stand on another page of it. */
    private Long addedId;

    VocabularyPage(VocabularyService vocabulary, CategoryService categories, LearningTrackService tracks,
                   WordFormDialog wordForm, WordDetails details, Pager pager, StudyViews views, Pictures pictures,
                   Texts texts) {
        this.vocabulary = vocabulary;
        this.categories = categories;
        this.tracks = tracks;
        this.wordForm = wordForm;
        this.details = details;
        this.pager = pager;
        this.views = views;
        this.pictures = pictures;
        this.texts = texts;
    }

    @Override
    public Section section() {
        return Section.VOCABULARY;
    }

    public void showEverything() {
        showOnly(EVERYTHING);
    }

    public void showOnly(VocabularyFilter next) {
        filter = next;
        selectedId = null;
    }

    @Override
    public Node build(Navigator navigator) {
        return new View(navigator, tracks.findActive().orElseThrow()).build();
    }

    /** One visit of the page. Only the list is built again while the user types. */
    private final class View {

        private final Navigator navigator;
        private final LearningTrack track;
        private final List<Category> all;
        private final VBox list = Ui.card(4);
        private final StackPane side = new StackPane();

        private View(Navigator navigator, LearningTrack track) {
            this.navigator = navigator;
            this.track = track;
            this.all = categories.findByTrack(track.id());
            if (filter.categoryId() != null && all.stream().noneMatch(this::isChosen)) {
                showEverything(); // the category belongs to another track or was deleted
            }
        }

        private Node build() {
            side.setMinWidth(DETAILS_WIDTH);
            side.setMaxWidth(DETAILS_WIDTH);
            side.setAlignment(Pos.TOP_CENTER);
            Long added = addedId;
            addedId = null;
            selectedId = added == null ? selectedId : added;
            reload();
            if (added != null && !added.equals(selectedId)) {
                unselectRows();
                show(vocabulary.get(added));
            }
            return PageLayout.page(header(), tools(), PageLayout.sideBySide(Ui.grow(list), side));
        }

        private Node header() {
            HBox header = PageLayout.header(texts.get("section.VOCABULARY"),
                    texts.get("vocabulary.intro", texts.trackName(track.details())),
                    Ui.primary(texts.get("word.add"), Icon.PLUS,
                            () -> addWord(filter.categoryId())));
            pictures.find(ScreenIllustration.VOCABULARY, 112, 84, 18)
                    .ifPresent(picture -> header.getChildren().addFirst(picture));
            return header;
        }

        private void addWord(Long categoryId) {
            wordForm.add(navigator, categoryId, created -> addedId = created.id());
        }

        private Node tools() {
            TextField search = new TextField(filter.text());
            search.setPromptText(texts.get("vocabulary.search"));
            PauseTransition pause = new PauseTransition(TYPING_PAUSE);
            pause.setOnFinished(event -> {
                if (search.getScene() != null) { // otherwise the page was left before the pause ended
                    change(filter.withText(search.getText()));
                }
            });
            search.textProperty().addListener((text, before, now) -> pause.playFromStart());

            ComboBox<Optional<LearningStatus>> status = Choices.filter(texts.get("vocabulary.anyStatus"),
                    List.of(LearningStatus.values()), texts::of, filter.status(),
                    next -> change(filter.withStatus(next)));

            ComboBox<Sort> sort = Choices.list(texts::of);
            sort.getItems().setAll(Sort.values());
            sort.setValue(filter.sort());
            sort.valueProperty().addListener((value, before, now) -> change(filter.withSort(now)));

            ToggleButton favorites = new ToggleButton(texts.get("vocabulary.favorites"), Icon.STAR.view(18));
            favorites.getStyleClass().add("chip");
            favorites.setSelected(filter.favoritesOnly());
            favorites.setOnAction(event -> change(filter.withFavoritesOnly(favorites.isSelected())));
            ComboBox<Optional<Category>> category = Choices.filter(texts.get("vocabulary.anyCategory"), all,
                    choice -> choice.details().name(), all.stream().filter(this::isChosen).findFirst().orElse(null),
                    next -> change(filter.withCategory(next == null ? null : next.id())));
            category.setMinWidth(190);
            status.setMinWidth(160);
            sort.setMinWidth(160);
            favorites.setMinWidth(130);
            return Ui.row(12, Icon.MAGNIFYING_GLASS.view(22), Ui.grow(search), category, status, sort,
                    favorites);
        }

        private boolean isChosen(Category category) {
            return Long.valueOf(category.id()).equals(filter.categoryId());
        }

        private void change(VocabularyFilter next) {
            filter = next;
            reload();
        }

        private void turn(int number) {
            change(filter.withPage(number));
            Motion.appear(list);
        }

        private void reload() {
            Page<VocabularyEntry> page = vocabulary.search(track.id(), filter);
            list.getChildren().setAll(Ui.label(texts.get("vocabulary.found", page.total()), "soft", "small"));
            if (page.items().isEmpty()) {
                list.getChildren().setAll(empty());
                side.getChildren().clear();
                return;
            }
            VocabularyEntry chosen = page.items().stream()
                    .filter(entry -> Long.valueOf(entry.item().id()).equals(selectedId))
                    .findFirst().orElse(page.items().getFirst());
            page.items().forEach(entry -> list.getChildren().add(row(entry, entry == chosen)));
            if (page.count() > 1) {
                list.getChildren().add(pager.build(page, this::turn));
            }
            show(chosen);
        }

        private Node row(VocabularyEntry entry, boolean selected) {
            VBox words = Ui.column(2, Ui.label(entry.item().details().term(), "strong"),
                    Ui.label(entry.item().details().translation(), "soft", "small"));
            HBox row = Ui.row(14, pictures.ofWordLater(entry, THUMBNAIL, THUMBNAIL, 12), Ui.grow(words));
            if (entry.item().details().favorite()) {
                row.getChildren().add(Ui.styled(Icon.STAR_FILL.view(16), "favorite-mark"));
            }
            if (entry.category() != null) {
                row.getChildren().add(views.badge(entry.category()));
            }
            row.getChildren().add(views.boxScale(entry.item()));
            row.getStyleClass().addAll("list-row", "clickable");
            if (selected) {
                row.getStyleClass().add("selected");
            }
            row.setOnMouseClicked(event -> {
                unselectRows();
                row.getStyleClass().add("selected");
                show(entry);
                Motion.change(side);
            });
            return row;
        }

        private void unselectRows() {
            list.getChildren().forEach(row -> row.getStyleClass().remove("selected"));
        }

        private void show(VocabularyEntry entry) {
            selectedId = entry.item().id();
            side.getChildren().setAll(details.build(entry, navigator));
        }

        private Node empty() {
            boolean noWords = filter.withSort(Sort.ALPHABET).equals(EVERYTHING);
            VBox empty = Ui.column(16);
            pictures.find(ScreenIllustration.VOCABULARY_EMPTY, 320, 240, 20).ifPresent(empty.getChildren()::add);
            empty.getChildren().add(Ui.paragraph(
                    texts.get(noWords ? "vocabulary.empty" : "vocabulary.nothingFound"), "soft"));
            if (noWords) {
                empty.getChildren().add(Ui.primary(texts.get("word.add"), Icon.PLUS,
                        () -> addWord(null)));
            }
            empty.setAlignment(Pos.CENTER);
            empty.setStyle("-fx-padding: 30px;");
            return empty;
        }
    }
}
