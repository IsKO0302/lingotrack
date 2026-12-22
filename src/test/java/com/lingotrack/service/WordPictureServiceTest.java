package com.lingotrack.service;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.DatabaseTest;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.exception.BusinessError;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;

/** Which pictures a word can get: free ones of the library or a file of the user. */
class WordPictureServiceTest extends DatabaseTest {

    @TempDir
    private Path folder;

    @Autowired
    private OnboardingService onboarding;
    @Autowired
    private VocabularyService vocabulary;
    @Autowired
    private WordPictureService pictures;
    @Autowired
    private ImageCatalog catalog;

    private long track;

    @BeforeEach
    void startTrack() {
        track = onboarding.start(new ProfileDetails("Test", "ru", Theme.LIGHT),
                new TrackDetails("Türkçe", "", new LanguagePair("ru", "tr"), TrackGoals.DEFAULT), false).id();
    }

    // ---------- library

    @Test
    void libraryOffersPicturesOfTheLanguageFirstAndNeverOnesOfCategories() {
        List<String> keys = keysOfFree();

        assertThat(keys.getFirst()).startsWith("vocabulary/tr/");
        assertThat(keys).contains("vocabulary/tr/kitap", "vocabulary/book")
                .allMatch(key -> key.startsWith("vocabulary/"))
                .noneMatch(key -> key.startsWith("vocabulary/ru/") || key.startsWith("vocabulary/en/"));
    }

    @Test
    void pictureOfAnotherWordIsNotOffered() {
        long id = add("kitap", new ImageKey("vocabulary/tr/kitap"));
        assertThat(keysOfFree()).doesNotContain("vocabulary/tr/kitap");

        vocabulary.delete(id);
        assertThat(keysOfFree()).contains("vocabulary/tr/kitap");
    }

    // ---------- file of the user

    @Test
    void ownFileIsMadeSmallerAndShown() throws IOException {
        ImageKey key = pictures.add(picture("photo.png", 2400, 1200, Color.ORANGE));

        assertThat(key.folder()).isEqualTo("own");
        ImageAsset asset = catalog.find(key).orElseThrow();
        assertThat(asset.width()).isEqualTo(800);
        assertThat(asset.height()).isEqualTo(400);
        BufferedImage stored = ImageIO.read(new ByteArrayInputStream(catalog.read(key)));
        assertThat(stored.getWidth()).isEqualTo(800);
        assertThat(new Color(stored.getRGB(400, 200)).getRed()).isGreaterThan(240);

        long word = add("mangal", key);
        assertThat(catalog.findFor(vocabulary.get(word))).map(ImageAsset::description).contains("mangal");
    }

    @Test
    void smallPictureKeepsItsSizeAndATransparentOneGetsABrightBackground() throws IOException {
        ImageKey key = pictures.add(picture("icon.png", 60, 40, new Color(0, 0, 0, 0)));

        BufferedImage stored = ImageIO.read(new ByteArrayInputStream(catalog.read(key)));
        assertThat(stored.getWidth()).isEqualTo(60);
        assertThat(new Color(stored.getRGB(30, 20)).getGreen()).isGreaterThan(240);
    }

    /** The key is made from the contents, so the same photo cannot secretly belong to two words. */
    @Test
    void sameFileForASecondWordIsNoticed() throws IOException {
        Path photo = picture("photo.png", 300, 300, Color.BLUE);
        add("deniz", pictures.add(photo));

        ImageKey again = pictures.add(photo);

        assertRule(BusinessError.IMAGE_IN_USE, () -> add("gök", again));
    }

    @Test
    void pictureLeavesTheDatabaseTogetherWithItsWord() throws IOException {
        long first = add("deniz", pictures.add(picture("a.png", 50, 50, Color.BLUE)));
        long second = add("orman", pictures.add(picture("b.png", 50, 50, Color.GREEN)));
        assertThat(count("own_pictures")).isEqualTo(2);

        vocabulary.update(first, draft("deniz", null));
        assertThat(count("own_pictures")).isEqualTo(1);
        vocabulary.delete(second);
        assertThat(count("own_pictures")).isZero();
    }

    /** The form was closed without saving. */
    @Test
    void pictureNobodyTookIsForgotten() throws IOException {
        ImageKey unused = pictures.add(picture("a.png", 50, 50, Color.BLUE));
        pictures.add(picture("b.png", 50, 50, Color.GREEN));

        assertThat(catalog.find(unused)).isEmpty();
        assertThat(count("own_pictures")).isEqualTo(1);
    }

    @Test
    void textOrAMissingFileIsNotAPicture() throws IOException {
        Path text = Files.writeString(folder.resolve("photo.png"), "not a picture");
        Path cut = Files.write(folder.resolve("cut.png"),
                Arrays.copyOf(Files.readAllBytes(picture("whole.png", 200, 200, Color.RED)), 60));

        assertRule(BusinessError.IMAGE_FILE_INVALID, () -> pictures.add(text));
        assertRule(BusinessError.IMAGE_FILE_INVALID, () -> pictures.add(cut));
        assertRule(BusinessError.IMAGE_FILE_INVALID, () -> pictures.add(folder.resolve("no-such.png")));
        assertThat(count("own_pictures")).isZero();
    }

    /** A tiny file can promise a gigantic picture, so the size is checked before anything is unpacked. */
    @Test
    void giganticPictureIsRefusedBeforeItIsOpened() throws IOException {
        byte[] content = Files.readAllBytes(picture("bomb.png", 10, 10, Color.RED));
        content[16] = 0;
        content[17] = 1; // the header now promises 65 546 × 65 546 pixels
        content[20] = 0;
        content[21] = 1;
        Path bomb = Files.write(folder.resolve("bomb.png"), content);

        assertRule(BusinessError.IMAGE_FILE_TOO_BIG, () -> pictures.add(bomb));
    }

    private List<String> keysOfFree() {
        return pictures.findFree(track).stream().map(image -> image.key().value()).toList();
    }

    private Path picture(String name, int width, int height, Color color) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(color);
        graphics.fillRect(0, 0, width, height);
        graphics.dispose();
        Path file = folder.resolve(name);
        ImageIO.write(image, "png", file.toFile());
        return file;
    }

    private long add(String term, ImageKey image) {
        return vocabulary.create(track, draft(term, image)).id();
    }

    private static ItemDraft draft(String term, ImageKey image) {
        return ItemDraft.word(null, new ItemDetails(term, "перевод " + term, Pronunciation.NONE, null, Example.NONE, "",
                null, image, false));
    }
}
