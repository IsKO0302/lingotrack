package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.QuestionType;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import com.lingotrack.service.OnboardingService;
import com.lingotrack.service.ProgressService;
import com.lingotrack.service.StudySessionService;
import java.util.List;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;

/** Cards and quizzes as the user sees them, from the first question to the results. */
class StudyInTheWindowTest extends WindowTest {

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private StudySessionService sessions;

    @Autowired
    private ProgressService progress;

    @Autowired
    private MainWindow window;

    @Autowired
    private Texts texts;

    private LearningTrack track;

    @BeforeEach
    void startDemo() {
        track = onboarding.startDemo(new ProfileDetails("Deniz", "tr", Theme.LIGHT, InterfaceLanguage.TR));
    }

    @Test
    void cardsMoveWordsToOtherBoxes() {
        start(PracticeMode.FLASHCARDS, 2);
        String term = currentStep().content().prompt();
        String translation = currentStep().content().expectedAnswer();
        assertThat(shownTexts()).contains(term).doesNotContain(translation);
        photograph("card-front");

        pressKey(KeyCode.SPACE);
        assertThat(shownTexts()).contains(term, translation);
        photograph("card-back");
        pressKey(KeyCode.DIGIT3);
        pressKey(KeyCode.SPACE);
        pressKey(KeyCode.DIGIT1);

        assertThat(shownTexts()).contains(texts.get("summary.title"), "1 / 2", texts.get("summary.mistakes"));
        photograph("summary");
        assertThat(progress.getShelf(track.id()).boxes()).containsExactly(1, 1, 0, 0, 0);
    }

    @ParameterizedTest
    @EnumSource(value = PracticeMode.class, mode = EnumSource.Mode.EXCLUDE,
            names = {"FLASHCARDS", "FLASHCARDS_REVERSED", "PICTURE_CARDS", "VISUAL_REVIEW"})
    void quizShowsTheRightAnswerAndTheScore(PracticeMode mode) {
        start(mode, 1);
        photograph("quiz-" + mode);
        SessionStep step = currentStep();

        switch (step.type()) {
            case MULTIPLE_CHOICE, PICTURE_TO_WORD -> press(step.content().expectedAnswer());
            case WORD_TO_PICTURE -> press(texts.get("question.pictureNumber",
                    step.content().options().indexOf(step.content().expectedAnswer()) + 1));
            case TRUE_FALSE -> press(texts.get("answer." + step.content().expectedAnswer()));
            default -> typeAnswer(step.content().expectedAnswer());
        }

        assertThat(shownTexts()).contains(texts.get("answer.right"));
        photograph("quiz-" + mode + "-answer");
        press(texts.get("answer.next"));
        assertThat(shownTexts()).contains(texts.get("summary.perfect"), "1 / 1");
    }

    @ParameterizedTest
    @EnumSource(value = PracticeMode.class, names = {"PICTURE_CARDS", "VISUAL_REVIEW"})
    void pictureCardHidesTheWordUntilItIsTurned(PracticeMode mode) {
        start(mode, 1);
        String term = currentStep().content().expectedAnswer();
        assertThat(currentStep().type()).isEqualTo(QuestionType.PICTURE_CARD);
        assertThat(shownTexts()).doesNotContain(term);
        assertThat(namesOfPictures()).containsExactly(texts.get("question.picture"));
        photograph("picture-card-front");
        assertThat(onScreen(() -> all(ScrollBar.class).stream().filter(ScrollBar::isVisible).toList()))
                .as("a short card does not scroll").isEmpty();

        pressKey(KeyCode.SPACE);
        assertThat(shownTexts()).contains(term);
        photograph("picture-card-back");
        pressKey(KeyCode.DIGIT3);

        assertThat(shownTexts()).contains(texts.get("summary.perfect"), "1 / 1");
        assertThat(progress.getShelf(track.id()).boxes()).containsExactly(0, 1, 0, 0, 0);
    }

    /** The description of a picture is the word itself, so nobody may read it before the answer. */
    @ParameterizedTest
    @EnumSource(value = PracticeMode.class, names = {"PICTURE_TO_WORD", "WORD_TO_PICTURE"})
    void namesOfPicturesDoNotTellTheAnswer(PracticeMode mode) {
        start(mode, 1);

        assertThat(namesOfPictures()).isNotEmpty().allMatch(name -> name.equals(texts.get("question.picture"))
                || name.matches("\\d\\. resim"));
    }

    /** The file of a picture may disappear with a new version. The history must survive it. */
    @Test
    void questionSurvivesAMissingPicture() {
        start(PracticeMode.PICTURE_CARDS, 2);
        jdbc.sql("UPDATE session_answers SET prompt = 'vocabulary/removed'").update();
        pressKey(KeyCode.ESCAPE);

        press(texts.get("dashboard.continue"));

        assertThat(shownTexts()).contains("1 / 2", "?");
        pressKey(KeyCode.SPACE);
        pressKey(KeyCode.DIGIT3);
        assertThat(shownTexts()).contains("2 / 2");
    }

    @Test
    void interruptedRoundIsOfferedOnTheOverview() {
        start(PracticeMode.FLASHCARDS, 3);
        pressKey(KeyCode.SPACE);
        pressKey(KeyCode.DIGIT4);
        pressKey(KeyCode.ESCAPE);

        press(texts.get("dashboard.continue"));

        assertThat(shownTexts()).contains("2 / 3");
    }

    @Test
    void choiceWithoutWordsIsExplained() {
        onScreen(() -> {
            window.open(Section.PRACTICE);
            return null;
        });
        settle();
        press(texts.of(WordSource.FAVORITES));
        press(texts.get("practice.start"));

        assertThat(shownTexts()).contains("Bu seçim için çalışılacak kelime yok.");
        press(texts.get("button.close"));
        assertThat(shownTexts()).doesNotContain("Bu seçim için çalışılacak kelime yok.");
    }

    private void start(PracticeMode mode, int size) {
        onScreen(() -> {
            window.startSession(mode, WordSelection.of(WordSource.ALL, size));
            return null;
        });
        settle();
    }

    private List<String> namesOfPictures() {
        return onScreen(() -> all(ImageView.class).stream().map(ImageView::getAccessibleText).toList());
    }

    private SessionStep currentStep() {
        return sessions.findUnfinished(track.id()).orElseThrow().current().orElseThrow();
    }

    private void typeAnswer(String answer) {
        onScreen(() -> {
            List<TextField> fields = all(TextField.class);
            assertThat(fields).hasSize(1);
            fields.getFirst().setText(answer);
            return null;
        });
        press(texts.get("answer.check"));
    }
}
