package com.lingotrack.service;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lingotrack.DatabaseTest;
import com.lingotrack.domain.CategoryColor;
import com.lingotrack.domain.CategoryDetails;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningStatus;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.ReviewState;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.NotFoundException;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.learning.SessionSummary;
import com.lingotrack.learning.SessionType;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import com.lingotrack.review.Rating;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

class StudySessionServiceTest extends DatabaseTest {

    private static final WordSelection TODAY = WordSelection.of(WordSource.TODAY, 10);
    private static final WordSelection ALL = WordSelection.of(WordSource.ALL, 10);

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private LearningTrackService tracks;

    @Autowired
    private VocabularyService vocabulary;

    @Autowired
    private CategoryService categories;

    @Autowired
    private StudySessionService sessions;

    private long turkish;
    private long house;
    private long book;
    private long tree;

    @BeforeEach
    void createWords() {
        turkish = onboarding.start(new ProfileDetails("Test", "ru", Theme.LIGHT),
                new TrackDetails("Türkçe", "", new LanguagePair("ru", "tr"), new TrackGoals(10, 2)), false).id();
        house = add("ev", "дом");
        book = add("kitap", "книга");
        tree = add("ağaç", "дерево");
    }

    @AfterEach
    void removeTrigger() {
        jdbc.sql("DROP TRIGGER IF EXISTS refuse_review").update();
    }

    // ---------- starting

    @ParameterizedTest
    @EnumSource(value = PracticeMode.class, mode = EnumSource.Mode.EXCLUDE,
            names = {"FILL_BLANK", "PICTURE_CARDS", "PICTURE_TO_WORD", "WORD_TO_PICTURE"})
    void startedSessionIsSavedCompletely(PracticeMode mode) {
        StartedSession started = sessions.start(turkish, mode, ALL);

        assertThat(started.steps()).hasSize(3).extracting(SessionStep::position).containsExactly(1, 2, 3);
        assertThat(started.steps()).noneMatch(SessionStep::isAnswered);
        assertThat(started.session().type()).isEqualTo(mode.sessionType());
        assertThat(sessions.get(started.session().id())).isEqualTo(started);
        assertThat(started.current()).contains(started.steps().getFirst());
    }

    @Test
    void todayRespectsTheDailyLimitOfNewWords() {
        StartedSession started = sessions.start(turkish, PracticeMode.FLASHCARDS, TODAY);

        assertThat(started.steps()).extracting(SessionStep::itemId).containsExactly(house, book);
    }

    @Test
    void wordsMetTodayUseTheLimitEvenFromTheArchive() {
        clock.setTo(Instant.parse("2026-12-19T20:30:00Z"));
        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, TODAY).session().id();
        sessions.answer(id, 1, "EASY");
        sessions.answer(id, 2, "EASY");
        sessions.finish(id);
        vocabulary.archive(house);
        vocabulary.archive(book);

        assertRule(BusinessError.SESSION_NO_WORDS, () -> sessions.start(turkish, PracticeMode.FLASHCARDS, TODAY));

        clock.setTo(Instant.parse("2026-12-19T21:30:00Z"));
        assertThat(sessions.start(turkish, PracticeMode.FLASHCARDS, TODAY).steps())
                .extracting(SessionStep::itemId).containsExactly(tree);
    }

    @Test
    void categoryAndFavoritesLimitTheChoice() {
        long home = categories.create(turkish, new CategoryDetails("Ev", CategoryColor.BLUE, null)).id();
        ItemDetails chair = new ItemDetails(
                "sandalye", "стул", Pronunciation.NONE, null, Example.NONE, "", home, null, false);
        long inCategory = vocabulary.create(turkish, ItemDraft.word(null, chair)).id();
        vocabulary.setFavorite(tree, true);

        assertThat(sessions.start(turkish, PracticeMode.FLASHCARDS, new WordSelection(WordSource.CATEGORY, home, 10))
                .steps()).extracting(SessionStep::itemId).containsExactly(inCategory);
        assertThat(sessions.start(turkish, PracticeMode.FLASHCARDS, WordSelection.of(WordSource.FAVORITES, 10))
                .steps()).extracting(SessionStep::itemId).containsExactly(tree);
    }

    @Test
    void onlyFlashcardsAreNotAQuiz() {
        assertThat(sessions.start(turkish, PracticeMode.MIXED, ALL).session().type()).isEqualTo(SessionType.QUIZ);
        assertThat(sessions.start(turkish, PracticeMode.FLASHCARDS_REVERSED, ALL).session().type())
                .isEqualTo(SessionType.FLASHCARD);
    }

    @Test
    void optionsKeepTheirOrderAndSpecialCharacters() {
        vocabulary.delete(tree);
        add("tırnak", "\"кавычка\", [скобка]; ,");

        StartedSession started = sessions.start(turkish, PracticeMode.CHOOSE_TRANSLATION, ALL);

        assertThat(started.steps()).allSatisfy(step -> assertThat(step.content().options())
                .containsExactlyInAnyOrder("дом", "книга", "\"кавычка\", [скобка]; ,"));
        assertThat(sessions.get(started.session().id()).steps()).isEqualTo(started.steps());
    }

    @Test
    void sessionWithoutWordsIsNotStarted() {
        assertRule(BusinessError.SESSION_NO_WORDS,
                () -> sessions.start(turkish, PracticeMode.FLASHCARDS, WordSelection.of(WordSource.FAVORITES, 10)));
        assertRule(BusinessError.SESSION_NO_WORDS,
                () -> sessions.start(turkish, PracticeMode.FLASHCARDS, WordSelection.of(WordSource.LAST_MISTAKES, 5)));
        assertRule(BusinessError.SESSION_MODE_UNAVAILABLE,
                () -> sessions.start(turkish, PracticeMode.FILL_BLANK, ALL));
        assertThat(count("study_sessions")).isZero();
    }

    @Test
    void impossibleModesAreKnownBeforeTheStart() {
        assertThat(sessions.findAvailableModes(turkish))
                .contains(PracticeMode.FLASHCARDS, PracticeMode.CHOOSE_WORD, PracticeMode.MIXED)
                .doesNotContain(PracticeMode.FILL_BLANK);
    }

    @Test
    void archivedTrackCannotBePractised() {
        tracks.create(new TrackDetails("İngilizce", "", new LanguagePair("ru", "en"), TrackGoals.DEFAULT));
        tracks.archive(turkish);

        assertRule(BusinessError.TRACK_ARCHIVED, () -> sessions.start(turkish, PracticeMode.FLASHCARDS, ALL));
    }

    // ---------- answering

    @Test
    void correctAnswerMovesTheWordAndStaysInTheHistory() {
        long id = sessions.start(turkish, PracticeMode.TYPE_TRANSLATION, ALL).session().id();
        clock.move(Duration.ofSeconds(7));

        AnswerResult result = sessions.answer(id, 1, " ДОМ ");

        assertThat(result.isCorrect()).isTrue();
        assertThat(result.item().review().box()).isEqualTo(2);
        assertThat(vocabulary.get(house).item().review()).isEqualTo(result.item().review());
        SessionStep saved = sessions.get(id).steps().getFirst();
        assertThat(saved).isEqualTo(result.step());
        assertThat(saved.answer().text()).isEqualTo(" ДОМ ");
        assertThat(saved.answer().rating()).isEqualTo(Rating.GOOD);
        assertThat(saved.answer().boxBefore()).isEqualTo(1);
        assertThat(saved.answer().boxAfter()).isEqualTo(2);
        assertThat(saved.answer().seconds()).isEqualTo(7);
        assertThat(sessions.get(id).current()).map(SessionStep::position).contains(2);
    }

    @Test
    void wrongAnswerReturnsTheWordInTenMinutes() {
        long id = sessions.start(turkish, PracticeMode.TYPE_TRANSLATION, ALL).session().id();

        AnswerResult result = sessions.answer(id, 1, "книга");

        assertThat(result.isCorrect()).isFalse();
        assertThat(result.item().review())
                .isEqualTo(new ReviewState(1, NOW.plus(Duration.ofMinutes(10)), NOW, null));
        assertThat(vocabulary.get(house).item().status()).isEqualTo(LearningStatus.LEARNING);
    }

    @Test
    void secondAnswerToTheSameQuestionIsRefused() {
        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();
        sessions.answer(id, 1, "GOOD");

        assertRule(BusinessError.ANSWER_ALREADY_GIVEN, () -> sessions.answer(id, 1, "EASY"));

        assertThat(vocabulary.get(house).item().review().box()).isEqualTo(2);
        assertThat(sessions.get(id).steps().getFirst().answer().rating()).isEqualTo(Rating.GOOD);
    }

    /** The answer and the new box are saved together or not at all. */
    @Test
    void answerIsNotSavedWhenTheWordCannotBeMoved() {
        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();
        jdbc.sql("""
                CREATE TRIGGER refuse_review BEFORE UPDATE ON review_progress
                BEGIN SELECT RAISE(ABORT, 'test'); END
                """).update();

        assertThatThrownBy(() -> sessions.answer(id, 1, "GOOD")).isInstanceOf(DataAccessException.class);

        assertThat(sessions.get(id).steps()).noneMatch(SessionStep::isAnswered);
    }

    @Test
    void invalidAnswerChangesNothing() {
        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();

        assertRule(BusinessError.ANSWER_INVALID, () -> sessions.answer(id, 1, "PERFECT"));

        assertThat(sessions.get(id).steps()).noneMatch(SessionStep::isAnswered);
        assertThat(vocabulary.get(house).item().review().isNew()).isTrue();
    }

    @Test
    void missingSessionOrQuestionIsReported() {
        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();

        assertThatThrownBy(() -> sessions.answer(999, 1, "GOOD")).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> sessions.answer(id, 99, "GOOD")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deletedWordIsSkippedAndItsPastAnswersStay() {
        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();
        sessions.answer(id, 1, "GOOD");
        vocabulary.delete(house);
        vocabulary.delete(book);

        assertRule(BusinessError.ANSWER_WORD_GONE, () -> sessions.answer(id, 2, "GOOD"));

        assertThat(sessions.get(id).current()).map(SessionStep::position).contains(3);
        assertThat(sessions.get(id).steps().getFirst().answer()).isNotNull();
        assertThat(sessions.finish(id).answered()).isEqualTo(1);
    }

    @Test
    void archivedWordIsSkippedAndKeepsItsProgress() {
        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();
        ReviewState before = vocabulary.get(house).item().review();

        vocabulary.archive(house);

        assertThat(sessions.get(id).current()).map(SessionStep::position).contains(2);
        assertRule(BusinessError.ANSWER_WORD_GONE, () -> sessions.answer(id, 1, "AGAIN"));
        assertThat(vocabulary.get(house).item().review()).isEqualTo(before);
    }

    @Test
    void archivedTrackAcceptsNoAnswers() {
        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();
        addEnglish();
        tracks.archive(turkish);

        assertRule(BusinessError.TRACK_ARCHIVED, () -> sessions.answer(id, 1, "GOOD"));
        assertThat(vocabulary.get(house).item().review().isNew()).isTrue();
    }

    @Test
    void longPauseIsCountedAsOneMinute() {
        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();
        sessions.answer(id, 1, "GOOD");
        clock.move(Duration.ofHours(3));

        assertThat(sessions.answer(id, 2, "GOOD").step().answer().seconds()).isEqualTo(60);
    }

    /** 23:30 in Istanbul is 20:30 UTC, 00:30 is still the previous day in UTC. */
    @Test
    void answerBelongsToTheLocalDay() {
        clock.setTo(Instant.parse("2026-12-19T21:30:00Z"));
        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();

        assertThat(sessions.answer(id, 1, "GOOD").step().answer().answeredOn()).isEqualTo(LocalDate.of(2026, 12, 20));
    }

    // ---------- finishing

    @Test
    void resultsShowRatingsMovesAndMistakes() {
        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();
        sessions.answer(id, 1, "EASY");
        sessions.answer(id, 2, "HARD");
        sessions.answer(id, 3, "AGAIN");

        SessionSummary summary = sessions.finish(id);

        assertThat(summary.answered()).isEqualTo(3);
        assertThat(summary.correct()).isEqualTo(2);
        assertThat(summary.ratings()).containsEntry(Rating.EASY, 1).containsEntry(Rating.GOOD, 0);
        assertThat(summary.movedUp()).extracting(SessionStep::itemId).containsExactly(house);
        assertThat(summary.movedDown()).isEmpty();
        assertThat(summary.mistakes()).extracting(SessionStep::itemId).containsExactly(tree);
        assertThat(sessions.get(id).session().isCompleted()).isTrue();
        assertThat(sessions.finish(id)).isEqualTo(summary);
    }

    @Test
    void finishedSessionAcceptsNoMoreAnswers() {
        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();
        sessions.answer(id, 1, "GOOD");
        sessions.finish(id);

        assertRule(BusinessError.SESSION_FINISHED, () -> sessions.answer(id, 2, "GOOD"));
        assertThat(sessions.get(id).current()).isEmpty();
    }

    @Test
    void newSessionClosesTheUnfinishedOne() {
        long answered = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();
        sessions.answer(answered, 1, "GOOD");
        clock.move(Duration.ofHours(1));
        long untouched = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();

        long next = sessions.start(turkish, PracticeMode.TYPE_TRANSLATION, ALL).session().id();

        assertThat(next).as("an old window must not answer in the new session").isNotEqualTo(untouched);
        assertThat(sessions.get(answered).session().completedAt()).isEqualTo(NOW);
        assertThatThrownBy(() -> sessions.get(untouched)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void shuffledSessionAsksTheSameWordsInAnotherOrder() {
        Function<Boolean, List<Long>> order = shuffled -> sessions.start(turkish, PracticeMode.FLASHCARDS,
                new WordSelection(WordSource.ALL, null, 20, shuffled)).steps().stream().map(SessionStep::itemId).toList();
        List<Long> usual = order.apply(false);

        assertThat(IntStream.range(0, 20).mapToObj(i -> order.apply(true)))
                .allSatisfy(mixed -> assertThat(mixed).containsExactlyInAnyOrderElementsOf(usual))
                .anyMatch(mixed -> !mixed.equals(usual));
    }

    @Test
    void interruptedSessionCanBeContinued() {
        assertThat(sessions.findUnfinished(turkish)).isEmpty();
        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();
        sessions.answer(id, 1, "GOOD");

        assertThat(sessions.findUnfinished(turkish)).hasValueSatisfying(started -> {
            assertThat(started.session().id()).isEqualTo(id);
            assertThat(started.current()).map(SessionStep::position).contains(2);
        });

        sessions.finish(id);
        assertThat(sessions.findUnfinished(turkish)).isEmpty();
    }

    @Test
    void previewShowsTheSameDatesAsTheAnswerAndSavesNothing() {
        Map<Rating, ReviewState> preview = sessions.previewReviews(house);
        assertThat(vocabulary.get(house).item().review().isNew()).isTrue();

        long id = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();
        sessions.answer(id, 1, "EASY");

        assertThat(preview).containsOnlyKeys(Rating.values());
        assertThat(vocabulary.get(house).item().review()).isEqualTo(preview.get(Rating.EASY));
    }

    @Test
    void onlyOneSessionRunsEvenInDifferentTracks() {
        long inTurkish = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();
        sessions.answer(inTurkish, 1, "GOOD");

        sessions.start(addEnglish(), PracticeMode.FLASHCARDS, ALL);

        assertThat(sessions.get(inTurkish).session().isCompleted()).isTrue();
    }

    @Test
    void unfinishedSessionStaysWhenANewOneCannotStart() {
        long running = sessions.start(turkish, PracticeMode.FLASHCARDS, ALL).session().id();

        assertRule(BusinessError.SESSION_MODE_UNAVAILABLE,
                () -> sessions.start(turkish, PracticeMode.FILL_BLANK, ALL));

        assertThat(sessions.get(running).session().isCompleted()).isFalse();
    }

    @Test
    void mistakesOfTheLastSessionCanBePractisedAgain() {
        long id = sessions.start(turkish, PracticeMode.TYPE_TRANSLATION, ALL).session().id();
        sessions.answer(id, 1, "дом");
        sessions.answer(id, 2, "не знаю");
        sessions.answer(id, 3, "");

        StartedSession next = sessions.start(
                turkish, PracticeMode.CHOOSE_WORD, WordSelection.of(WordSource.LAST_MISTAKES, 10));

        assertThat(next.session().type()).isEqualTo(SessionType.QUIZ);
        assertThat(next.steps()).extracting(SessionStep::itemId).containsExactlyInAnyOrder(book, tree);
    }

    @Test
    void mistakesOfAnotherTrackAreNotMixedIn() {
        long id = sessions.start(turkish, PracticeMode.TYPE_TRANSLATION, ALL).session().id();
        sessions.answer(id, 1, "не знаю");
        long later = sessions.start(addEnglish(), PracticeMode.FLASHCARDS, ALL).session().id();
        sessions.answer(later, 1, "GOOD");

        assertThat(sessions.start(turkish, PracticeMode.FLASHCARDS, WordSelection.of(WordSource.LAST_MISTAKES, 10))
                .steps()).extracting(SessionStep::itemId).containsExactly(house);
    }

    // ---------- several weeks

    /** The whole way of a word through the real services and the database. */
    @Test
    void wordIsLearnedAfterFiveReviewsInTwentySevenDays() {
        List.of(book, tree).forEach(vocabulary::delete);
        for (int review = 1; review <= 5; review++) {
            assertThat(vocabulary.get(house).item().status()).isNotEqualTo(LearningStatus.MASTERED);
            long id = sessions.start(turkish, PracticeMode.FLASHCARDS, TODAY).session().id();
            Instant nextReview = sessions.answer(id, 1, "GOOD").item().review().dueAt();
            sessions.finish(id);
            if (review < 5) {
                assertRule(BusinessError.SESSION_NO_WORDS,
                        () -> sessions.start(turkish, PracticeMode.FLASHCARDS, TODAY));
                clock.setTo(nextReview);
            }
        }

        assertThat(vocabulary.get(house).item().status()).isEqualTo(LearningStatus.MASTERED);
        assertThat(LocalDate.ofInstant(clock.instant(), clock.getZone()))
                .isEqualTo(LocalDate.of(2026, 12, 19).plusDays(27));
        assertThat(count("study_sessions")).isEqualTo(5);
    }

    /** A second track with one word. It becomes active. */
    private long addEnglish() {
        long english = tracks.create(
                new TrackDetails("İngilizce", "", new LanguagePair("ru", "en"), TrackGoals.DEFAULT)).id();
        vocabulary.create(english, ItemDraft.word(null, ItemDetails.of("house", "дом")));
        return english;
    }

    private long add(String term, String translation) {
        return vocabulary.create(turkish, ItemDraft.word(null, ItemDetails.of(term, translation))).id();
    }
}
