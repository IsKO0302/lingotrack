package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.CefrLevel;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.PartOfSpeech;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.domain.WordCard;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.OnboardingService;
import com.lingotrack.service.ProfileService;
import com.lingotrack.service.VocabularyService;
import java.util.List;
import java.util.Optional;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

/** Small steps of every day that went wrong in the final audit. The numbers are the ones of FINAL_QA_AUDIT.md. */
class EverydayUseInTheWindowTest extends WindowTest {

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private LearningTrackService tracks;

    @Autowired
    private VocabularyService vocabulary;

    @Autowired
    private ProfileService profiles;

    @Autowired
    private MainWindow window;

    /** QA-06 */
    @Test
    void enterStartsTheFormThatIsOpen() {
        assertThat(defaultButton()).isEqualTo("Örnek kelimelerle başla");

        press("Kendi dilimi seçeceğim");
        assertThat(defaultButton()).isEqualTo("Başla");

        press("Kendi dilimi seçeceğim");
        assertThat(defaultButton()).isEqualTo("Örnek kelimelerle başla");
    }

    /** QA-07 */
    @ParameterizedTest
    @CsvSource(value = {"500, 200", "0, 1", "'', 10", "7, 7"})
    void numberFieldShowsWhatWillBeSaved(String typed, int saved) {
        LearningTrack track = openDemo(Section.SETTINGS);

        Spinner<?> answers = onScreen(() -> all(Spinner.class).getFirst());
        onScreen(() -> {
            answers.requestFocus();
            answers.getEditor().setText(typed);
            answers.commitValue(); // JavaFX does this when the field loses the focus
            return null;
        });
        onScreen(() -> {
            saveButtonBelow(answers).fire();
            return null;
        });
        settle();
        assertThat(tracks.get(track.id()).details().goals().dailyAnswers()).isEqualTo(saved);
        assertThat(onScreen(() -> all(Spinner.class).getFirst().getEditor().getText()))
                .isEqualTo(String.valueOf(saved));
    }

    /** QA-09 */
    @Test
    void offerForAMissingLanguageDisappearsWithAnotherTrack() {
        openDemo(Section.DICTIONARY);
        LearningTrack english = trackOf("en");
        tracks.archive(english.id());
        press("İngilizce");
        assertThat(shownTexts()).contains("İngilizce için henüz bir parkurun yok.");

        onScreen(() -> {
            tracks.activate(trackOf("tr").id());
            window.refresh();
            return null;
        });
        settle();

        assertThat(shownTexts()).doesNotContain("İngilizce için henüz bir parkurun yok.");
    }

    /** QA-10 */
    @ParameterizedTest
    @CsvSource({"VOCABULARY", "DICTIONARY"})
    void unfinishedSearchEndsWithThePage(Section section) {
        openDemo(section);

        onScreen(() -> {
            all(TextField.class).getFirst().setText("zzz");
            window.open(Section.DASHBOARD);
            window.open(section);
            return null;
        });
        settle();
        onScreen(() -> {
            window.refresh();
            return null;
        });
        settle();

        assertThat(onScreen(() -> all(TextField.class).getFirst().getText())).isEmpty();
        assertThat(shownTexts()).doesNotContain("Bu aramaya uygun kelime yok.");
    }

    /** QA-11 */
    @Test
    void pageStaysWhereItWasAfterAChangeButAnotherOneStartsAtTheTop() {
        openDemo(Section.DICTIONARY);
        onScreen(() -> {
            all(ScrollPane.class).getFirst().setVvalue(0.8);
            return null;
        });

        onScreen(() -> {
            window.refresh();
            return null;
        });
        settle();
        assertThat(scrolled()).isBetween(0.75, 0.85);

        onScreen(() -> {
            window.open(Section.VOCABULARY);
            return null;
        });
        settle();
        assertThat(scrolled()).isZero();
    }

    /** QA-12 */
    @Test
    void categoryAndPartOfSpeechCanBeRemoved() {
        LearningTrack track = openDemo(Section.VOCABULARY);
        long id = first(track, "автобус").item().id();
        press("Düzenle");

        choose("Kategori", Optional.empty());
        choose("Sözcük türü", Optional.empty());
        press("Kaydet");

        VocabularyEntry bus = vocabulary.get(id);
        assertThat(bus.category()).isNull();
        assertThat(((WordCard) bus.item()).partOfSpeech()).isNull();
    }

    /** QA-13 */
    @Test
    void namesGivenByTheProgramFollowTheLanguageOfTheMenus() {
        openDemo(Section.TRACKS);
        tracks.create(new TrackDetails("Fransızcam", "", new LanguagePair("tr", "fr"), TrackGoals.DEFAULT));
        profiles.update(new ProfileDetails("Deniz", "tr", Theme.LIGHT, InterfaceLanguage.RU));
        onScreen(() -> {
            window.refresh();
            return null;
        });
        settle();

        assertThat(shownTexts()).contains("Турецкий → Русский", "Fransızcam", "Знаю турецкий, учу русский")
                .doesNotContain("Türkçe → Rusça");
        press("Добавить язык");
        assertThat(onScreen(() -> all(TextField.class).stream().map(TextField::getText).toList()))
                .contains("Турецкий → Английский");
        choose("Язык, который учу", "de");
        press("Сохранить");

        assertThat(shownTexts()).contains("Турецкий → Немецкий");
        assertThat(trackOf("de").details().name()).isEqualTo("Türkçe → Almanca");
    }

    /**
     * Found in the live check: UI Automation, like some screen readers, first takes the choice of the list away and then
     * chooses the new language. The empty moment reached the profile and showed an error.
     */
    @Test
    void languageListWithoutAChoiceForAMomentShowsNoError() {
        openDemo(Section.SETTINGS);

        onScreen(() -> {
            ComboBox<?> list = all(ComboBox.class).stream()
                    .filter(box -> box.getItems().contains(InterfaceLanguage.RU))
                    .findFirst().orElseThrow();
            // in its own turn, as a real choice: an error then reaches the window and not this test
            Platform.runLater(() -> {
                list.getSelectionModel().clearSelection();
                list.getSelectionModel().select(list.getItems().indexOf(InterfaceLanguage.RU));
            });
            return null;
        });
        settle();

        assertThat(shownTexts()).contains("Настройки").doesNotContain("Bir şeyler ters gitti", "Что-то пошло не так");
        assertThat(profiles.find().orElseThrow().details().interfaceLanguage()).isEqualTo(InterfaceLanguage.RU);
    }

    /** QA-04 */
    @Test
    void longTextsStayInsideTheCard() {
        LearningTrack track = openDemo(Section.DASHBOARD);
        vocabulary.create(track.id(), ItemDraft.word(PartOfSpeech.NOUN, new ItemDetails(
                "достопримечательность ".repeat(8).strip(), "uzun bir çeviri metni ".repeat(12).strip(),
                new Pronunciation("dos-to-pri-me-ça-tel-nost ".repeat(7).strip(), ""), CefrLevel.B1,
                new Example("Это предложение с примером. ".repeat(12).strip(), ""), "", null, null, true)));
        vocabulary.search(track.id(), VocabularyFilter.ALL.withFavoritesOnly(true)).items().stream()
                .filter(entry -> !entry.item().details().term().startsWith("досто"))
                .forEach(entry -> vocabulary.setFavorite(entry.item().id(), false));
        onScreen(() -> {
            window.startSession(PracticeMode.FLASHCARDS, WordSelection.of(WordSource.FAVORITES, 5));
            return null;
        });
        settle();

        pressKey(KeyCode.SPACE);
        settle();
        photograph("card-back-long");

        Bounds card = place(".word-card");
        Bounds visible = place(".word-card .viewport");
        assertThat(visible.getMinY()).isGreaterThanOrEqualTo(card.getMinY());
        assertThat(visible.getMaxY()).isLessThanOrEqualTo(card.getMaxY());
        assertThat(place(".rating").getMinY()).isGreaterThan(card.getMaxY());
        assertThat(cutTexts()).isEmpty();
        assertThat(cardHasAScrollBar()).isTrue();
    }

    @Test
    void ordinaryCardNeedsNoScrollBar() {
        openDemo(Section.DASHBOARD);
        onScreen(() -> {
            window.startSession(PracticeMode.FLASHCARDS, WordSelection.of(WordSource.ALL, 5));
            return null;
        });
        settle();

        for (int card = 0; card < 5; card++) {
            assertThat(cardHasAScrollBar()).isFalse();
            pressKey(KeyCode.SPACE);
            settle();
            assertThat(cardHasAScrollBar()).isFalse();
            pressKey(KeyCode.DIGIT3);
            settle();
        }
    }

    private LearningTrack openDemo(Section section) {
        LearningTrack track = onboarding.startDemo(new ProfileDetails("Deniz", "tr", Theme.LIGHT,
                InterfaceLanguage.TR));
        onScreen(() -> {
            window.open(section);
            return null;
        });
        settle();
        return track;
    }

    private LearningTrack trackOf(String language) {
        return tracks.findAll().stream()
                .filter(track -> track.details().languages().target().equals(language))
                .findFirst().orElseThrow();
    }

    private VocabularyEntry first(LearningTrack track, String term) {
        List<VocabularyEntry> found = vocabulary.search(track.id(), VocabularyFilter.ALL.withText(term)).items();
        assertThat(found).isNotEmpty();
        return found.getFirst();
    }

    private String defaultButton() {
        return onScreen(() -> all(Button.class).stream().filter(Button::isDefaultButton).findFirst().orElseThrow()
                .getText());
    }

    private boolean cardHasAScrollBar() {
        return onScreen(() -> all(ScrollBar.class).stream()
                .anyMatch(bar -> bar.getOrientation() == Orientation.VERTICAL && bar.isVisible()));
    }

    private double scrolled() {
        return onScreen(() -> all(ScrollPane.class).getFirst().getVvalue());
    }

    private Bounds place(String style) {
        return onScreen(() -> {
            Node node = all(Node.class).getFirst().getScene().lookup(style);
            assertThat(node).as(style).isNotNull();
            return node.localToScene(node.getLayoutBounds());
        });
    }

    /** Two cards of the settings have a button with the same name. */
    private Button saveButtonBelow(Node field) {
        double bottom = field.localToScene(field.getLayoutBounds()).getMaxY();
        return all(Button.class).stream()
                .filter(button -> "Kaydet".equals(button.getText()))
                .filter(button -> button.localToScene(button.getLayoutBounds()).getMinY() > bottom)
                .findFirst().orElseThrow();
    }
}
