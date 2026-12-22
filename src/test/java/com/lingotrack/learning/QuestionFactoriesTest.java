package com.lingotrack.learning;

import static com.lingotrack.ErrorAssert.assertRule;
import static com.lingotrack.learning.Direction.NATIVE_TO_TARGET;
import static com.lingotrack.learning.Direction.TARGET_TO_NATIVE;
import static com.lingotrack.learning.Words.RU_TR;
import static com.lingotrack.learning.Words.phrase;
import static com.lingotrack.learning.Words.withExample;
import static com.lingotrack.learning.Words.word;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lingotrack.domain.LearningItem;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.review.Rating;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class QuestionFactoriesTest {

    /** Choices are random, so every rule about them is checked many times. */
    private static final int ATTEMPTS = 200;

    private static final LearningItem FACE = word(1, "yüz", "лицо; сто");
    private static final LearningItem HOUSE = word(2, "ev", "дом");
    private static final LearningItem BOOK = word(3, "kitap", "книга");
    private static final LearningItem TREE = word(4, "ağaç", "дерево");
    private static final LearningItem SEA = word(5, "deniz", "море");

    // ---------- flashcard

    @Test
    void flashcardShowsBothSidesInTheChosenDirection() {
        Question forward = create(new FlashcardFactory(), FACE, TARGET_TO_NATIVE, List.of(FACE)).orElseThrow();
        Question reversed = create(new FlashcardFactory(), FACE, NATIVE_TO_TARGET, List.of(FACE)).orElseThrow();

        assertThat(forward.content().prompt()).isEqualTo("yüz");
        assertThat(forward.content().expectedAnswer()).isEqualTo("лицо; сто");
        assertThat(reversed.content().prompt()).isEqualTo("лицо; сто");
        assertThat(reversed.content().expectedAnswer()).isEqualTo("yüz");
    }

    @ParameterizedTest
    @EnumSource(Rating.class)
    void flashcardTakesTheRatingOfTheUser(Rating rating) {
        Question card = create(new FlashcardFactory(), FACE, TARGET_TO_NATIVE, List.of()).orElseThrow();

        assertThat(card.rate(rating.name())).isEqualTo(rating);
        assertThat(card.isCorrect(rating.name())).isEqualTo(rating != Rating.AGAIN);
    }

    @Test
    void flashcardRefusesAnythingButARating() {
        Question card = create(new FlashcardFactory(), FACE, TARGET_TO_NATIVE, List.of()).orElseThrow();

        assertRule(BusinessError.ANSWER_INVALID, () -> card.rate("лицо"));
        assertRule(BusinessError.ANSWER_INVALID, () -> card.rate(null));
    }

    // ---------- multiple choice

    @Test
    void choiceHasFourDifferentOptionsWithTheCorrectOne() {
        List<LearningItem> vocabulary = List.of(FACE, HOUSE, BOOK, TREE, SEA);
        repeat(() -> {
            Question question = create(new MultipleChoiceFactory(), FACE, TARGET_TO_NATIVE, vocabulary).orElseThrow();

            assertThat(question.options()).hasSize(4).doesNotHaveDuplicates().contains("лицо; сто");
        });
    }

    @Test
    void smallVocabularyGivesThreeOptionsAndATinyOneNone() {
        assertThat(create(new MultipleChoiceFactory(), FACE, TARGET_TO_NATIVE, List.of(FACE, HOUSE, BOOK))
                .orElseThrow().options()).hasSize(3);
        assertThat(create(new MultipleChoiceFactory(), FACE, TARGET_TO_NATIVE, List.of(FACE, HOUSE))).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void synonymIsNeverOfferedAsAWrongAnswer(Direction direction) {
        LearningItem synonym = word(6, "surat", "Лицо");
        List<LearningItem> vocabulary = List.of(FACE, synonym, HOUSE, BOOK, TREE);
        repeat(() -> {
            Question question = create(new MultipleChoiceFactory(), FACE, direction, vocabulary).orElseThrow();

            assertThat(question.options()).hasSize(4).doesNotContain("Лицо", "surat");
        });
    }

    @Test
    void wrongOptionsDoNotRepeatEachOther() {
        LearningItem building = word(7, "bina", "здание; дом");
        List<LearningItem> vocabulary = List.of(FACE, HOUSE, building, BOOK);
        repeat(() -> {
            Question question = create(new MultipleChoiceFactory(), FACE, TARGET_TO_NATIVE, vocabulary).orElseThrow();

            assertThat(question.options()).hasSize(3).contains("книга");
        });
    }

    /** A phrase ignores the full stop and a word does not, but the user sees two equal options. */
    @Test
    void wordAndPhraseWithTheSameTranslationAreOneOption() {
        LearningItem thanks = word(6, "sağol", "спасибо");
        LearningItem thankYou = phrase(7, "Teşekkür ederim.", "Спасибо.");
        repeat(() -> {
            List<LearningItem> vocabulary = List.of(thanks, thankYou, HOUSE, BOOK);
            assertThat(create(new MultipleChoiceFactory(), HOUSE, TARGET_TO_NATIVE, vocabulary).orElseThrow().options())
                    .hasSize(3).contains("книга");
            assertThat(create(new MultipleChoiceFactory(), thanks, TARGET_TO_NATIVE, vocabulary).orElseThrow().options())
                    .doesNotContain("Спасибо.");
            assertThat(create(new MultipleChoiceFactory(), thankYou, TARGET_TO_NATIVE, vocabulary).orElseThrow().options())
                    .doesNotContain("спасибо");
        });
    }

    @Test
    void wordsAreMixedWithPhrasesOnlyWhenThereAreNotEnoughWords() {
        LearningItem hello = phrase(8, "Nasılsın?", "Как дела?");
        List<LearningItem> enough = List.of(FACE, hello, HOUSE, BOOK, TREE);
        repeat(() -> assertThat(create(new MultipleChoiceFactory(), FACE, TARGET_TO_NATIVE, enough)
                .orElseThrow().options()).doesNotContain("Как дела?"));

        assertThat(create(new MultipleChoiceFactory(), FACE, TARGET_TO_NATIVE, List.of(FACE, hello, HOUSE))
                .orElseThrow().options()).contains("Как дела?");
    }

    @Test
    void correctOptionDoesNotAlwaysStandAtTheSamePlace() {
        QuestionContext context = new QuestionContext(
                TARGET_TO_NATIVE, RU_TR, List.of(FACE, HOUSE, BOOK, TREE, SEA), new Random(5));

        assertThat(IntStream.range(0, ATTEMPTS)
                .map(i -> new MultipleChoiceFactory().create(FACE, context).orElseThrow()
                        .options().indexOf("лицо; сто"))
                .distinct().boxed().toList()).containsExactlyInAnyOrder(0, 1, 2, 3);
    }

    @Test
    void choiceIsCheckedByJava() {
        Question question = create(new MultipleChoiceFactory(), HOUSE, TARGET_TO_NATIVE, List.of(HOUSE, BOOK, TREE))
                .orElseThrow();

        assertThat(question.rate("дом")).isEqualTo(Rating.GOOD);
        assertThat(question.rate("книга")).isEqualTo(Rating.AGAIN);
        assertRule(BusinessError.ANSWER_INVALID, () -> question.rate("такого варианта нет"));
        assertRule(BusinessError.ANSWER_INVALID, () -> question.rate(null));
    }

    @Test
    void choiceWithoutTheCorrectOptionIsImpossible() {
        QuestionContent broken = new QuestionContent(TARGET_TO_NATIVE, "ev", "", "дом", List.of("книга", "море"));

        assertThatThrownBy(() -> new MultipleChoiceQuestion(QuestionType.MULTIPLE_CHOICE, HOUSE, broken))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ---------- typed translation

    @ParameterizedTest
    @CsvSource({"сто, GOOD", "' ЛИЦО ', GOOD", "сто; лицо, GOOD", "дом, AGAIN", "'', AGAIN"})
    void typedTranslationIsCheckedByTheWord(String answer, Rating rating) {
        Question question = create(new TranslationFactory(), FACE, TARGET_TO_NATIVE, List.of()).orElseThrow();

        assertThat(question.rate(answer)).isEqualTo(rating);
    }

    @Test
    void typedWordFollowsTheRulesOfItsLanguage() {
        LearningItem light = word(9, "ışık", "свет");
        Question question = create(new TranslationFactory(), light, NATIVE_TO_TARGET, List.of()).orElseThrow();

        assertThat(question.content().prompt()).isEqualTo("свет");
        assertThat(question.rate("IŞIK")).isEqualTo(Rating.GOOD);
        assertThat(question.rate("işik")).isEqualTo(Rating.AGAIN);
    }

    // ---------- missing word

    @Test
    void markedFormIsHidden() {
        LearningItem go = withExample(1, "gitmek", "Yarın okula [gidiyorum].", "Завтра я иду в школу.");

        Question question = create(new FillBlankFactory(), go, TARGET_TO_NATIVE, List.of()).orElseThrow();

        assertThat(question.content().prompt()).isEqualTo("Yarın okula _____.");
        assertThat(question.content().promptDetail()).isEqualTo("Завтра я иду в школу.");
        assertThat(question.rate("Gidiyorum")).isEqualTo(Rating.GOOD);
        assertThat(question.rate("gitmek")).isEqualTo(Rating.AGAIN);
    }

    @Test
    void markedFormDoesNotStayInAnotherPlace() {
        LearningItem apple = withExample(1, "elma", "Elma güzel, bu [elma] kırmızı, elmalar tatlı.", "Яблоко.");

        assertThat(create(new FillBlankFactory(), apple, NATIVE_TO_TARGET, List.of()).orElseThrow()
                .content().prompt()).isEqualTo("_____ güzel, bu _____ kırmızı, elmalar tatlı.");
    }

    @Test
    void everyWholeWordIsHiddenWithoutAMark() {
        LearningItem book = withExample(1, "kitap", "Kitap, kitap ve kitaplık.", "Книга, книга и шкаф.");

        Question question = create(new FillBlankFactory(), book, NATIVE_TO_TARGET, List.of()).orElseThrow();

        assertThat(question.content().prompt()).isEqualTo("_____, _____ ve kitaplık.");
        assertThat(question.content().expectedAnswer()).isEqualTo("Kitap");
    }

    @Test
    void specialCharactersOfTheSentenceStay() {
        LearningItem price = withExample(1, "fiyat", "Bu fiyat 5$ veya \\10.", "Цена 5$.");

        assertThat(create(new FillBlankFactory(), price, NATIVE_TO_TARGET, List.of()).orElseThrow()
                .content().prompt()).isEqualTo("Bu _____ 5$ veya \\10.");
    }

    @ParameterizedTest
    @CsvSource({
            "at,    Saatim bozuldu.,  У меня сломались часы.",
            "at,    '',               ''",
            "at,    Bu bir at.,       ''"})
    void exampleWithoutTheWordOrItsTranslationDoesNotSuit(String term, String sentence, String translation) {
        LearningItem item = withExample(1, term, sentence, translation);

        assertThat(create(new FillBlankFactory(), item, NATIVE_TO_TARGET, List.of())).isEmpty();
    }

    // ---------- true or false

    @Test
    void trueFalseShowsTheRealTranslationOrAWrongOne() {
        List<Question> questions = new ArrayList<>();
        QuestionContext context = new QuestionContext(TARGET_TO_NATIVE, RU_TR, List.of(HOUSE, BOOK), new Random(3));
        repeat(() -> questions.add(new TrueFalseFactory().create(HOUSE, context).orElseThrow()));

        assertThat(questions).allSatisfy(question -> {
            boolean real = question.content().promptDetail().equals("дом");
            assertThat(question.content().expectedAnswer()).isEqualTo(String.valueOf(real));
        });
        assertThat(questions).extracting(question -> question.content().expectedAnswer()).contains("true", "false");
    }

    /** It can be guessed, so it never promotes the word. */
    @Test
    void correctTrueFalseAnswerIsOnlyHard() {
        QuestionContent content = new QuestionContent(TARGET_TO_NATIVE, "ev", "книга", "false", List.of());
        Question question = new TrueFalseQuestion(HOUSE, content);

        assertThat(question.rate("false")).isEqualTo(Rating.HARD);
        assertThat(question.rate("true")).isEqualTo(Rating.AGAIN);
        assertRule(BusinessError.ANSWER_INVALID, () -> question.rate("belki"));
    }

    @Test
    void trueFalseNeedsAnotherWord() {
        assertThat(create(new TrueFalseFactory(), HOUSE, TARGET_TO_NATIVE, List.of(HOUSE))).isEmpty();
    }

    private static Optional<Question> create(QuestionFactory factory, LearningItem item, Direction direction,
                                             List<LearningItem> vocabulary) {
        return factory.create(item, new QuestionContext(direction, RU_TR, vocabulary, new Random()));
    }

    private static void repeat(Runnable check) {
        IntStream.range(0, ATTEMPTS).forEach(i -> check.run());
    }
}
