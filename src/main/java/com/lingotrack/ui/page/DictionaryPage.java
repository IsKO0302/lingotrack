package com.lingotrack.ui.page;

import com.lingotrack.domain.Category;
import com.lingotrack.domain.CefrLevel;
import com.lingotrack.domain.ItemType;
import com.lingotrack.domain.LearningStatus;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.Page;
import com.lingotrack.domain.PartOfSpeech;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import com.lingotrack.service.CategoryService;
import com.lingotrack.service.LanguagePackService;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.PackReport;
import com.lingotrack.service.VocabularyService;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.SectionPage;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Motion;
import com.lingotrack.ui.component.Ui;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleFunction;
import javafx.animation.PauseTransition;
import javafx.scene.Node;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.springframework.stereotype.Component;

/**
 * Words as pictures. These are the ordinary words of the active track, so learning here and on the other pages is
 * the same. One page has twenty cards: only their pictures are read, however large the collection is.
 */
@Component
public class DictionaryPage implements SectionPage {

    private static final Duration TYPING_PAUSE = Duration.millis(220);
    private static final VocabularyFilter EVERYTHING =
            VocabularyFilter.ALL.withPicturesOnly(true).withSort(VocabularyFilter.Sort.ALPHABET);
    private static final double SMALLEST_CARD = 184;
    private static final int ROUND_SIZE = 10;

    /** What the user calls a kind of word: a part of speech or a phrase. */
    private record Kind(ItemType type, PartOfSpeech partOfSpeech) {

        private static List<Kind> all() {
            List<Kind> kinds = new ArrayList<>(Arrays.stream(PartOfSpeech.values())
                    .map(part -> new Kind(ItemType.WORD, part)).toList());
            kinds.add(new Kind(ItemType.PHRASE, null));
            return kinds;
        }

        private static Kind of(VocabularyFilter filter) {
            return filter.type() == null ? null : new Kind(filter.type(), filter.partOfSpeech());
        }
    }

    private final VocabularyService vocabulary;
    private final CategoryService categories;
    private final LearningTrackService tracks;
    private final LanguagePackService packs;
    private final DictionaryCard card;
    private final Pager pager;
    private final Texts texts;

    private VocabularyFilter filter = EVERYTHING;
    /** A language that was chosen although there is no track for it yet, and the track that was active then. */
    private String languageWithoutTrack;
    private long activeThen;

    DictionaryPage(VocabularyService vocabulary, CategoryService categories, LearningTrackService tracks,
                   LanguagePackService packs, DictionaryCard card, Pager pager, Texts texts) {
        this.vocabulary = vocabulary;
        this.categories = categories;
        this.tracks = tracks;
        this.packs = packs;
        this.card = card;
        this.pager = pager;
        this.texts = texts;
    }

    @Override
    public Section section() {
        return Section.DICTIONARY;
    }

    public void showEverything() {
        filter = EVERYTHING;
        languageWithoutTrack = null;
    }

    @Override
    public Node build(Navigator navigator) {
        return new View(navigator, tracks.findActive().orElseThrow()).build();
    }

    /** One visit of the page. Only the cards are built again while the user types. */
    private final class View {

        private final Navigator navigator;
        private final LearningTrack track;
        private final List<Category> all;
        private final VBox cards = Ui.column(18);

        private View(Navigator navigator, LearningTrack track) {
            this.navigator = navigator;
            this.track = track;
            this.all = categories.findByTrack(track.id());
            if (filter.categoryId() != null && chosenCategory() == null) {
                filter = filter.withCategory(null); // it belongs to another track or was deleted
            }
            if (activeThen != track.id()) {
                languageWithoutTrack = null; // another track was chosen in the side menu
            }
        }

        private Node build() {
            HBox header = PageLayout.header(
                    texts.get("section.DICTIONARY"), texts.get("dictionary.intro"), languages());
            if (languageWithoutTrack != null) {
                return PageLayout.page(header, offerTrack(languageWithoutTrack));
            }
            VBox page = Ui.column(18, study(), filters(), cards);
            missingWords().ifPresent(page.getChildren()::addFirst);
            reload();
            return PageLayout.page(header, page);
        }

        private Node languages() {
            ToggleGroup group = new ToggleGroup();
            HBox chips = Ui.row(8);
            for (String language : packs.languages()) {
                boolean shown = languageWithoutTrack == null
                        ? language.equals(track.details().languages().target())
                        : language.equals(languageWithoutTrack);
                ToggleButton chip = WordChooser.chip(group, language, texts.language(language), shown);
                chip.setMinWidth(Region.USE_PREF_SIZE);
                chip.setOnAction(event -> choose(language));
                chips.getChildren().add(chip);
            }
            return chips;
        }

        /** The dictionary always shows the track that is studied, so another language means another track. */
        private void choose(String language) {
            Optional<LearningTrack> other = packs.findTrack(language);
            languageWithoutTrack = other.isPresent() ? null : language;
            activeThen = track.id();
            filter = filter.withPage(1);
            other.filter(found -> !found.active()).ifPresent(found -> tracks.activate(found.id()));
            navigator.refresh();
        }

        private Node offerTrack(String language) {
            String name = texts.language(language);
            return Ui.card(16, Ui.paragraph(texts.get("dictionary.noTrack", name), "heading"),
                    Ui.paragraph(texts.get("dictionary.noTrackText"), "soft"),
                    Ui.primary(texts.get("dictionary.startTrack", name), Icon.PLUS, () -> {
                        LearningTrack started = packs.startTrack(language);
                        showEverything();
                        navigator.refresh();
                        navigator.notify(texts.get("dictionary.trackStarted", texts.trackName(started.details())));
                    }));
        }

        /** Ready words that this track does not have yet, for example in a track from an older version. */
        private Optional<Node> missingWords() {
            int missing = packs.countMissing(track.id());
            if (missing == 0) {
                return Optional.empty();
            }
            HBox offer = Ui.row(14, Icon.SPARKLE.view(24),
                    Ui.grow(Ui.paragraph(texts.get("dictionary.missing", missing))),
                    Ui.secondary(texts.get("dictionary.addMissing"), Icon.PLUS, () -> {
                        PackReport report = packs.addTo(track.id());
                        navigator.refresh();
                        navigator.notify(texts.get("dictionary.added", report.added()));
                    }));
            offer.getStyleClass().add("card");
            return Optional.of(offer);
        }

        /** The same words as questions: the chosen category, otherwise the whole track. */
        private Node study() {
            return Ui.row(10, Ui.label(texts.get("dictionary.study"), "soft"),
                    studyButton(PracticeMode.PICTURE_TO_WORD, Icon.IMAGE),
                    studyButton(PracticeMode.WORD_TO_PICTURE, Icon.EYE),
                    studyButton(PracticeMode.PICTURE_CARDS, Icon.CARDS));
        }

        private Node studyButton(PracticeMode mode, Icon icon) {
            return Ui.secondary(texts.of(mode), icon, () -> navigator.startSession(mode, filter.categoryId() == null
                    ? new WordSelection(WordSource.ALL, null, ROUND_SIZE, true)
                    : new WordSelection(WordSource.CATEGORY, filter.categoryId(), ROUND_SIZE, true)));
        }

        private Node filters() {
            TextField search = new TextField(filter.text());
            search.setPromptText(texts.get("vocabulary.search"));
            search.setMinWidth(150);
            PauseTransition pause = new PauseTransition(TYPING_PAUSE);
            pause.setOnFinished(event -> {
                if (search.getScene() != null) { // otherwise the page was left before the pause ended
                    change(filter.withText(search.getText()));
                }
            });
            search.textProperty().addListener((text, before, now) -> pause.playFromStart());
            ToggleButton favorites = new ToggleButton("", Icon.STAR.view(18));
            favorites.getStyleClass().add("chip");
            favorites.setAccessibleText(texts.get("vocabulary.favorites"));
            Ui.hint(favorites, texts.get("vocabulary.favorites"));
            favorites.setSelected(filter.favoritesOnly());
            favorites.setOnAction(event -> change(filter.withFavoritesOnly(favorites.isSelected())));
            return Ui.row(10, Icon.MAGNIFYING_GLASS.view(22), Ui.grow(search),
                    list(Choices.filter(texts.get("dictionary.anyCategory"), all, choice -> choice.details().name(),
                            chosenCategory(), next -> change(filter.withCategory(next == null ? null : next.id())))),
                    list(Choices.filter(texts.get("dictionary.anyKind"), Kind.all(), this::nameOf, Kind.of(filter),
                            next -> change(filter.withKind(next == null ? null : next.type(),
                                    next == null ? null : next.partOfSpeech())))),
                    list(Choices.filter(texts.get("dictionary.anyLevel"), List.of(CefrLevel.values()),
                            CefrLevel::name, filter.level(), next -> change(filter.withLevel(next)))),
                    list(Choices.filter(texts.get("dictionary.anyStatus"),
                            List.of(LearningStatus.NEW, LearningStatus.LEARNING, LearningStatus.MASTERED), texts::of,
                            filter.status(), next -> change(filter.withStatus(next)))),
                    favorites);
        }

        private Node list(Region box) {
            box.setMinWidth(142);
            box.setMaxWidth(170);
            return box;
        }

        private String nameOf(Kind kind) {
            return kind.partOfSpeech() == null ? texts.of(kind.type()) : texts.of(kind.partOfSpeech());
        }

        private Category chosenCategory() {
            return all.stream().filter(category -> Long.valueOf(category.id()).equals(filter.categoryId()))
                    .findFirst().orElse(null);
        }

        private void change(VocabularyFilter next) {
            filter = next;
            reload();
        }

        private void reload() {
            Page<VocabularyEntry> page = vocabulary.search(track.id(), filter);
            if (page.items().isEmpty()) {
                cards.getChildren().setAll(Ui.card(0, Ui.paragraph(texts.get(
                        filter.equals(EVERYTHING) ? "dictionary.empty" : "vocabulary.nothingFound"), "soft")));
                return;
            }
            cards.getChildren().setAll(
                    Ui.row(0, Ui.grow(Ui.label(texts.get("vocabulary.found", page.total()), "soft", "small")),
                            pager.build(page, this::turn)),
                    PageLayout.grid(SMALLEST_CARD, page.items().stream()
                            .<DoubleFunction<Node>>map(entry -> width -> card.small(entry, width, navigator))
                            .toList()));
            if (page.count() > 1) {
                cards.getChildren().add(pager.build(page, this::turn));
            }
        }

        private void turn(int number) {
            change(filter.withPage(number));
            Motion.appear(cards);
        }
    }
}
