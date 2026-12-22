package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.OnboardingService;
import javafx.geometry.Rectangle2D;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

/** Nothing may be cut off on an ordinary laptop, also when Windows shows everything enlarged. */
class SmallScreensTest extends WindowTest {

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private MainWindow window;

    @Autowired
    private LearningTrackService tracks;

    @Autowired
    private Texts texts;

    /** 1280x640 is the inside of a full window on 1280x720, 1093x560 the one of 1366x768 enlarged to 125 %. */
    @ParameterizedTest
    @CsvSource({"RU, 1280, 640", "TR, 1093, 560", "RU, 1093, 560", "EN, 900, 520", "TR, 1920, 1000"})
    void everyPageFitsIntoTheWindow(InterfaceLanguage language, double width, double height) {
        startDemo(language);
        resize(width, height);

        for (Section section : Section.values()) {
            open(section);
            photograph("small-" + language + "-" + (int) width + "-" + section);
            assertThat(textsOutsideTheWindow()).as("%s in %s", section, language).isEmpty();
            // only the translation on a small card may be cut: a click shows it whole
            assertThat(cutTexts()).as("cut on %s in %s", section, language).allMatch(text -> text.contains(";"));
        }
    }

    @ParameterizedTest
    @CsvSource({"PICTURE_TO_WORD, 1280, 640", "PICTURE_TO_WORD, 1093, 560", "WORD_TO_PICTURE, 1093, 560"})
    void answeredPictureQuestionFitsIntoTheWindow(PracticeMode mode, double width, double height) {
        startDemo(InterfaceLanguage.RU);
        resize(width, height);
        onScreen(() -> {
            window.startSession(mode, WordSelection.of(WordSource.ALL, 5));
            return null;
        });
        settle();

        pressKey(KeyCode.DIGIT1);

        photograph("small-" + mode + "-" + (int) width);
        assertThat(shownTexts()).contains("Дальше");
        assertThat(textsOutsideTheWindow()).isEmpty();
    }

    @Test
    void shelfAndMedalsHaveNoCutNamesInRussian() {
        startDemo(InterfaceLanguage.RU);
        resize(1093, 560);

        open(Section.DASHBOARD);
        assertThat(cutTexts()).noneMatch(text -> text.startsWith("Коробка"));
        open(Section.STATISTICS);
        assertThat(cutTexts()).doesNotContain("Первое выученное слово");
        open(Section.REVIEW);
        assertThat(cutTexts()).doesNotContain("Сегодня");
    }

    /** "Турецкий → Английский" is the longest name of a language pair in the menu: it was cut with three dots. */
    @Test
    void longNameOfTheActiveLanguageIsShownWhole() {
        startDemo(InterfaceLanguage.RU);
        LearningTrack english = tracks.findAll().stream()
                .filter(track -> track.details().languages().target().equals("en"))
                .findFirst().orElseThrow();
        tracks.activate(english.id());
        resize(1093, 560);

        open(Section.DASHBOARD);

        assertThat(shownTexts()).contains("Турецкий → Английский");
        assertThat(cutTexts()).isEmpty();
    }

    @Test
    void firstScreenHasNoCutTexts() {
        // without a profile the first screen speaks the language that is set now: the tests before may leave another one
        onScreen(() -> {
            texts.switchTo(InterfaceLanguage.TR);
            window.refresh();
            return null;
        });
        settle();
        press("Kendi dilimi seçeceğim");
        assertThat(cutTexts()).isEmpty();

        resize(1280, 640);
        photograph("small-welcome");
        assertThat(cutTexts()).isEmpty();
        assertThat(textsOutsideTheWindow()).isEmpty();
    }

    @Test
    void windowTakesTheWholeScreenOnlyIfItDoesNotFit() {
        assertThat(DesktopApplication.fitsInto(new Rectangle2D(0, 0, 1920, 1032))).isTrue();
        assertThat(DesktopApplication.fitsInto(new Rectangle2D(0, 0, 1536, 816))).as("Full HD at 125 %").isFalse();
        assertThat(DesktopApplication.fitsInto(new Rectangle2D(0, 0, 1366, 728))).isFalse();
    }

    private void startDemo(InterfaceLanguage language) {
        onboarding.startDemo(new ProfileDetails("Deniz", "tr", Theme.LIGHT, language));
        open(Section.DASHBOARD);
    }

    private void open(Section section) {
        onScreen(() -> {
            window.open(section);
            return null;
        });
        settle();
    }
}
