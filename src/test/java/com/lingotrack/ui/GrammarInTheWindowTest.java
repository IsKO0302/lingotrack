package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.grammar.GrammarExercise;
import com.lingotrack.grammar.GrammarLesson;
import com.lingotrack.service.GrammarService;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.OnboardingService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javafx.geometry.Bounds;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Grammar Academy as a learner meets it: the first visit, the first lesson, every kind of task, the result and the
 * way back after a break. The demo has a track for each of the three courses.
 */
class GrammarInTheWindowTest extends WindowTest {

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private LearningTrackService tracks;

    @Autowired
    private GrammarService grammar;

    @Autowired
    private MainWindow window;

    @Autowired
    private Texts texts;

    /** From the first visit to a finished first lesson, in each of the three courses. */
    @ParameterizedTest
    @ValueSource(strings = {"tr", "en", "ru"})
    void startFromZeroLeadsThroughTheFirstLesson(String language) {
        LearningTrack track = startDemoLearning(language, InterfaceLanguage.TR, Theme.LIGHT);
        GrammarLesson first = grammar.requireCourse(track.id()).lessons().getFirst();
        assertThat(shownTexts()).contains(texts.get("grammar.welcome.title"), texts.get("grammar.start.zero"));
        photograph("grammar-welcome-" + language);

        press(texts.get("grammar.start.zero.button"));
        assertThat(shownTexts()).contains(texts.get("grammar.lesson.examples"), texts.get("grammar.lesson.mistakes"));
        photograph("grammar-lesson-" + language);
        press(texts.get("grammar.practice.start", first.exercises().size()));
        answerAllRight(track, first);

        assertThat(shownTexts()).contains(texts.get("grammar.result.passed"), texts.get("grammar.result.next"));
        photograph("grammar-result-" + language);
        assertThat(grammar.plan(track.id()).of(first).isCompleted()).isTrue();
        assertThat(grammar.plan(track.id()).next()).contains(grammar.requireCourse(track.id()).lessons().get(1));
    }

    @Test
    void wrongAnswerShowsTheRightOneAndTheRoundGoesOnAfterABreak() {
        LearningTrack track = startDemoLearning("tr", InterfaceLanguage.RU, Theme.LIGHT);
        GrammarLesson first = grammar.requireCourse(track.id()).lessons().getFirst();
        press(texts.get("grammar.start.zero.button"));
        press(texts.get("grammar.practice.start", first.exercises().size()));
        GrammarExercise question = current(track, first);

        answer(wrongAnswerTo(question));
        assertThat(shownTexts()).contains(texts.get("grammar.expected", question.answers().getFirst()))
                .doesNotContain(texts.get("answer.right"));
        press(texts.get("answer.next"));
        pressKey(KeyCode.ESCAPE);
        open(Section.DASHBOARD);
        open(Section.GRAMMAR);
        press(texts.get("grammar.continue"));
        press(texts.get("grammar.practice.continue"));

        assertThat(shownTexts()).contains("2 / " + first.exercises().size());
    }

    @Test
    void placementTestRecommendsALevelAndTheMapOpensThere() {
        LearningTrack track = startDemoLearning("en", InterfaceLanguage.EN, Theme.LIGHT);
        press(texts.get("grammar.start.test.button"));
        List<GrammarExercise> questions = grammar.placementQuestions(track.id());

        for (int i = 0; i < questions.size(); i++) {
            // right on A1 and A2, wrong after that: the test recommends B1
            GrammarExercise question = questions.get(i);
            press(i < questions.size() / 2 ? question.answers().getFirst() : wrongAnswerTo(question));
        }

        assertThat(shownTexts()).contains(texts.get("grammar.placement.startAt", "B1"));
        press(texts.get("grammar.placement.startAt", "B1"));
        assertThat(grammar.state(track.id()).orElseThrow().startLevel().name()).isEqualTo("B1");
        assertThat(grammar.state(track.id()).orElseThrow().placement()).isPresent();
    }

    /** Each track keeps its own place in its own course. */
    @Test
    void anotherTrackStartsItsOwnCourse() {
        LearningTrack turkish = startDemoLearning("tr", InterfaceLanguage.TR, Theme.LIGHT);
        press(texts.get("grammar.start.zero.button"));

        LearningTrack russian = activate("ru");
        open(Section.GRAMMAR);

        assertThat(shownTexts()).contains(texts.get("grammar.welcome.title"));
        assertThat(grammar.state(turkish.id())).isPresent();
        assertThat(grammar.state(russian.id())).isEmpty();
    }

    /** Lesson, task and result in each language of the window, light and dark, without cut texts. */
    @ParameterizedTest
    @EnumSource(InterfaceLanguage.class)
    void lessonAndTaskFitInEveryLanguageAndTheme(InterfaceLanguage language) {
        Theme theme = language == InterfaceLanguage.TR ? Theme.LIGHT : Theme.DARK;
        LearningTrack track = startDemoLearning("ru", language, theme);
        GrammarLesson first = grammar.requireCourse(track.id()).lessons().getFirst();
        press(texts.get("grammar.start.zero.button"));
        assertThat(textsOutsideTheWindow()).isEmpty();
        assertThat(cutTexts()).as("lesson in %s", language).isEmpty();

        press(texts.get("grammar.practice.start", first.exercises().size()));
        photograph("grammar-task-" + language + "-" + theme);
        assertThat(cutTexts()).as("task in %s", language).isEmpty();
        open(Section.DASHBOARD);
        assertThat(shownTexts()).contains(texts.get("grammar.card.title"));
    }

    /** A lesson card is as high as its text needs at its width, and the cards of a row stand at one line. */
    @ParameterizedTest
    @EnumSource(InterfaceLanguage.class)
    void lessonCardsOfTheMapHaveTheHeightOfTheirText(InterfaceLanguage language) {
        startDemoLearning("ru", language, Theme.LIGHT);
        press("A1");

        List<Bounds> cards = onScreen(() -> all(Button.class).stream()
                .filter(button -> button.getStyleClass().contains("lesson-stop"))
                // the shadow around a card does not count
                .map(button -> button.localToScene(button.getLayoutBounds()))
                .toList());
        photograph("grammar-map-" + language);
        assertThat(cards).hasSize(8).allMatch(card -> card.getHeight() >= 150 && card.getHeight() <= 220,
                "between 150 and 220 high");
        assertThat(cards.get(1).getMinY()).isEqualTo(cards.get(0).getMinY());
    }

    private LearningTrack startDemoLearning(String language, InterfaceLanguage shownIn, Theme theme) {
        onboarding.startDemo(new ProfileDetails("Deniz", "tr", theme, shownIn));
        onScreen(() -> {
            texts.switchTo(shownIn);
            window.applyLook();
            return null;
        });
        LearningTrack track = activate(language);
        open(Section.GRAMMAR);
        return track;
    }

    private LearningTrack activate(String language) {
        LearningTrack track = tracks.findAll().stream()
                .filter(candidate -> candidate.details().languages().target().equals(language))
                .findFirst().orElseThrow();
        return tracks.activate(track.id());
    }

    private void open(Section section) {
        onScreen(() -> {
            window.open(section);
            return null;
        });
        settle();
    }

    private void answerAllRight(LearningTrack track, GrammarLesson lesson) {
        for (int i = 0; i < lesson.exercises().size(); i++) {
            GrammarExercise question = current(track, lesson);
            answer(question.answers().getFirst());
            assertThat(shownTexts()).as(question.id()).contains(texts.get("answer.right"));
            press(texts.get("answer.next"));
        }
    }

    private GrammarExercise current(LearningTrack track, GrammarLesson lesson) {
        return grammar.openAttempt(track.id(), lesson.id()).orElseThrow().nextIn(lesson).orElseThrow();
    }

    /** As a person would: press the option, type the text or put the words in order. */
    private void answer(String given) {
        boolean typed = onScreen(() -> !all(TextField.class).isEmpty());
        if (typed) {
            onScreen(() -> {
                all(TextField.class).getFirst().setText(given);
                return null;
            });
            press(texts.get("answer.check"));
        } else if (onScreen(() -> !pieces().isEmpty())) {
            build(given);
            press(texts.get("answer.check"));
        } else {
            press(given);
        }
    }

    private void build(String sentence) {
        onScreen(() -> {
            for (String word : words(sentence)) {
                pieces().stream().filter(piece -> piece.getText().equals(word)).findFirst()
                        .orElseThrow(() -> new AssertionError("No piece " + word)).fire();
            }
            return null;
        });
        settle();
    }

    /** Words still waiting below the sentence. */
    private List<Button> pieces() {
        List<Button> waiting = new ArrayList<>();
        all(Button.class).stream()
                .filter(button -> button.getStyleClass().contains("grammar-piece"))
                .filter(button -> !button.getParent().getStyleClass().contains("grammar-built"))
                .forEach(waiting::add);
        return waiting;
    }

    private static List<String> words(String sentence) {
        return Arrays.stream(sentence.trim().split("\\s+"))
                .map(word -> word.replaceAll("^[\\p{Punct}«»“”„…—–]+|[\\p{Punct}«»“”„…—–]+$", ""))
                .filter(word -> !word.isEmpty())
                .toList();
    }

    private static String wrongAnswerTo(GrammarExercise question) {
        return question.options().stream().filter(option -> !question.answers().contains(option)).findFirst()
                .orElse("xyz");
    }
}
