package com.lingotrack.learning;

import static com.lingotrack.ErrorAssert.assertRule;
import static com.lingotrack.learning.Words.RU_TR;
import static com.lingotrack.learning.Words.withPicture;
import static com.lingotrack.learning.Words.word;
import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.LearningItem;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.review.Rating;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;
import org.assertj.core.api.Condition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Learning without a translation: the picture is the question or the answer. */
class PictureQuestionsTest {

    private static final int ATTEMPTS = 200;
    private static final long FOOD = 1;
    private static final long HOME = 2;
    private static final long NATURE = 3;

    private static final LearningItem APPLE = withPicture(1, "elma", "яблоко", FOOD);
    private static final LearningItem CHEESE = withPicture(2, "peynir", "сыр", FOOD);
    private static final LearningItem TEA = withPicture(3, "çay", "чай", FOOD);
    private static final LearningItem DOOR = withPicture(4, "kapı", "дверь", HOME);
    private static final LearningItem BED = withPicture(5, "yatak", "кровать", HOME);
    private static final LearningItem SEA = withPicture(6, "deniz", "море", NATURE);
    private static final LearningItem PLAIN = word(7, "fikir", "идея");
    private static final List<LearningItem> VOCABULARY = List.of(APPLE, CHEESE, TEA, DOOR, BED, SEA, PLAIN);

    private final QuestionComposer composer = new QuestionComposer(List.of(
            new FlashcardFactory(), new MultipleChoiceFactory(), new TranslationFactory(), new FillBlankFactory(),
            new TrueFalseFactory(), new PictureCardFactory(), new PictureToWordFactory(), new WordToPictureFactory()),
            new Random(7));

    // ---------- picture → word

    @Test
    void pictureIsAskedAndFourWordsAreOffered() {
        repeat(() -> {
            Question question = ask(PracticeMode.PICTURE_TO_WORD, APPLE, VOCABULARY);

            assertThat(question.type()).isEqualTo(QuestionType.PICTURE_TO_WORD);
            assertThat(question.content().prompt()).isEqualTo("vocabulary/tr/word-1");
            assertThat(question.content().expectedAnswer()).isEqualTo("elma");
            assertThat(question.options()).hasSize(4).doesNotHaveDuplicates().contains("elma").doesNotContain("fikir");
        });
    }

    @Test
    void chosenWordIsCheckedByJava() {
        Question question = ask(PracticeMode.PICTURE_TO_WORD, APPLE, List.of(APPLE, DOOR, SEA));

        assertThat(question.rate("elma")).isEqualTo(Rating.GOOD);
        assertThat(question.rate("kapı")).isEqualTo(Rating.AGAIN);
        assertRule(BusinessError.ANSWER_INVALID, () -> question.rate("peynir"));
    }

    // ---------- word → picture

    @Test
    void wordIsAskedAndFourPicturesAreOffered() {
        repeat(() -> {
            Question question = ask(PracticeMode.WORD_TO_PICTURE, APPLE, VOCABULARY);

            assertThat(question.type()).isEqualTo(QuestionType.WORD_TO_PICTURE);
            assertThat(question.content().prompt()).isEqualTo("elma");
            assertThat(question.content().expectedAnswer()).isEqualTo("vocabulary/tr/word-1");
            assertThat(question.options()).hasSize(4).doesNotHaveDuplicates().contains("vocabulary/tr/word-1")
                    .allMatch(option -> option.startsWith("vocabulary/tr/"));
        });
    }

    // ---------- wrong options

    /** A picture of an apple could also illustrate "fruit" or "food", so similar words are not offered together. */
    @ParameterizedTest
    @EnumSource(value = PracticeMode.class, names = {"PICTURE_TO_WORD", "WORD_TO_PICTURE"})
    void wrongOptionsComeFromOtherTopics(PracticeMode mode) {
        repeat(() -> assertThat(ask(mode, APPLE, VOCABULARY).options())
                .doesNotContain("peynir", "çay", "vocabulary/tr/word-2", "vocabulary/tr/word-3"));
    }

    @Test
    void sameTopicHelpsOutInASmallVocabulary() {
        assertThat(ask(PracticeMode.PICTURE_TO_WORD, APPLE, List.of(APPLE, CHEESE, TEA)).options())
                .containsExactlyInAnyOrder("elma", "peynir", "çay");
    }

    @Test
    void samePictureOrMeaningIsNeverAWrongOption() {
        LearningItem samePicture = Words.withPicture(1, "meyve", "фрукт", NATURE).withId(8);
        LearningItem synonym = withPicture(9, "alma", "Яблоко", NATURE);
        List<LearningItem> vocabulary = List.of(APPLE, samePicture, synonym, DOOR, SEA, BED);
        repeat(() -> {
            assertThat(ask(PracticeMode.PICTURE_TO_WORD, APPLE, vocabulary).options())
                    .containsExactlyInAnyOrder("elma", "kapı", "deniz", "yatak");
            assertThat(ask(PracticeMode.WORD_TO_PICTURE, DOOR, vocabulary).options()).doesNotHaveDuplicates();
        });
    }

    /** Two pictures of an apple next to each other would show that both of them are wrong. */
    @Test
    void twoWrongOptionsNeverMeanTheSame() {
        LearningItem synonym = withPicture(9, "alma", "Яблоко", NATURE);
        List<LearningItem> vocabulary = List.of(DOOR, APPLE, synonym, SEA, TEA);
        repeat(() -> {
            assertThat(ask(PracticeMode.WORD_TO_PICTURE, DOOR, vocabulary).options())
                    .hasSize(4).haveExactly(1, new Condition<>(
                            List.of("vocabulary/tr/word-1", "vocabulary/tr/word-9")::contains, "picture of an apple"));
            assertThat(ask(PracticeMode.PICTURE_TO_WORD, DOOR, vocabulary).options())
                    .hasSize(4).haveExactly(1, new Condition<>(List.of("elma", "alma")::contains, "word for an apple"));
        });
    }

    @ParameterizedTest
    @EnumSource(value = PracticeMode.class, names = {"PICTURE_TO_WORD", "WORD_TO_PICTURE"})
    void twoPicturesAreTooFew(PracticeMode mode) {
        assertThat(composer.compose(mode, List.of(APPLE), 1, List.of(APPLE, DOOR, PLAIN), RU_TR)).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(value = PracticeMode.class, names = {"PICTURE_TO_WORD", "WORD_TO_PICTURE", "PICTURE_CARDS"})
    void wordWithoutAPictureIsSkipped(PracticeMode mode) {
        List<Question> questions = composer.compose(mode, List.of(PLAIN, DOOR), 5, VOCABULARY, RU_TR);

        assertThat(questions).extracting(question -> question.item().id()).containsExactly(4L);
    }

    // ---------- card with a picture

    @Test
    void pictureCardAsksForTheWordAndTakesARating() {
        Question card = ask(PracticeMode.PICTURE_CARDS, APPLE, List.of(APPLE));

        assertThat(card.type()).isEqualTo(QuestionType.PICTURE_CARD);
        assertThat(card.content().prompt()).isEqualTo("vocabulary/tr/word-1");
        assertThat(card.content().expectedAnswer()).isEqualTo("elma");
        assertThat(card.rate("EASY")).isEqualTo(Rating.EASY);
        assertRule(BusinessError.ANSWER_INVALID, () -> card.rate("elma"));
    }

    @Test
    void visualReviewShowsPicturesAndFallsBackToTheTranslation() {
        List<Question> questions =
                composer.compose(PracticeMode.VISUAL_REVIEW, List.of(APPLE, PLAIN, DOOR, SEA), 10, VOCABULARY, RU_TR);

        assertThat(questions).extracting(Question::type).containsExactly(QuestionType.PICTURE_CARD,
                QuestionType.FLASHCARD, QuestionType.PICTURE_CARD, QuestionType.PICTURE_CARD);
        assertThat(questions.get(1).content().prompt()).isEqualTo("идея");
    }

    // ---------- together with the old modes

    @Test
    void mixedQuizContainsPictures() {
        List<LearningItem> words = List.of(APPLE, CHEESE, TEA, DOOR, BED, SEA, APPLE);

        assertThat(composer.compose(PracticeMode.MIXED, words, 7, VOCABULARY, RU_TR)).extracting(Question::type)
                .contains(QuestionType.PICTURE_TO_WORD, QuestionType.WORD_TO_PICTURE);
    }

    @Test
    void cardsAndQuizzesAreDifferentSessions() {
        assertThat(PracticeMode.PICTURE_CARDS.sessionType()).isEqualTo(SessionType.FLASHCARD);
        assertThat(PracticeMode.VISUAL_REVIEW.sessionType()).isEqualTo(SessionType.FLASHCARD);
        assertThat(PracticeMode.PICTURE_TO_WORD.sessionType()).isEqualTo(SessionType.QUIZ);
        assertThat(PracticeMode.WORD_TO_PICTURE.sessionType()).isEqualTo(SessionType.QUIZ);
        assertThat(PracticeMode.MIXED.sessionType()).isEqualTo(SessionType.QUIZ);
    }

    @ParameterizedTest
    @EnumSource(value = PracticeMode.class, names = {"PICTURE_TO_WORD", "WORD_TO_PICTURE", "PICTURE_CARDS"})
    void savedQuestionComesBack(PracticeMode mode) {
        Question question = ask(mode, APPLE, VOCABULARY);

        Question restored = composer.restore(question.type(), question.item(), question.content(), RU_TR);

        assertThat(restored).hasSameClassAs(question);
        assertThat(restored.type()).isEqualTo(question.type());
        assertThat(restored.content()).isEqualTo(question.content());
    }

    private Question ask(PracticeMode mode, LearningItem item, List<LearningItem> vocabulary) {
        return composer.compose(mode, List.of(item), 1, vocabulary, RU_TR).getFirst();
    }

    private static void repeat(Runnable check) {
        IntStream.range(0, ATTEMPTS).forEach(i -> check.run());
    }
}
