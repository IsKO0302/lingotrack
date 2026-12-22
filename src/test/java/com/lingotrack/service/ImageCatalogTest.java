package com.lingotrack.service;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.lingotrack.DemoWords;
import com.lingotrack.domain.Category;
import com.lingotrack.domain.CategoryColor;
import com.lingotrack.domain.CategoryDetails;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.repository.OwnPictureRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ImageCatalogTest {

    private static final Path FOLDER = Path.of("src/main/resources" + ImageCatalog.FOLDER);
    private static final ImageKey AIRPLANE = new ImageKey("vocabulary/airplane");
    private static final ImageKey TRAVEL = new ImageKey("categories/travel");

    private final ImageCatalog catalog = new ImageCatalog(mock(OwnPictureRepository.class));

    // ---------- manifest and files

    @Test
    void manifestAndFilesAreTheSame() throws IOException {
        try (Stream<Path> files = Files.walk(FOLDER)) {
            List<String> keysOfFiles = files.filter(file -> file.toString().endsWith(".webp"))
                    .map(file -> FOLDER.relativize(file).toString().replace('\\', '/').replace(".webp", ""))
                    .toList();

            assertThat(TsvFile.read(ImageCatalog.MANIFEST)).extracting(row -> row.get("relative_key"))
                    .containsExactlyInAnyOrderElementsOf(keysOfFiles);
        }
        assertThat(catalog.all()).hasSameSizeAs(TsvFile.read(ImageCatalog.MANIFEST));
    }

    @Test
    void libraryHasThreeGroups() {
        assertThat(keysOf("core/")).hasSize(8);
        assertThat(keysOf("categories/")).hasSize(DemoWords.TOPICS);
        assertThat(keysOf("vocabulary/")).hasSize(16 + DemoWords.ALL);
    }

    @Test
    void sizeInTheManifestIsTheRealOne() {
        assertThat(catalog.all()).allSatisfy(image ->
                assertThat(WebpSize.of(catalog.read(image.key())))
                        .isEqualTo(new WebpSize(image.width(), image.height())));
    }

    @Test
    void everyPictureHasADescriptionAndAnOrigin() {
        assertThat(catalog.all()).extracting(ImageAsset::description).noneMatch(String::isBlank);
        assertThat(catalog.find(AIRPLANE)).map(ImageAsset::description).contains("uçak");
        assertThat(TsvFile.read(ImageCatalog.MANIFEST)).allSatisfy(row -> {
            assertThat(row.get("source_type")).isIn("LOCAL_GENERATED", "OPEN_LICENSE");
            assertThat(row).extractingByKeys("author", "license", "source_url", "intended_screen")
                    .noneMatch(String::isBlank);
        });
    }

    /** A picture nobody uses is only weight. */
    @Test
    void everyPictureHasItsPlace() {
        List<String> places = Stream.of(
                Stream.of(ScreenIllustration.values()).map(place -> place.key().value()),
                TsvFile.read(LanguagePackService.TOPICS).stream().map(row -> "categories/" + row.get("image")),
                Stream.of("tr", "ru", "en").flatMap(language -> TsvFile.read(LanguagePackService.fileOf(language))
                        .stream().map(row -> "vocabulary/" + language + "/" + row.get("image"))))
                .flatMap(keys -> keys).toList();

        // pictures directly in "vocabulary" belong to no collection, everyone can choose them for an own word
        assertThat(catalog.all()).filteredOn(image -> !image.key().folder().equals("vocabulary"))
                .extracting(image -> image.key().value()).isSubsetOf(places);
    }

    @Test
    void folderDoesNotContainTheOnesInsideIt() {
        assertThat(catalog.findIn("vocabulary")).extracting(image -> image.key().value())
                .contains("vocabulary/airplane").noneMatch(key -> key.startsWith("vocabulary/tr/"));
        assertThat(catalog.findIn("vocabulary/tr")).extracting(image -> image.key().value())
                .contains("vocabulary/tr/elma").allMatch(key -> key.startsWith("vocabulary/tr/"));
        assertThat(catalog.findIn("nothing")).isEmpty();
    }

    /** Even under another name the same file would show two words as one. */
    @Test
    void everyFileIsDifferent() {
        assertThat(catalog.all()).extracting(image -> HexFormat.of().formatHex(sha256(catalog.read(image.key()))))
                .doesNotHaveDuplicates();
    }

    // ---------- choosing a picture

    @ParameterizedTest
    @EnumSource
    void everyScreenHasItsIllustration(ScreenIllustration place) {
        assertThat(catalog.find(place)).map(ImageAsset::key).contains(place.key());
    }

    @Test
    void wordShowsOnlyItsOwnPictureAndNeverTheOneOfItsCategory() {
        assertThat(catalog.findFor(entry(AIRPLANE, TRAVEL))).map(ImageAsset::key).contains(AIRPLANE);
        assertThat(catalog.findFor(entry(null, TRAVEL))).isEmpty();
        assertThat(catalog.findFor(entry(null, null))).isEmpty();
    }

    /** The database may remember a picture that a later version of the application does not have. */
    @Test
    void keyWithoutAFileIsSkipped() {
        ImageKey removed = new ImageKey("vocabulary/removed");

        assertThat(catalog.findFor(entry(removed, TRAVEL))).isEmpty();
        assertRule(BusinessError.IMAGE_UNKNOWN, () -> catalog.read(removed));
    }

    // ---------- damaged library

    @Test
    void missingOrDamagedFileIsLeftOut() {
        Map<String, String> good = row("vocabulary/airplane", "640x640", catalog.read(AIRPLANE).length);
        Map<String, String> missing = row("vocabulary/removed", "640x640", 100);
        Map<String, String> cut = row("categories/travel", "800x600", 100);

        ImageCatalog damaged = new ImageCatalog(List.of(good, missing, cut), mock(OwnPictureRepository.class));

        assertThat(damaged.all()).extracting(ImageAsset::key).containsExactly(AIRPLANE);
        assertThat(damaged.find(TRAVEL)).isEmpty();
    }

    @Test
    void mistakeInTheManifestStopsTheStart() {
        Map<String, String> path = row("../secret", "640x640", 100);

        assertRule(BusinessError.IMAGE_KEY_INVALID, () -> new ImageCatalog(List.of(path), mock(OwnPictureRepository.class)));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "airplane", "vocabulary/", "C:\\photo.png", "../secret", "https://site.com/a",
            "vocabulary/airplane.webp", "Vocabulary/airplane", "vocabulary/tr/", "vocabulary//kitap",
            "vocabulary/tr/-kitap", "a/b/c/d"})
    void pathOrWebAddressIsNotAnImageKey(String value) {
        assertRule(BusinessError.IMAGE_KEY_INVALID, () -> new ImageKey(value));
    }

    private static byte[] sha256(byte[] content) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(content);
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    private List<String> keysOf(String group) {
        return catalog.all().stream().map(image -> image.key().value()).filter(key -> key.startsWith(group)).toList();
    }

    private static Map<String, String> row(String key, String dimensions, int bytes) {
        return Map.of("relative_key", key, "description", "resim", "dimensions", dimensions,
                "file_size", String.valueOf(bytes));
    }

    private static VocabularyEntry entry(ImageKey own, ImageKey ofCategory) {
        ItemDetails details = new ItemDetails("bilet", "билет", Pronunciation.NONE, null, Example.NONE, "", null, own, false);
        Category category = ofCategory == null ? null
                : new Category(1, 1, new CategoryDetails("Seyahat", CategoryColor.BLUE, ofCategory));
        return new VocabularyEntry(ItemDraft.word(null, details).toNewItem(1, Instant.EPOCH), category);
    }
}
