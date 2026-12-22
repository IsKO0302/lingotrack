package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.service.OnboardingService;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** The picture of a word is added, replaced and removed in its form. */
class PictureOfAWordInTheWindowTest extends WindowTest {

    private static final String LIBRARY = "Kütüphaneden seç";
    private static final String FILE = "Dosyadan ekle";
    private static final String REMOVE = "Görseli kaldır";

    @TempDir
    private Path folder;

    @MockitoBean
    private FileDialogs files;

    @Autowired
    private OnboardingService onboarding;
    @Autowired
    private MainWindow window;

    private LearningTrack track;

    @BeforeEach
    void openWords() {
        track = onboarding.startDemo(new ProfileDetails("Deniz", "tr", Theme.LIGHT, InterfaceLanguage.TR));
        onScreen(() -> {
            window.open(Section.VOCABULARY);
            return null;
        });
        settle();
    }

    @Test
    void newWordTakesAFreePictureOfTheLibrary() {
        press("Kelime ekle");
        assertThat(shownTexts()).contains("Yeni kelime", LIBRARY, FILE).doesNotContain(REMOVE);
        type("Kelime veya ifade", "аэродром");
        type("Çeviri", "havaalanı");
        assertThat(shownTexts()).as("the form says whose picture it is").contains("аэродром");

        press(LIBRARY);
        assertThat(offered()).contains("vocabulary/airplane").allMatch(key -> key.startsWith("vocabulary/"))
                .as("all pictures of the Russian collection already have their words")
                .noneMatch(key -> key.startsWith("vocabulary/ru/"));
        press("uçak");
        photograph("form-word-picture");
        press("Kaydet");

        assertThat(pictureOf("аэродром")).isEqualTo("vocabulary/airplane");
    }

    @Test
    void pictureIsReplacedByAFileAndThenRemoved() throws IOException {
        Path photo = folder.resolve("photo.png");
        ImageIO.write(new BufferedImage(300, 200, BufferedImage.TYPE_INT_RGB), "png", photo.toFile());
        when(files.choosePicture(any(), any())).thenReturn(Optional.of(photo));
        String term = editFirst();
        assertThat(pictureOf(term)).startsWith("vocabulary/ru/");

        press(FILE);
        press("Kaydet");
        assertThat(pictureOf(term)).startsWith("own/");

        press("Düzenle");
        press(REMOVE);
        assertThat(shownTexts()).doesNotContain(REMOVE);
        press("Kaydet");
        assertThat(pictureOf(term)).isNull();
        assertThat(count("own_pictures")).isZero();
    }

    @Test
    void wrongFileIsExplainedAndThePictureStays() throws IOException {
        Path text = Files.writeString(folder.resolve("text.png"), "text");
        when(files.choosePicture(any(), any())).thenReturn(Optional.of(text));
        String term = editFirst();
        String before = pictureOf(term);

        press(FILE);
        assertThat(shownTexts()).contains("Bu dosya resim olarak açılamadı. PNG, JPG veya WebP seç.");
        press("Kaydet");

        assertThat(pictureOf(term)).isEqualTo(before);
    }

    @Test
    void closedFileWindowChangesNothing() {
        when(files.choosePicture(any(), any())).thenReturn(Optional.empty());
        String term = editFirst();
        String before = pictureOf(term);

        press(FILE);
        press("Kaydet");

        assertThat(pictureOf(term)).isEqualTo(before);
    }

    private String editFirst() {
        press("Düzenle");
        return onScreen(() -> all(TextField.class).stream()
                .map(TextField::getText)
                .filter(text -> jdbc.sql("SELECT COUNT(*) FROM vocabulary_items WHERE track_id = ? AND term = ?")
                        .param(track.id()).param(text).query(Integer.class).single() == 1)
                .findFirst().orElseThrow());
    }

    private List<String> offered() {
        return onScreen(() -> all(ToggleButton.class).stream().map(ToggleButton::getUserData)
                .filter(ImageKey.class::isInstance)
                .map(key -> ((ImageKey) key).value()).toList());
    }

    /** Null if the word has none. */
    private String pictureOf(String term) {
        return (String) jdbc.sql("SELECT image_key FROM vocabulary_items WHERE track_id = ? AND term = ?")
                .param(track.id()).param(term).query().singleRow().get("image_key");
    }
}
