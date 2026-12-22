package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.CefrLevel;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.PartOfSpeech;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.grammar.GrammarLesson;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import com.lingotrack.service.GrammarService;
import com.lingotrack.service.OnboardingService;
import com.lingotrack.service.VocabularyService;
import com.lingotrack.ui.component.Motion;
import java.util.Comparator;
import java.util.List;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.ScrollEvent;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** The smooth wheel on the real pages of the program: long lessons, long cards, forms, keys and changes of page. */
class SmoothScrollInTheWindowTest extends WindowTest {

    private static final double CLICK = 40;
    private static final double STEP = 110;
    private static final long GLIDE_ENDS = 700;
    private static final Offset<Double> PIXEL = Offset.offset(1.5);

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private GrammarService grammar;

    @Autowired
    private VocabularyService vocabulary;

    @Autowired
    private MainWindow window;

    @AfterEach
    void allowMotionAgain() {
        onScreen(() -> {
            Motion.reduce(false);
            return null;
        });
    }

    @Test
    void longGrammarLessonGlidesDownAndComesBackToTheTop() {
        openLongestLesson();
        ScrollPane page = page();
        Node text = onScreen(() -> page.getContent());

        wheel(text, -CLICK);
        double early = onScreen(() -> place(page));
        sleep(GLIDE_ENDS);

        assertThat(early).isLessThan(STEP);
        assertThat(onScreen(() -> place(page))).isCloseTo(STEP, PIXEL);
        for (int click = 0; click < 6; click++) {
            wheel(text, -CLICK);
            sleep(30);
        }
        sleep(GLIDE_ENDS);
        double far = onScreen(() -> place(page));
        assertThat(far).isGreaterThan(7 * STEP);

        for (int click = 0; click < 30; click++) {
            wheel(text, 3 * CLICK);
            sleep(15);
        }
        sleep(GLIDE_ENDS);
        assertThat(onScreen(() -> place(page))).isZero();
    }

    @Test
    void keysStillScrollTheLessonAndStopTheGlide() {
        openLongestLesson();
        ScrollPane page = page();
        onScreen(() -> {
            page.requestFocus();
            return null;
        });

        for (int press = 0; press < 4; press++) {
            pressKey(KeyCode.PAGE_DOWN);
        }
        sleep(200);
        double afterKeys = onScreen(() -> place(page));
        wheel(onScreen(page::getContent), -3 * CLICK);
        sleep(40);
        pressKey(KeyCode.HOME);
        sleep(GLIDE_ENDS);

        assertThat(afterKeys).isGreaterThan(STEP);
        assertThat(onScreen(() -> place(page))).isZero();
    }

    @Test
    void anotherPageDuringTheGlideOpensAtTheTopWithoutAnError() {
        openLongestLesson();
        ScrollPane lesson = page();

        wheel(onScreen(lesson::getContent), -3 * CLICK);
        sleep(40);
        onScreen(() -> {
            window.open(Section.STATISTICS);
            return null;
        });
        settle();

        assertThat(onScreen(() -> place(page()))).isZero();
        assertThat(shownTexts()).doesNotContain("Bir şeyler ters gitti");
    }

    @Test
    void newDataOnThePageKeepsThePlaceThatTheWheelReached() {
        openDemo(Section.VOCABULARY);
        ScrollPane page = page();
        for (int click = 0; click < 3; click++) {
            wheel(onScreen(page::getContent), -CLICK);
            sleep(GLIDE_ENDS);
        }
        double before = onScreen(() -> place(page));

        onScreen(() -> {
            window.refresh();
            return null;
        });
        settle();

        assertThat(before).isGreaterThan(2 * STEP);
        assertThat(onScreen(() -> place(page()))).isCloseTo(before, Offset.offset(2.0));
    }

    @Test
    void longCardScrollsInsideItselfBeforeThePage() {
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
        ScrollPane card = onScreen(() -> all(ScrollPane.class).stream()
                .filter(SmoothScrollInTheWindowTest::hasCardParent)
                .findFirst().orElseThrow());

        wheel(onScreen(card::getContent), -CLICK);
        sleep(GLIDE_ENDS);

        assertThat(onScreen(() -> place(card))).isGreaterThan(10);
        assertThat(shownTexts()).doesNotContain("Bir şeyler ters gitti");
    }

    @Test
    void longTextInAFormScrollsItselfAndTheFormStaysUsable() {
        openDemo(Section.TRACKS);
        press("Dil ekle");
        TextArea description = onScreen(() -> all(TextArea.class).getFirst());
        onScreen(() -> {
            description.setText("Uzun bir açıklama satırı.\n".repeat(30));
            return null;
        });
        settle();
        Node inside = onScreen(() -> description.lookup(".content"));

        wheel(inside, -CLICK);
        sleep(GLIDE_ENDS);

        assertThat(onScreen(description::getScrollTop)).isGreaterThan(0);
        press("Vazgeç");
        assertThat(shownTexts()).doesNotContain("Bir şeyler ters gitti");
    }

    @Test
    void reducedMotionScrollsTheSameWayAtOnce() {
        openLongestLesson();
        onScreen(() -> {
            Motion.reduce(true);
            return null;
        });
        ScrollPane page = page();

        wheel(onScreen(page::getContent), -CLICK);

        assertThat(onScreen(() -> place(page))).isCloseTo(STEP, PIXEL);
    }

    private void openLongestLesson() {
        LearningTrack track = openDemo(Section.DASHBOARD);
        GrammarLesson longest = grammar.requireCourse(track.id()).lessons().stream()
                .max(Comparator.comparingInt(lesson -> lesson.exercises().size() + lesson.examples().size()))
                .orElseThrow();
        onScreen(() -> {
            window.openGrammarLesson(longest.id());
            return null;
        });
        settle();
        assertThat(onScreen(() -> hidden(page()))).as("a lesson longer than the window").isGreaterThan(10 * STEP);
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

    private ScrollPane page() {
        return onScreen(() -> {
            List<ScrollPane> pages = all(ScrollPane.class).stream()
                    .filter(scroll -> scroll.getStyleClass().contains("page-scroll"))
                    .toList();
            assertThat(pages).hasSize(1);
            return pages.getFirst();
        });
    }

    private static boolean hasCardParent(Node node) {
        for (Node parent = node.getParent(); parent != null; parent = parent.getParent()) {
            if (parent.getStyleClass().contains("word-card")) {
                return true;
            }
        }
        return false;
    }

    private void wheel(Node target, double deltaY) {
        onScreen(() -> {
            // in its own turn, as the wheel of a person: an error then reaches the window and not this test
            Platform.runLater(() -> Event.fireEvent(target, new ScrollEvent(ScrollEvent.SCROLL, 300, 300, 300, 300,
                    false, false, false, false, false, false, 0, deltaY, 0, deltaY,
                    ScrollEvent.HorizontalTextScrollUnits.NONE, 0, ScrollEvent.VerticalTextScrollUnits.LINES,
                    deltaY / CLICK * 3, 0, null)));
            return null;
        });
        sleep(20);
    }

    private static double place(ScrollPane scroll) {
        return scroll.getVvalue() * hidden(scroll);
    }

    private static double hidden(ScrollPane scroll) {
        return Math.max(0, scroll.getContent().getLayoutBounds().getHeight() - scroll.getViewportBounds().getHeight());
    }

    private static void sleep(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
