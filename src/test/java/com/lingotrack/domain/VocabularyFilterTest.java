package com.lingotrack.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VocabularyFilterTest {

    @Test
    void unclearSearchMeansEverythingFromTheFirstPage() {
        VocabularyFilter filter =
                new VocabularyFilter(null, null, null, false, null, null, null, false, VocabularyFilter.Sort.NEWEST, -3);

        assertThat(filter).isEqualTo(VocabularyFilter.ALL);
    }

    @Test
    void everyChangeKeepsTheOthersAndLeadsToTheFirstPage() {
        VocabularyFilter narrowed = VocabularyFilter.ALL.withPage(4).withText(" ev ").withCategory(7L)
                .withStatus(LearningStatus.NEW).withFavoritesOnly(true).withKind(ItemType.WORD, PartOfSpeech.NOUN)
                .withLevel(CefrLevel.A2).withPicturesOnly(true).withSort(VocabularyFilter.Sort.ALPHABET);

        assertThat(narrowed).isEqualTo(new VocabularyFilter("ev", 7L, LearningStatus.NEW, true, ItemType.WORD,
                PartOfSpeech.NOUN, CefrLevel.A2, true, VocabularyFilter.Sort.ALPHABET, 1));
        assertThat(narrowed.withPage(3).pageNumber()).isEqualTo(3);
        assertThat(narrowed.withPage(3).withText("el").pageNumber()).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({"0, 1", "1, 1", "20, 1", "21, 2", "40, 2", "41, 3"})
    void pagesAreCounted(long total, int pages) {
        assertThat(new Page<>(List.of(), 1, 20, total).count()).isEqualTo(pages);
    }
}
