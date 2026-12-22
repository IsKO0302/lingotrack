package com.lingotrack.learning;

import static com.lingotrack.learning.Words.RU_TR;
import static com.lingotrack.learning.Words.withExample;
import static com.lingotrack.learning.Words.word;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lingotrack.domain.LearningItem;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class QuestionComposerTest {

    private static final LearningItem HOUSE = withExample(1, "ev", "Bu bir [ev].", "Это дом.");
    private static final LearningItem BOOK = word(2, "kitap", "книга");
    private static final LearningItem TREE = word(3, "ağaç", "дерево");
    private static final List<LearningItem> VOCABULARY = List.of(HOUSE, BOOK, TREE);

    private final QuestionComposer composer = new QuestionComposer(List.of(
            new FlashcardFactory(), new MultipleChoiceFactory(), new TranslationFactory(), new FillBlankFactory(),
            new TrueFalseFactory()), new Random(1));

    @Test
    void eachWordIsAskedOnceInTheGivenOrder() {
        List<Question> questions = composer.compose(PracticeMode.FLASHCARDS, VOCABULARY, 2, VOCABULARY, RU_TR);

        assertThat(questions).extracting(question -> question.item().id()).containsExactly(1L, 2L);
        assertThat(composer.compose(PracticeMode.FLASHCARDS, VOCABULARY, 50, VOCABULARY, RU_TR)).hasSize(3);
    }

    @Test
    void wordsThatDoNotSuitTheModeAreSkipped() {
        List<Question> questions = composer.compose(
                PracticeMode.FILL_BLANK, List.of(BOOK, HOUSE), 1, VOCABULARY, RU_TR);

        assertThat(questions).extracting(question -> question.item().id()).containsExactly(1L);
    }

    @Test
    void mixedModeChangesTheTypeAndReplacesAnImpossibleOne() {
        List<LearningItem> words = List.of(HOUSE, BOOK, TREE, BOOK, TREE);

        List<Question> questions = composer.compose(PracticeMode.MIXED, words, 5, VOCABULARY, RU_TR);

        assertThat(questions).extracting(Question::type).containsExactly(
                QuestionType.MULTIPLE_CHOICE, QuestionType.MULTIPLE_CHOICE, QuestionType.TRANSLATION,
                QuestionType.TRUE_FALSE, QuestionType.TRUE_FALSE);
        assertThat(questions).extracting(question -> question.content().direction()).startsWith(
                Direction.TARGET_TO_NATIVE, Direction.NATIVE_TO_TARGET);
    }

    @Test
    void availabilityDependsOnTheWords() {
        List<LearningItem> onlyBook = List.of(BOOK);

        assertThat(composer.isAvailable(PracticeMode.CHOOSE_WORD, onlyBook, RU_TR)).isFalse();
        assertThat(composer.isAvailable(PracticeMode.TRUE_FALSE, onlyBook, RU_TR)).isFalse();
        assertThat(composer.isAvailable(PracticeMode.FILL_BLANK, onlyBook, RU_TR)).isFalse();
        assertThat(composer.isAvailable(PracticeMode.TYPE_TRANSLATION, onlyBook, RU_TR)).isTrue();
        assertThat(composer.isAvailable(PracticeMode.MIXED, onlyBook, RU_TR)).isTrue();
        assertThat(composer.isAvailable(PracticeMode.FLASHCARDS, List.of(), RU_TR)).isFalse();
    }

    @Test
    void savedQuestionComesBackAsTheSameClass() {
        for (Question question : composer.compose(PracticeMode.MIXED, VOCABULARY, 3, VOCABULARY, RU_TR)) {
            Question restored = composer.restore(question.type(), question.item(), question.content(), RU_TR);

            assertThat(restored).hasSameClassAs(question);
            assertThat(restored.content()).isEqualTo(question.content());
        }
    }

    @Test
    void missingFactoryIsAMistakeOfTheProgrammer() {
        QuestionComposer empty = new QuestionComposer(List.of(), new Random());

        assertThatThrownBy(() -> empty.compose(PracticeMode.FLASHCARDS, VOCABULARY, 1, VOCABULARY, RU_TR))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("FLASHCARD");
    }
}
