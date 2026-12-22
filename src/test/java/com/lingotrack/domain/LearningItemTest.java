package com.lingotrack.domain;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lingotrack.exception.BusinessError;
import java.time.Instant;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class LearningItemTest {

    private static final Instant NOW = Instant.parse("2026-12-19T10:00:00Z");
    private static final Instant LATER = NOW.plusSeconds(60);
    private static final Locale TURKISH = Locale.forLanguageTag("tr");
    private static final Locale RUSSIAN = Locale.forLanguageTag("ru");

    private final LearningItem word =
            ItemDraft.word(PartOfSpeech.NOUN, ItemDetails.of("yüz", "лицо; сто")).toNewItem(7, NOW);
    private final LearningItem phrase = ItemDraft.phrase(ItemDetails.of("Nasılsın?", "Как дела?")).toNewItem(7, NOW);

    // ---------- checking an answer

    @ParameterizedTest
    @CsvSource({
            "сто,               лицо; сто,  true",
            "'  СТО ',          лицо; сто,  true",
            "сто; лицо,         лицо; сто,  true",
            "лицо; дом,         лицо; сто,  false",
            "дом,               лицо; сто,  false",
            "еще,               ещё,        true",
            "' ; ',             лицо; сто,  false",
            "'',                лицо; сто,  false"})
    void answerMayBeOneOrSeveralOfTheCorrectVariants(String answer, String expected, boolean accepted) {
        assertThat(word.accepts(answer, expected, RUSSIAN)).isEqualTo(accepted);
    }

    @Test
    void missingAnswerIsWrong() {
        assertThat(word.accepts(null, "сто", RUSSIAN)).isFalse();
    }

    @Test
    void letterCaseFollowsTheLanguage() {
        assertThat(word.accepts("ISPARTA", "ısparta", TURKISH)).isTrue();
        assertThat(word.accepts("ISPARTA", "ısparta", Locale.ENGLISH)).isFalse();
    }

    @Test
    void punctuationMattersInAWordButNotInAPhrase() {
        assertThat(phrase.accepts("nasılsın", "Nasılsın?", TURKISH)).isTrue();
        assertThat(phrase.accepts("Bugün, nasılsın", "bugün nasılsın?!", TURKISH)).isTrue();
        assertThat(word.accepts("nasılsın", "Nasılsın?", TURKISH)).isFalse();
    }

    @Test
    void missingApostropheInAPhraseIsForgiven() {
        assertThat(phrase.accepts("dont worry", "Don't worry!", Locale.ENGLISH)).isTrue();
    }

    @Test
    void answerOfPunctuationOnlyIsWrong() {
        assertThat(phrase.accepts("?!", "Nasılsın?", TURKISH)).isFalse();
    }

    // ---------- state

    @Test
    void newItemStartsInTheFirstBox() {
        assertThat(word.review()).isEqualTo(new ReviewState(1, NOW, null, null));
        assertThat(word.status()).isEqualTo(LearningStatus.NEW);
        assertThat(word.metadata()).isEqualTo(new ItemMetadata(0, 7, NOW, NOW, null));
    }

    @Test
    void statusFollowsTheReviewState() {
        assertThat(word.withReview(new ReviewState(2, LATER, NOW, null)).status()).isEqualTo(LearningStatus.LEARNING);
        assertThat(word.withReview(new ReviewState(5, LATER, NOW, NOW)).status()).isEqualTo(LearningStatus.MASTERED);
    }

    @Test
    void archiveHidesTheStatusAndRestoringBringsItBack() {
        LearningItem mastered = word.withReview(new ReviewState(5, LATER, NOW, NOW));

        LearningItem archived = mastered.archive(LATER);

        assertThat(archived.status()).isEqualTo(LearningStatus.ARCHIVED);
        assertThat(archived.archive(LATER.plusSeconds(1)).metadata().archivedAt()).isEqualTo(LATER);
        assertThat(archived.restore().status()).isEqualTo(LearningStatus.MASTERED);
    }

    @Test
    void actionsReturnANewObjectOfTheSameClass() {
        LearningItem favorite = word.withFavorite(true);

        assertThat(favorite.details().favorite()).isTrue();
        assertThat(word.details().favorite()).isFalse();
        assertThat(favorite).isInstanceOfSatisfying(WordCard.class,
                card -> assertThat(card.partOfSpeech()).isEqualTo(PartOfSpeech.NOUN));
        assertThat(phrase.withFavorite(true)).isInstanceOf(PhraseCard.class);
    }

    @Test
    void editingKeepsTheProgress() {
        ReviewState progress = new ReviewState(3, LATER, NOW, null);

        LearningItem edited = ItemDraft.phrase(ItemDetails.of("yüz yüze", "лицом к лицу"))
                .applyTo(word.withId(5).withReview(progress), LATER);

        assertThat(edited).isInstanceOf(PhraseCard.class);
        assertThat(edited.review()).isEqualTo(progress);
        assertThat(edited.metadata()).isEqualTo(new ItemMetadata(5, 7, NOW, LATER, null));
    }

    // ---------- impossible states

    @ParameterizedTest
    @ValueSource(ints = {0, 6, 99})
    void boxOutsideTheSystemIsImpossible(int box) {
        assertThatThrownBy(() -> new ReviewState(box, NOW, null, null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void wordCannotBeMasteredBeforeItWasIntroduced() {
        assertThatThrownBy(() -> new ReviewState(5, NOW, null, NOW)).isInstanceOf(IllegalArgumentException.class);
    }

    // ---------- fields typed by the user

    @Test
    void termAndTranslationAreRequired() {
        assertRule(BusinessError.WORD_TERM_INVALID, () -> ItemDetails.of("  ", "дом"));
        assertRule(BusinessError.WORD_TERM_INVALID, () -> ItemDetails.of("a".repeat(201), "дом"));
        assertRule(BusinessError.WORD_TRANSLATION_INVALID, () -> ItemDetails.of("ev", null));
        assertRule(BusinessError.WORD_TRANSLATION_INVALID, () -> ItemDetails.of("ev", " ; ; "));
        assertRule(BusinessError.WORD_TRANSLATION_INVALID, () -> ItemDetails.of("ev", "a".repeat(301)));
    }

    @Test
    void notesAndPronunciationAreLimited() {
        String tooLong = "a".repeat(501);

        assertRule(BusinessError.WORD_TEXT_TOO_LONG,
                () -> new ItemDetails("ev", "дом", new Pronunciation(tooLong, ""), null, Example.NONE, "", null, null, false));
        assertRule(BusinessError.WORD_TEXT_TOO_LONG,
                () -> new ItemDetails("ev", "дом", Pronunciation.NONE, null, Example.NONE, tooLong, null, null, false));
    }
}
