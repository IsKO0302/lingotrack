package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.DemoWords;
import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.service.CategoryService;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.OnboardingService;
import com.lingotrack.service.ProfileService;
import com.lingotrack.service.VocabularyService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Forms of the window: what is typed in them arrives in the database, what is wrong is explained. */
class EditingInTheWindowTest extends WindowTest {

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private ProfileService profiles;

    @Autowired
    private LearningTrackService tracks;

    @Autowired
    private VocabularyService vocabulary;

    @Autowired
    private CategoryService categories;

    @Autowired
    private MainWindow window;

    @Test
    void ownLanguageCanBeChosenAtTheFirstStart() {
        press("Kendi dilimi seçeceğim");
        type("Adın", "Elif");
        choose("Öğrendiğim dil", "de");
        press("Başla");

        LearningTrack track = tracks.findActive().orElseThrow();
        assertThat(track.details().languages().target()).isEqualTo("de");
        assertThat(vocabulary.search(track.id(), VocabularyFilter.ALL).total()).isZero();
        assertThat(shownTexts()).contains("Merhaba, Elif!");
    }

    @Test
    void newWordNeedsATranslationAndAppearsInTheList() {
        LearningTrack track = openDemo(Section.VOCABULARY);

        press("Kelime ekle");
        type("Kelime veya ifade", "кот");
        press("Kaydet");
        assertThat(shownTexts()).contains("Çeviri 1–300 karakter olmalı.");
        photograph("form-word-error");

        type("Çeviri", "kedi");
        press("Kaydet");

        assertThat(shownTexts()).contains("“кот” eklendi", "kedi").doesNotContain("Çeviri 1–300 karakter olmalı.");
        assertThat(vocabulary.search(track.id(), VocabularyFilter.ALL).total()).isEqualTo(DemoWords.RUSSIAN + 1);

        press("Kategoriler");
        press("Kelimelerim");
        assertThat(shownTexts()).as("the list starts again with its first page").doesNotContain("kedi");
    }

    @Test
    void wordIsDeletedOnlyAfterTheQuestion() {
        LearningTrack track = openDemo(Section.VOCABULARY);

        press("Sil");
        photograph("question-delete");
        press("Vazgeç");
        assertThat(vocabulary.search(track.id(), VocabularyFilter.ALL).total()).isEqualTo(DemoWords.RUSSIAN);

        press("Sil");
        press("Sil");
        assertThat(vocabulary.search(track.id(), VocabularyFilter.ALL).total()).isEqualTo(DemoWords.RUSSIAN - 1);
    }

    @Test
    void wordIsArchivedAndEdited() {
        LearningTrack track = openDemo(Section.VOCABULARY);

        press("Arşivle");
        assertThat(vocabulary.search(track.id(), VocabularyFilter.ALL).total()).isEqualTo(DemoWords.RUSSIAN - 1);

        press("Düzenle");
        type("Not", "Sınavda çıkabilir");
        press("Kaydet");
        assertThat(jdbc.sql("SELECT COUNT(*) FROM vocabulary_items WHERE notes = 'Sınavda çıkabilir'")
                .query(Integer.class).single()).isEqualTo(1);
    }

    @Test
    void categoryIsAdded() {
        LearningTrack track = openDemo(Section.CATEGORIES);

        press("Kategori ekle");
        type("Ad", "Spor");
        photograph("form-category");
        press("Kaydet");

        assertThat(shownTexts()).contains("Spor");
        assertThat(categories.findByTrack(track.id())).hasSize(DemoWords.TOPICS + 1);
    }

    @Test
    void newTrackBecomesActiveAndTheOldOneReturns() {
        openDemo(Section.TRACKS);

        press("Dil ekle");
        choose("Öğrendiğim dil", "fr");
        type("Ad", "Fransızca");
        photograph("form-track");
        press("Kaydet");
        assertThat(tracks.findActive().orElseThrow().details().name()).isEqualTo("Fransızca");

        press("Aktif yap");
        assertThat(tracks.findActive().orElseThrow().details().name()).isNotEqualTo("Fransızca");
    }

    @Test
    void interfaceLanguageAndThemeChangeAtOnce() {
        openDemo(Section.SETTINGS);

        press("Koyu");
        assertThat(brightnessOfTheBackground()).isLessThan(0.25);
        choose("Arayüz dili", InterfaceLanguage.RU);
        photograph("settings-russian-dark");

        assertThat(shownTexts()).contains("Настройки", "Мои слова", "Язык интерфейса");
        ProfileDetails saved = profiles.find().orElseThrow().details();
        assertThat(saved.theme()).isEqualTo(Theme.DARK);
        assertThat(saved.interfaceLanguage()).isEqualTo(InterfaceLanguage.RU);
    }

    @Test
    void errorsSpeakTheLanguageOfTheInterface() {
        openDemo(Section.SETTINGS);
        choose("Arayüz dili", InterfaceLanguage.EN);

        type("Your name", " ");
        press("Save");

        assertThat(shownTexts()).contains("This could not be done", "The name must have 1–40 characters.");
    }

    private LearningTrack openDemo(Section section) {
        LearningTrack track = onboarding.startDemo(
                new ProfileDetails("Deniz", "tr", Theme.LIGHT, InterfaceLanguage.TR));
        onScreen(() -> {
            window.open(section);
            return null;
        });
        settle();
        return track;
    }
}
