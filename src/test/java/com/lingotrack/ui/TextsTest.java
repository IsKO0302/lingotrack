package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.CategoryColor;
import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.ItemType;
import com.lingotrack.domain.LearningStatus;
import com.lingotrack.domain.PartOfSpeech;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.VocabularyFilter.Sort;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.learning.SessionType;
import com.lingotrack.learning.WordSource;
import com.lingotrack.review.Rating;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class TextsTest {

    private static final Path SOURCES = Path.of("src", "main", "java", "com", "lingotrack", "ui");
    private static final Pattern KEY_IN_CODE = Pattern.compile("texts\\.get\\(\\s*\"([A-Za-z.]+[A-Za-z])\"");
    private static final Pattern PLACE = Pattern.compile("\\{\\d}");
    private static final Pattern OTHER_QUOTES = Pattern.compile("['\"]");

    private static final Properties TURKISH = Texts.read(InterfaceLanguage.TR);

    private final Texts texts = new Texts();

    @ParameterizedTest
    @EnumSource(value = InterfaceLanguage.class, mode = EnumSource.Mode.EXCLUDE, names = "TR")
    void everyLanguageHasTheSameTexts(InterfaceLanguage language) {
        Properties translated = Texts.read(language);
        Set<String> expected = new TreeSet<>(TURKISH.stringPropertyNames());
        Arrays.stream(BusinessError.values()).map(error -> "BusinessError." + error).forEach(expected::add);

        assertThat(new TreeSet<>(translated.stringPropertyNames())).isEqualTo(expected);
        for (String key : TURKISH.stringPropertyNames()) {
            assertThat(placesIn(translated.getProperty(key))).as(key).isEqualTo(placesIn(TURKISH.getProperty(key)));
        }
    }

    @ParameterizedTest
    @EnumSource(InterfaceLanguage.class)
    void textsAreFilledInAndUseRealQuotes(InterfaceLanguage language) {
        Texts.read(language).forEach((key, text) ->
                assertThat((String) text).as("%s in %s", key, language).isNotBlank().doesNotContainPattern(OTHER_QUOTES));
    }

    @Test
    void everyKeyInTheCodeHasAText() throws IOException {
        Set<String> used = keysInCode();

        assertThat(used).hasSizeGreaterThan(150).isSubsetOf(TURKISH.stringPropertyNames());
    }

    @Test
    void everyConstantOnTheScreenHasAName() {
        Stream.<Enum<?>[]>of(ItemType.values(), PartOfSpeech.values(), LearningStatus.values(), Sort.values(),
                        CategoryColor.values(), WordSource.values(), SessionType.values(), Rating.values(),
                        Theme.values())
                .flatMap(Arrays::stream)
                .forEach(constant -> assertThat(texts.of(constant)).isNotBlank());
        Arrays.stream(Section.values()).forEach(section -> assertThat(texts.get(section.titleKey())).isNotBlank());
    }

    @Test
    void valuesAreWrittenIntoTheText() {
        assertThat(texts.get("question.delete", "uçak")).isEqualTo("“uçak” silinsin mi?");
    }

    @Test
    void errorsAndLanguagesFollowTheInterface() {
        assertThat(texts.of(BusinessError.WORD_EXISTS)).isEqualTo("Bu kelime zaten var.");
        assertThat(texts.language("ru")).isEqualTo("Rusça");

        texts.switchTo(InterfaceLanguage.RU);

        assertThat(texts.of(BusinessError.WORD_EXISTS)).isEqualTo("Такое слово уже есть.");
        assertThat(texts.language("ru")).isEqualTo("Русский");
    }

    @Test
    void waitingTimeIsShort() {
        Instant noon = Instant.parse("2026-12-19T09:00:00Z");

        assertThat(texts.until(noon, noon)).isEqualTo("şimdi");
        assertThat(texts.until(noon.plus(Duration.ofMinutes(10)), noon)).isEqualTo("10 dk");
        assertThat(texts.until(noon.plus(Duration.ofHours(20)), noon)).isEqualTo("yarın");
        assertThat(texts.until(noon.plus(Duration.ofDays(4)), noon)).isEqualTo("4 gün");
    }

    private static Set<String> placesIn(String text) {
        return PLACE.matcher(text).results().map(MatchResult::group).collect(Collectors.toSet());
    }

    private static Set<String> keysInCode() throws IOException {
        try (Stream<Path> files = Files.walk(SOURCES)) {
            List<Path> classes = files.filter(file -> file.toString().endsWith(".java")).toList();
            return classes.stream()
                    .flatMap(file -> KEY_IN_CODE.matcher(read(file)).results())
                    .map(found -> found.group(1))
                    .collect(Collectors.toCollection(TreeSet::new));
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
