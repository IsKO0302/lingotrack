package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.lingotrack.DemoWords;
import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.service.OnboardingService;
import com.lingotrack.service.ProfileService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Tables and backups from the settings page. Only the file window of Windows is replaced. */
class FilesInTheWindowTest extends WindowTest {

    @MockitoBean
    private FileDialogs files;

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private ProfileService profiles;

    @Autowired
    private MainWindow window;

    @TempDir
    private Path folder;

    @BeforeEach
    void openSettings() {
        onboarding.startDemo(new ProfileDetails("Deniz", "tr", Theme.LIGHT, InterfaceLanguage.TR));
        onScreen(() -> {
            window.open(Section.SETTINGS);
            return null;
        });
        settle();
    }

    @Test
    void wordsAreExportedAndWrongRowsAreShownAfterTheImport() throws IOException {
        Path table = folder.resolve("kelimeler.csv");
        when(files.chooseNew(any(), any(), eq("lingotrack-ru.csv"), eq("csv"))).thenReturn(Optional.of(table));
        when(files.chooseExisting(any(), any(), eq("csv"))).thenReturn(Optional.of(table));

        press("Dışa aktar");
        assertThat(shownTexts()).contains(DemoWords.RUSSIAN + " kelime dışa aktarıldı");
        Files.writeString(table, "кот;kedi;;;;;;;;;\n;boş;;;;;;;;;\n", StandardOpenOption.APPEND);
        press("İçe aktar");
        photograph("import-report");

        assertThat(shownTexts()).contains("Eklendi: 1", "Zaten vardı: " + DemoWords.RUSSIAN, "Hatalı: 1",
                "Ve " + (DemoWords.RUSSIAN - 7) + " satır daha.");
        assertThat(count("vocabulary_items")).isEqualTo(DemoWords.ALL + 1);
        press("Kapat");
        assertThat(shownTexts()).doesNotContain("Eklendi: 1");
    }

    @Test
    void backupReturnsWordsAndLook() {
        Path backup = folder.resolve("yedek.db");
        when(files.chooseNew(any(), any(), any(), eq("db"))).thenReturn(Optional.of(backup));
        when(files.chooseExisting(any(), any(), eq("db"))).thenReturn(Optional.of(backup));
        press("Yedek al");
        assertThat(shownTexts()).contains("Yedek kaydedildi");
        press("Koyu");
        jdbc.sql("DELETE FROM vocabulary_items").update();

        press("Yedeği geri yükle");
        assertThat(shownTexts()).contains("yedek.db geri yüklensin mi?");
        photograph("question-restore");
        press("Yedeği geri yükle");

        assertThat(count("vocabulary_items")).isEqualTo(DemoWords.ALL);
        assertThat(profiles.find().orElseThrow().details().theme()).isEqualTo(Theme.LIGHT);
        assertThat(brightnessOfTheBackground()).isGreaterThan(0.9);
    }

    @Test
    void closedFileWindowChangesNothing() {
        when(files.chooseExisting(any(), any(), any())).thenReturn(Optional.empty());

        press("Yedeği geri yükle");
        press("İçe aktar");

        assertThat(count("vocabulary_items")).isEqualTo(DemoWords.ALL);
    }

    @Test
    void wrongFileIsExplained() throws IOException {
        Path text = Files.writeString(folder.resolve("not.csv"), "kelime;çeviri\nHaus;ev\n");
        when(files.chooseExisting(any(), any(), eq("csv"))).thenReturn(Optional.of(text));

        press("İçe aktar");

        assertThat(shownTexts()).contains("Bu işlem yapılamadı");
    }
}
