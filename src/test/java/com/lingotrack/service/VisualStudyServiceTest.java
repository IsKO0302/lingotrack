package com.lingotrack.service;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.DatabaseTest;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.QuestionType;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.learning.SessionSummary;
import com.lingotrack.learning.SessionType;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import com.lingotrack.review.Rating;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;

/** Pictures are another kind of question, not another kind of progress: everything is counted in the same place. */
class VisualStudyServiceTest extends DatabaseTest {

    private static final WordSelection ALL = WordSelection.of(WordSource.ALL, 10);
    private static final WordSelection TODAY = WordSelection.of(WordSource.TODAY, 10);

    @Autowired
    private OnboardingService onboarding;
    @Autowired
    private VocabularyService vocabulary;
    @Autowired
    private StudySessionService sessions;
    @Autowired
    private ProgressService progress;

    private long track;
    private long plane;
    private long apple;
    private long idea;

    @BeforeEach
    void createWords() {
        track = onboarding.start(new ProfileDetails("Test", "ru", Theme.LIGHT),
                new TrackDetails("Türkçe", "", new LanguagePair("ru", "tr"), new TrackGoals(10, 10)), false).id();
        plane = add("uçak", "самолёт", "vocabulary/airplane");
        apple = add("elma", "яблоко", "vocabulary/apple");
        add("kitap", "книга", "vocabulary/book");
        idea = add("fikir", "идея", null);
    }

    @ParameterizedTest
    @EnumSource(value = PracticeMode.class, names = {"PICTURE_TO_WORD", "WORD_TO_PICTURE", "PICTURE_CARDS"})
    void wordsWithPicturesAreAskedAndSaved(PracticeMode mode) {
        StartedSession started = sessions.start(track, mode, ALL);

        assertThat(started.steps()).hasSize(3).noneMatch(step -> step.itemId() == idea);
        assertThat(started.session().type()).isEqualTo(mode.sessionType());
        assertThat(sessions.get(started.session().id())).isEqualTo(started);
    }

    @Test
    void visualReviewMovesTheSameBoxesAsEveryReview() {
        StartedSession started = sessions.start(track, PracticeMode.VISUAL_REVIEW, TODAY);
        long id = started.session().id();

        assertThat(started.session().type()).isEqualTo(SessionType.FLASHCARD);
        assertThat(started.steps()).hasSize(4).extracting(SessionStep::type)
                .containsOnlyOnce(QuestionType.FLASHCARD).contains(QuestionType.PICTURE_CARD);
        started.steps().forEach(step -> sessions.answer(id, step.position(),
                step.itemId() == apple ? Rating.AGAIN.name() : Rating.GOOD.name()));
        SessionSummary summary = sessions.finish(id);

        assertThat(summary.correct()).isEqualTo(3);
        assertThat(summary.mistakes()).extracting(SessionStep::itemId).containsExactly(apple);
        assertThat(progress.getShelf(track).newWords()).isZero();
        assertThat(progress.getShelf(track).boxes()).containsExactly(1, 3, 0, 0, 0);
        assertThat(progress.getDashboard(track).overview().answeredToday()).isEqualTo(4);
        assertRule(BusinessError.SESSION_NO_WORDS, () -> sessions.start(track, PracticeMode.FLASHCARDS, TODAY));
    }

    @Test
    void picturesAreCheckedLikeEveryQuiz() {
        StartedSession started = sessions.start(track, PracticeMode.WORD_TO_PICTURE, ALL);
        long id = started.session().id();
        SessionStep first = started.steps().getFirst();
        SessionStep second = started.steps().get(1);

        assertRule(BusinessError.ANSWER_INVALID, () -> sessions.answer(id, 1, "vocabulary/does-not-exist"));
        assertThat(sessions.answer(id, 1, first.content().expectedAnswer()).isCorrect()).isTrue();
        String wrong = second.content().options().stream()
                .filter(option -> !option.equals(second.content().expectedAnswer())).findFirst().orElseThrow();
        assertThat(sessions.answer(id, 2, wrong).isCorrect()).isFalse();
        sessions.finish(id);

        assertThat(sessions.start(track, PracticeMode.PICTURE_CARDS, WordSelection.of(WordSource.LAST_MISTAKES, 10))
                .steps()).extracting(SessionStep::itemId).containsExactly(second.itemId());
    }

    /** The question keeps the key it was asked with, so a later change of the word cannot spoil the history. */
    @Test
    void historyStaysWhenTheWordGetsAnotherPicture() {
        StartedSession started = sessions.start(track, PracticeMode.PICTURE_TO_WORD, ALL);
        long id = started.session().id();
        sessions.answer(id, 1, started.steps().getFirst().content().expectedAnswer());

        for (long word : List.of(plane, apple)) {
            jdbc.sql("UPDATE vocabulary_items SET image_key = NULL WHERE id = :id").param("id", word).update();
        }

        assertThat(sessions.get(id).steps()).extracting(SessionStep::content)
                .isEqualTo(started.steps().stream().map(SessionStep::content).toList());
        SessionStep next = sessions.get(id).current().orElseThrow();
        assertThat(sessions.answer(id, next.position(), next.content().expectedAnswer()).isCorrect()).isTrue();
        assertThat(sessions.findAvailableModes(track)).doesNotContain(PracticeMode.PICTURE_TO_WORD);
    }

    @Test
    void modesDependOnThePicturesOfTheTrack() {
        assertThat(sessions.findAvailableModes(track)).contains(PracticeMode.PICTURE_TO_WORD,
                PracticeMode.WORD_TO_PICTURE, PracticeMode.PICTURE_CARDS, PracticeMode.VISUAL_REVIEW);

        jdbc.sql("UPDATE vocabulary_items SET image_key = NULL").update();

        assertThat(sessions.findAvailableModes(track)).contains(PracticeMode.MIXED, PracticeMode.VISUAL_REVIEW)
                .doesNotContain(PracticeMode.PICTURE_TO_WORD, PracticeMode.WORD_TO_PICTURE, PracticeMode.PICTURE_CARDS);
        assertRule(BusinessError.SESSION_MODE_UNAVAILABLE,
                () -> sessions.start(track, PracticeMode.PICTURE_TO_WORD, ALL));
    }

    private long add(String term, String translation, String picture) {
        return vocabulary.create(track, ItemDraft.word(null, new ItemDetails(term, translation, Pronunciation.NONE,
                null, Example.NONE, "", null, picture == null ? null : new ImageKey(picture), false))).id();
    }
}
