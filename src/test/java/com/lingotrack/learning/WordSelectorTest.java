package com.lingotrack.learning;

import static com.lingotrack.ErrorAssert.assertRule;
import static com.lingotrack.learning.Words.NOW;
import static com.lingotrack.learning.Words.known;
import static com.lingotrack.learning.Words.word;
import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.Example;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.exception.BusinessError;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class WordSelectorTest {

    private static final Instant LONG_AGO = NOW.minus(Duration.ofDays(30));
    private static final Instant FUTURE = NOW.plus(Duration.ofDays(3));

    @Test
    void todayStartsWithTheOldestReviewsAndEndsWithNewWords() {
        WordSelector selector = selector(
                word(1, "yeni", "новый"), known(2, NOW, LONG_AGO), known(3, FUTURE, LONG_AGO),
                known(4, NOW.minusSeconds(5), LONG_AGO), word(5, "taze", "свежий"));

        assertThat(ids(selector.forToday(10))).containsExactly(4L, 2L, 1L, 5L);
    }

    @Test
    void newWordsAreLimitedButReviewsAreNot() {
        WordSelector selector = selector(
                word(1, "a", "а"), word(2, "b", "б"), known(3, NOW, LONG_AGO), known(4, NOW, LONG_AGO));

        assertThat(ids(selector.forToday(1))).containsExactly(3L, 4L, 1L);
        assertThat(ids(selector.forToday(0))).containsExactly(3L, 4L);
    }

    @Test
    void everyWordIsOfferedWithKnownOnesFirst() {
        WordSelector selector = selector(
                word(1, "yeni", "новый"), known(2, FUTURE, LONG_AGO), known(3, NOW, LONG_AGO));

        assertThat(ids(selector.all())).containsExactly(3L, 2L, 1L);
    }

    @Test
    void wordsThatAreNotDueChangeTheirOrder() {
        LearningItem[] waiting = LongStream.rangeClosed(1, 10)
                .mapToObj(id -> known(id, FUTURE, LONG_AGO)).toArray(LearningItem[]::new);

        assertThat(IntStream.range(0, 20).mapToObj(i -> ids(selector(waiting).all())).distinct().count())
                .isGreaterThan(1);
    }

    @Test
    void archivedWordsNeverAppear() {
        LearningItem archived = known(1, NOW, LONG_AGO).archive(NOW);

        assertThat(selector(archived).all()).isEmpty();
        assertThat(selector(archived).forToday(10)).isEmpty();
    }

    @Test
    void categoryFavoritesAndMistakesAreFilters() {
        ItemDetails inCategory = new ItemDetails("ev", "дом", Pronunciation.NONE, null, Example.NONE, "", 7L, null, true);
        LearningItem house = ItemDraft.word(null, inCategory).toNewItem(1, NOW).withId(1);
        WordSelector selector = selector(house, word(2, "kitap", "книга"));

        assertThat(ids(selector.ofCategory(7))).containsExactly(1L);
        assertThat(ids(selector.ofCategory(8))).isEmpty();
        assertThat(ids(selector.favorites())).containsExactly(1L);
        assertThat(ids(selector.withIds(Set.of(2L, 99L)))).containsExactly(2L);
    }

    @Test
    void impossibleSelectionIsRejected() {
        assertRule(BusinessError.SESSION_SIZE_INVALID, () -> WordSelection.of(WordSource.ALL, 0));
        assertRule(BusinessError.SESSION_SIZE_INVALID, () -> WordSelection.of(WordSource.ALL, 101));
        assertRule(BusinessError.SESSION_CATEGORY_MISSING, () -> WordSelection.of(WordSource.CATEGORY, 10));
    }

    private static WordSelector selector(LearningItem... words) {
        return new WordSelector(List.of(words), NOW, new Random());
    }

    private static List<Long> ids(List<LearningItem> words) {
        return words.stream().map(LearningItem::id).toList();
    }
}
