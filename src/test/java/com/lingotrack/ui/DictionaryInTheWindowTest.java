package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.CefrLevel;
import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.service.LanguagePackService;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.OnboardingService;
import com.lingotrack.service.VocabularyService;
import java.util.List;
import java.util.Optional;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** The visual dictionary: languages, filters, pages, the large card and studying from it. */
class DictionaryInTheWindowTest extends WindowTest {

    private static final int PAGE = 20;
    private static final VocabularyFilter FIRST_PAGE =
            VocabularyFilter.ALL.withPicturesOnly(true).withSort(VocabularyFilter.Sort.ALPHABET);

    @Autowired
    private OnboardingService onboarding;
    @Autowired
    private LanguagePackService packs;
    @Autowired
    private LearningTrackService tracks;
    @Autowired
    private VocabularyService vocabulary;
    @Autowired
    private MainWindow window;
    @Autowired
    private Texts texts;

    @Test
    void onePageOfPicturesIsShownAndTheNextOneOnRequest() {
        LearningTrack track = openWithAllLanguages();
        List<String> first = terms(track, FIRST_PAGE);
        List<String> second = terms(track, FIRST_PAGE.withPage(2));

        assertThat(shownCards()).hasSize(PAGE);
        assertThat(shownTexts()).containsAll(first).doesNotContainAnyElementsOf(second);
        waitForPictures();
        photograph("dictionary");

        press(texts.get("pager.next"));

        assertThat(shownTexts()).containsAll(second).doesNotContainAnyElementsOf(first);
    }

    @Test
    void anotherLanguageShowsItsOwnWordsFromTheFirstPage() {
        openWithAllLanguages();

        for (String language : List.of("tr", "en", "ru")) {
            press(texts.language(language));

            LearningTrack active = tracks.findActive().orElseThrow();
            assertThat(active.details().languages().target()).isEqualTo(language);
            assertThat(shownTexts()).containsAll(terms(active, FIRST_PAGE));
            waitForPictures();
            photograph("dictionary-" + language);
            press(texts.get("pager.next"));
        }
    }

    @Test
    void filtersNarrowTheCards() {
        LearningTrack track = openWithAllLanguages();

        chooseLevel(CefrLevel.B1);
        assertThat(shownTexts()).contains(texts.get("vocabulary.found",
                vocabulary.search(track.id(), FIRST_PAGE.withLevel(CefrLevel.B1)).total()));

        search("чай");
        assertThat(shownCards()).isEmpty();
        assertThat(shownTexts()).contains(texts.get("vocabulary.nothingFound"));
    }

    @Test
    void largeCardShowsEverythingAndTakesAStar() {
        LearningTrack track = openWithAllLanguages();
        VocabularyEntry entry = vocabulary.search(track.id(), FIRST_PAGE).items().getFirst();

        press(entry.item().details().term() + " – " + entry.item().details().translation());

        assertThat(shownTexts()).contains(entry.item().details().pronunciation().display(),
                entry.item().details().example().withoutMark(), entry.item().details().example().translation(),
                entry.category().details().name());
        photograph("dictionary-card");
        press(texts.get("word.favorite"));
        assertThat(vocabulary.get(entry.item().id()).item().details().favorite()).isTrue();
        press(texts.get("button.close"));
        press(texts.get("vocabulary.favorites"));
        assertThat(shownCards()).hasSize(1);
    }

    @Test
    void picturesBecomeAQuiz() {
        openWithAllLanguages();

        press(texts.of(PracticeMode.PICTURE_TO_WORD));

        assertThat(shownTexts()).contains(texts.get("question.PICTURE_TO_WORD"), "1 / 10");
    }

    @Test
    void missingLanguageIsAddedAsANewTrack() {
        LearningTrack turkish = onboarding.start(profile("ru"),
                new TrackDetails("Турецкий", "", new LanguagePair("ru", "tr"), TrackGoals.DEFAULT), true);
        open();

        press(texts.language("en"));
        assertThat(shownTexts()).contains(texts.get("dictionary.noTrack", texts.language("en")));
        assertThat(tracks.findActive()).map(LearningTrack::id).contains(turkish.id());
        photograph("dictionary-no-track");
        press(texts.get("dictionary.startTrack", texts.language("en")));

        LearningTrack english = packs.findTrack("en").orElseThrow();
        assertThat(english.active()).isTrue();
        assertThat(english.details().languages().source()).isEqualTo("ru");
        assertThat(shownCards()).hasSize(PAGE);
    }

    @Test
    void readyWordsAreOfferedInATrackThatDoesNotHaveThem() {
        LearningTrack track = onboarding.start(profile("ru"),
                new TrackDetails("Турецкий", "", new LanguagePair("ru", "tr"), TrackGoals.DEFAULT), false);
        open();
        assertThat(shownTexts()).contains(texts.get("dictionary.empty"));

        press(texts.get("dictionary.addMissing"));

        assertThat(packs.countMissing(track.id())).isZero();
        assertThat(shownCards()).hasSize(PAGE);
        assertThat(shownTexts()).doesNotContain(texts.get("dictionary.addMissing"));
    }

    private LearningTrack openWithAllLanguages() {
        LearningTrack track = onboarding.startDemo(profile("tr"));
        open();
        return track;
    }

    private static ProfileDetails profile(String nativeLanguage) {
        return new ProfileDetails("Deniz", nativeLanguage, Theme.LIGHT, InterfaceLanguage.TR);
    }

    private void open() {
        onScreen(() -> {
            window.open(Section.DICTIONARY);
            return null;
        });
        settle();
        settle();
    }

    private List<String> terms(LearningTrack track, VocabularyFilter filter) {
        return vocabulary.search(track.id(), filter).items().stream()
                .map(entry -> entry.item().details().term()).toList();
    }

    private List<Button> shownCards() {
        return onScreen(() -> all(Button.class).stream()
                .filter(button -> button.getStyleClass().contains("dictionary-card")).toList());
    }

    @SuppressWarnings("unchecked")
    private void chooseLevel(CefrLevel level) {
        onScreen(() -> {
            ComboBox<Optional<CefrLevel>> list = all(ComboBox.class).stream()
                    .filter(box -> box.getItems().contains(Optional.of(level))).findFirst().orElseThrow();
            list.setValue(Optional.of(level));
            return null;
        });
        settle();
    }

    private void search(String text) {
        onScreen(() -> {
            all(TextField.class).stream().filter(Node::isVisible)
                    .filter(field -> texts.get("vocabulary.search").equals(field.getPromptText()))
                    .findFirst().orElseThrow().setText(text);
            return null;
        });
        settle();
        settle();
    }
}
