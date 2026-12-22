package com.lingotrack.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.lingotrack.domain.CefrLevel;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.ItemType;
import com.lingotrack.domain.PartOfSpeech;
import com.lingotrack.domain.Variants;
import com.lingotrack.repository.OwnPictureRepository;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The three collections as files: a typo is found here and not by the learner. */
class LanguagePackFilesTest {

    private static final int AT_LEAST = 120;
    private static final int PER_TOPIC = 4;
    private static final Set<String> LANGUAGES = Set.of("tr", "ru", "en");

    private final ImageCatalog images = new ImageCatalog(mock(OwnPictureRepository.class));

    @Test
    void thereAreTwentyTopicsWithPictures() {
        List<Map<String, String>> topics = TsvFile.read(LanguagePackService.TOPICS);

        assertThat(topics).hasSize(20).allSatisfy(topic ->
                assertThat(images.find(new ImageKey("categories/" + topic.get("image")))).isPresent());
        for (String language : LANGUAGES) {
            assertThat(topics).extracting(topic -> topic.get(language)).doesNotContain("").doesNotHaveDuplicates();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"tr", "ru", "en"})
    void collectionIsLargeAndCoversEveryTopic(String language) {
        List<Map<String, String>> rows = read(language);
        Map<String, Long> sizes = rows.stream()
                .collect(Collectors.groupingBy(row -> row.get("topic"), Collectors.counting()));

        assertThat(rows).hasSizeGreaterThanOrEqualTo(AT_LEAST);
        assertThat(sizes.keySet()).isEqualTo(TsvFile.read(LanguagePackService.TOPICS).stream()
                .map(topic -> topic.get("image")).collect(Collectors.toSet()));
        assertThat(sizes.values()).allMatch(size -> size >= PER_TOPIC);
    }

    @ParameterizedTest
    @ValueSource(strings = {"tr", "ru", "en"})
    void wordsOfDifferentKindsAndLevelsAreThere(String language) {
        List<Map<String, String>> rows = read(language);

        Set<PartOfSpeech> parts = rows.stream().map(row -> row.get("part_of_speech")).filter(part -> !part.isEmpty())
                .map(PartOfSpeech::valueOf).collect(Collectors.toCollection(() -> EnumSet.noneOf(PartOfSpeech.class)));
        Map<CefrLevel, Long> levels = rows.stream()
                .collect(Collectors.groupingBy(row -> CefrLevel.valueOf(row.get("level")), Collectors.counting()));

        assertThat(parts).contains(PartOfSpeech.NOUN, PartOfSpeech.VERB, PartOfSpeech.ADJECTIVE, PartOfSpeech.ADVERB);
        assertThat(rows).filteredOn(row -> ItemType.valueOf(row.get("type")) == ItemType.PHRASE).hasSizeGreaterThan(3);
        assertThat(levels).containsKeys(CefrLevel.A1, CefrLevel.A2, CefrLevel.B1)
                .allSatisfy((level, words) -> assertThat(words).isGreaterThanOrEqualTo(10));
    }

    /** A repeated term would be lost, a repeated translation would be a second right answer in a quiz. */
    @ParameterizedTest
    @ValueSource(strings = {"tr", "ru", "en"})
    void termsPicturesAndTranslationsAreUnique(String language) {
        List<Map<String, String>> rows = read(language);
        Locale target = Locale.forLanguageTag(language);

        assertThat(rows).extracting(row -> row.get("term").toLowerCase(target)).doesNotHaveDuplicates();
        assertThat(rows).extracting(row -> row.get("image")).doesNotHaveDuplicates();
        othersThan(language).forEach(other -> {
            Locale source = Locale.forLanguageTag(other);
            assertThat(rows.stream().flatMap(row -> Variants.split(row.get("translation_" + other)).stream())
                    .map(variant -> variant.toLowerCase(source))).as("to %s", other).doesNotHaveDuplicates();
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"tr", "ru", "en"})
    void everyFieldIsFilledIn(String language) {
        assertThat(read(language)).allSatisfy(row -> {
            boolean phrase = row.get("type").equals("PHRASE");
            assertThat(row.get("part_of_speech").isEmpty()).isEqualTo(phrase);
            assertThat(new Example(row.get("example"), "").markedForm().isEmpty()).isEqualTo(phrase);
            Stream.concat(Stream.of("term", "ipa", "pronunciation", "example"), othersThan(language)
                            .flatMap(other -> Stream.of("translation_" + other, "example_" + other)))
                    .forEach(column -> assertThat(row.get(column)).as(column).isNotBlank()
                            .doesNotContain("  ", "|", "\uFFFD"));
            othersThan(language).forEach(other ->
                    assertThat(row.get("example_" + other)).doesNotContain("[", "]"));
        });
    }

    /** One picture for one word: nothing is borrowed from another language. */
    @ParameterizedTest
    @ValueSource(strings = {"tr", "ru", "en"})
    void everyWordHasItsOwnPictureInItsOwnFolder(String language) {
        String folder = "vocabulary/" + language + "/";
        List<String> expected = read(language).stream().map(row -> folder + row.get("image")).toList();

        List<String> existing = images.all().stream().map(image -> image.key().value())
                .filter(key -> key.startsWith(folder)).toList();

        assertThat(existing).containsExactlyInAnyOrderElementsOf(expected);
    }

    private static List<Map<String, String>> read(String language) {
        return TsvFile.read(LanguagePackService.fileOf(language));
    }

    private static Stream<String> othersThan(String language) {
        return LANGUAGES.stream().filter(other -> !other.equals(language));
    }
}
