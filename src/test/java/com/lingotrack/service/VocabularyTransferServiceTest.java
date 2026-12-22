package com.lingotrack.service;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.lingotrack.DatabaseTest;
import com.lingotrack.DemoWords;
import com.lingotrack.domain.CefrLevel;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.PartOfSpeech;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.domain.WordCard;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.service.ImportReport.SkippedRow;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

class VocabularyTransferServiceTest extends DatabaseTest {

    @Autowired
    private VocabularyTransferService transfer;

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private LearningTrackService tracks;

    @Autowired
    private VocabularyService vocabulary;

    @Autowired
    private CategoryService categories;

    @TempDir
    private Path folder;

    private LearningTrack demo;
    private long empty;

    @BeforeEach
    void createTracks() {
        demo = onboarding.startDemo(new ProfileDetails("Deniz", "tr", Theme.LIGHT));
        empty = tracks.create(new TrackDetails("Almanca", "", new LanguagePair("tr", "de"), new TrackGoals(10, 10))).id();
    }

    @Test
    void exportedWordsCanBeImportedIntoAnotherTrack() {
        Path file = folder.resolve("kelimeler.csv");

        int exported = transfer.exportTo(file, demo.id());
        ImportReport report = transfer.importFrom(file, empty);

        assertThat(exported).isEqualTo(DemoWords.RUSSIAN);
        assertThat(report.added()).isEqualTo(DemoWords.RUSSIAN);
        assertThat(report.skipped()).isEmpty();
        assertThat(find(empty, "самолёт").item().details()).usingRecursiveComparison().ignoringFields("categoryId")
                .isEqualTo(find(demo.id(), "самолёт").item().details());
        assertThat(find(empty, "самолёт").category().details().name()).isEqualTo("Ulaşım");
        assertThat(((WordCard) find(empty, "самолёт").item()).partOfSpeech()).isEqualTo(PartOfSpeech.NOUN);
        assertThat(categories.findByTrack(empty)).hasSize(DemoWords.TOPICS);
    }

    @Test
    void wrongRowsAreReportedAndTheOthersAreImported() {
        vocabulary.create(empty, ItemDraft.word(null, ItemDetails.of("Hund", "köpek")));
        long archived = vocabulary.create(empty, ItemDraft.word(null, ItemDetails.of("Katze", "kedi"))).id();
        vocabulary.archive(archived);

        ImportReport report = importText("""
                term;translation;type;part_of_speech;example;image
                Haus;ev;WORD;NOUN;;vocabulary/airplane
                hund;başka bir çeviri;;;;
                Katze;kedi;;;;
                ;çevirisi var;;;;
                Baum;ağaç;TREE;;;
                Buch;kitap;;;İki [işaret] [var];
                Auto;araba;;;;vocabulary/spaceship
                Haus;tekrar;;;;

                "Guten Tag";"iyi günler; merhaba";phrase;;;
                """);

        assertThat(report.added()).isEqualTo(2);
        assertThat(report.duplicates()).extracting(SkippedRow::number, SkippedRow::term, SkippedRow::reason)
                .containsExactly(tuple(3L, "hund", BusinessError.WORD_EXISTS),
                        tuple(4L, "Katze", BusinessError.WORD_ARCHIVED),
                        tuple(9L, "Haus", BusinessError.WORD_EXISTS));
        assertThat(report.errors()).extracting(SkippedRow::number, SkippedRow::reason)
                .containsExactly(tuple(5L, BusinessError.WORD_TERM_INVALID),
                        tuple(6L, BusinessError.IMPORT_VALUE_UNKNOWN),
                        tuple(7L, BusinessError.WORD_EXAMPLE_MARK_INVALID),
                        tuple(8L, BusinessError.IMAGE_UNKNOWN));
        assertThat(find(empty, "Hund").item().details().translation()).isEqualTo("köpek");
        assertThat(find(empty, "Guten Tag").item().details().translation()).isEqualTo("iyi günler; merhaba");
    }

    @Test
    void pictureOfACategoryOrOfAnotherWordIsNotImported() {
        ImportReport report = importText("""
                term;translation;image
                Flugzeug;uçak;vocabulary/airplane
                Jet;jet uçağı;vocabulary/airplane
                Essen;yemek;categories/food
                """);

        assertThat(report.added()).isEqualTo(1);
        assertThat(report.errors()).extracting(SkippedRow::term, SkippedRow::reason)
                .containsExactly(tuple("Jet", BusinessError.IMAGE_IN_USE),
                        tuple("Essen", BusinessError.IMAGE_NOT_FOR_WORDS));
    }

    @Test
    void wordComesWithoutThePictureThatStayedOnAnotherComputer() {
        ImportReport report = importText("term;translation;image\nBuch;kitap;own/0a1b2c\n");

        assertThat(report.added()).isEqualTo(1);
        assertThat(report.skipped()).isEmpty();
        assertThat(find(empty, "Buch").item().details().image()).isNull();
    }

    @Test
    void transcriptionAndLevelAreOptionalColumns() {
        ImportReport report = importText("""
                term;translation;pronunciation;ipa;level
                Haus;ev;haus;haʊs;a1
                Buch;kitap;;;
                Baum;ağaç;;;Z9
                """);

        assertThat(report.added()).isEqualTo(2);
        assertThat(find(empty, "Haus").item().details().pronunciation()).isEqualTo(new Pronunciation("haus", "haʊs"));
        assertThat(find(empty, "Haus").item().details().level()).isEqualTo(CefrLevel.A1);
        assertThat(find(empty, "Buch").item().details().level()).isNull();
        assertThat(report.errors()).extracting(SkippedRow::reason).containsExactly(BusinessError.IMPORT_VALUE_UNKNOWN);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "\uFEFFterm;translation\nHaus;ev\n",
            "translation,TERM\nev,Haus\n",
            "term\ttranslation\tunknown column\nHaus\tev\tx\n",
            "term,translation\r\n\"Haus\",\"ev\""})
    void commonTableFormatsAreUnderstood(String text) {
        assertThat(importText(text).added()).isEqualTo(1);

        LearningItem house = find(empty, "Haus").item();
        assertThat(house.details().translation()).isEqualTo("ev");
        assertThat(house.review().isNew()).isTrue();
    }

    @Test
    void textWithSeparatorsAndLineBreaksSurvives() {
        ItemDetails difficult = new ItemDetails("a;b \"c\"", "x, y; z", Pronunciation.NONE, null, Example.NONE,
                "birinci satır\nikinci satır", null, null, true);
        vocabulary.create(demo.id(), ItemDraft.word(null, difficult));
        Path file = folder.resolve("zor.csv");

        transfer.exportTo(file, demo.id());
        transfer.importFrom(file, empty);

        assertThat(find(empty, "a;b \"c\"").item().details()).isEqualTo(difficult);
    }

    @Test
    void excelDoesNotCalculateWords() throws IOException {
        vocabulary.create(empty, ItemDraft.word(null, ItemDetails.of("=1+1", "-lar")));
        Path file = folder.resolve("formula.csv");

        transfer.exportTo(file, empty);
        transfer.importFrom(file, demo.id());

        assertThat(file).content().contains("'=1+1;'-lar;");
        assertThat(find(demo.id(), "=1+1").item().details().translation()).isEqualTo("-lar");
    }

    @Test
    void unusableFilesAreRefused() throws IOException {
        Path turkish = Files.writeString(folder.resolve("eski.csv"), "term;translation\nçay;şeker", Charset.forName("windows-1254"));
        Path big = Files.write(folder.resolve("big.csv"), new byte[2 * 1024 * 1024 + 1]);

        assertRule(BusinessError.IMPORT_NOT_UTF8, () -> transfer.importFrom(turkish, empty));
        assertRule(BusinessError.IMPORT_FILE_TOO_BIG, () -> transfer.importFrom(big, empty));
        assertRule(BusinessError.IMPORT_FILE_TOO_BIG,
                () -> importText("term;translation\n" + "a;b\n".repeat(5001)));
        assertRule(BusinessError.IMPORT_COLUMNS_MISSING, () -> importText("kelime;çeviri\nHaus;ev"));
        assertRule(BusinessError.IMPORT_COLUMNS_MISSING, () -> importText(""));
        assertRule(BusinessError.IMPORT_FILE_UNREADABLE, () -> importText("term;translation\n\"Haus;ev"));
        assertRule(BusinessError.IMPORT_FILE_UNREADABLE,
                () -> transfer.importFrom(folder.resolve("missing.csv"), empty));
        assertRule(BusinessError.FILE_NOT_WRITABLE, () -> transfer.exportTo(folder, demo.id()));
        assertThat(vocabulary.search(empty, VocabularyFilter.ALL).total()).isZero();
    }

    @Test
    void archivedTrackReceivesNoWords() {
        tracks.archive(empty);

        assertRule(BusinessError.TRACK_ARCHIVED, () -> importText("term;translation\nHaus;ev"));
    }

    private ImportReport importText(String text) {
        try {
            return transfer.importFrom(Files.writeString(folder.resolve("import.csv"), text), empty);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private VocabularyEntry find(long track, String term) {
        List<VocabularyEntry> found = vocabulary.search(track,
                VocabularyFilter.ALL.withText(term).withSort(VocabularyFilter.Sort.ALPHABET)).items();
        return found.stream().filter(entry -> entry.item().details().term().equals(term)).findFirst().orElseThrow();
    }
}
