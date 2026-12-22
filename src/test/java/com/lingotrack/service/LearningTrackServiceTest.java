package com.lingotrack.service;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lingotrack.DatabaseTest;
import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.NotFoundException;
import com.lingotrack.ui.Texts;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

class LearningTrackServiceTest extends DatabaseTest {

    private static final LanguagePair RU_TR = new LanguagePair("ru", "tr");
    private static final LanguagePair TR_EN = new LanguagePair("tr", "en");

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private LearningTrackService tracks;

    private LearningTrack turkish;

    @BeforeEach
    void completeFirstStart() {
        turkish = onboarding.start(new ProfileDetails("Test", "ru", Theme.LIGHT), details("Türkçe", RU_TR), false);
    }

    @AfterEach
    void removeTrigger() {
        jdbc.sql("DROP TRIGGER IF EXISTS refuse_track").update();
    }

    // ---------- names

    /** The interface recognizes these names to show them in another language. */
    @Test
    void suggestedNameIsShownInTheLanguageOfTheMenusForEveryLanguage() {
        Texts texts = new Texts();
        texts.switchTo(InterfaceLanguage.EN);
        List<String> codes = jdbc.sql("SELECT code FROM languages").query(String.class).list();

        assertThat(codes).hasSizeGreaterThan(5);
        codes.stream().filter(code -> !code.equals("tr")).forEach(code -> {
            LanguagePair pair = new LanguagePair("tr", code);
            assertThat(texts.trackName(details(tracks.suggestName(pair), pair))).isEqualTo(texts.pair(pair));
        });
        assertThat(texts.trackName(details("Benim dilim", TR_EN))).isEqualTo("Benim dilim");
    }

    // ---------- creating

    @Test
    void createdTrackIsSavedWithAllItsFieldsAndBecomesActive() {
        LearningTrack created = tracks.create(new TrackDetails(
                "İş İngilizcesi", "Toplantılar için", TR_EN, new TrackGoals(20, 5)));

        assertThat(tracks.get(created.id())).isEqualTo(created);
        assertThat(created.details().name()).isEqualTo("İş İngilizcesi");
        assertThat(created.details().description()).isEqualTo("Toplantılar için");
        assertThat(created.details().goals()).isEqualTo(new TrackGoals(20, 5));
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(tracks.findActive()).contains(created);
        assertThat(tracks.get(turkish.id()).active()).isFalse();
    }

    @Test
    void oppositeDirectionIsAnotherPair() {
        assertThat(tracks.create(details("Tersi", new LanguagePair("tr", "ru"))).id()).isNotEqualTo(turkish.id());
    }

    @Test
    void samePairCannotBeCreatedTwice() {
        assertRule(BusinessError.TRACK_PAIR_EXISTS, () -> tracks.create(details("Yine", RU_TR)));
        assertThat(tracks.findAll()).hasSize(1);
    }

    @Test
    void pairFromTheArchiveIsOfferedForRestoring() {
        tracks.create(details("İngilizce", TR_EN));
        tracks.archive(turkish.id());

        assertRule(BusinessError.TRACK_PAIR_ARCHIVED, () -> tracks.create(details("Yine", RU_TR)));
    }

    @Test
    void unsupportedLanguageIsRejectedAndTheActiveTrackStays() {
        assertRule(BusinessError.LANGUAGE_UNKNOWN,
                () -> tracks.create(details("Bilinmeyen", new LanguagePair("ru", "zz"))));
        assertThat(tracks.findActive()).contains(turkish);
    }

    @Test
    void suggestsANameFromTheLanguages() {
        assertThat(tracks.suggestName(RU_TR)).isEqualTo("Rusça → Türkçe");
    }

    @Test
    void activeTrackStaysWhenANewOneCannotBeSaved() {
        jdbc.sql("""
                CREATE TRIGGER refuse_track BEFORE INSERT ON learning_tracks
                BEGIN SELECT RAISE(ABORT, 'test'); END
                """).update();

        assertThatThrownBy(() -> tracks.create(details("İngilizce", TR_EN))).isInstanceOf(DataAccessException.class);

        assertThat(tracks.findActive()).contains(turkish);
    }

    // ---------- editing

    @Test
    void nameDescriptionAndGoalsCanAlwaysBeEdited() {
        addWord(turkish.id(), "kitap");
        TrackDetails changed = new TrackDetails("Üniversite", "Yeni açıklama", RU_TR, new TrackGoals(30, 0));

        tracks.update(turkish.id(), changed);

        LearningTrack saved = tracks.get(turkish.id());
        assertThat(saved.details()).isEqualTo(changed);
        assertThat(saved.active()).isTrue();
        assertThat(saved.createdAt()).isEqualTo(turkish.createdAt());
    }

    @Test
    void languagesOfAnEmptyTrackCanBeChanged() {
        tracks.update(turkish.id(), details("Almanca", new LanguagePair("ru", "de")));

        assertThat(tracks.get(turkish.id()).details().languages()).isEqualTo(new LanguagePair("ru", "de"));
    }

    @Test
    void languagesAreLockedByWordsEvenArchivedOnes() {
        addWord(turkish.id(), "kitap");
        jdbc.sql("UPDATE vocabulary_items SET archived_at = 't'").update();

        assertRule(BusinessError.TRACK_LANGUAGES_LOCKED,
                () -> tracks.update(turkish.id(), details("Almanca", new LanguagePair("ru", "de"))));
        assertThat(tracks.get(turkish.id())).isEqualTo(turkish);
    }

    @Test
    void languagesAreLockedByHistory() {
        addHistory(turkish.id());

        assertRule(BusinessError.TRACK_LANGUAGES_LOCKED,
                () -> tracks.update(turkish.id(), details("Almanca", new LanguagePair("ru", "de"))));
    }

    @Test
    void languagesCannotBeChangedToATakenPair() {
        LearningTrack english = tracks.create(details("İngilizce", TR_EN));

        assertRule(BusinessError.TRACK_PAIR_EXISTS, () -> tracks.update(english.id(), details("Kopya", RU_TR)));
        tracks.archive(turkish.id());
        assertRule(BusinessError.TRACK_PAIR_ARCHIVED, () -> tracks.update(english.id(), details("Kopya", RU_TR)));
    }

    @Test
    void languagesCannotBeChangedToAnUnsupportedOne() {
        assertRule(BusinessError.LANGUAGE_UNKNOWN,
                () -> tracks.update(turkish.id(), details("Bilinmeyen", new LanguagePair("ru", "zz"))));
    }

    @Test
    void archivedTrackCannotBeEdited() {
        tracks.create(details("İngilizce", TR_EN));
        tracks.archive(turkish.id());

        assertRule(BusinessError.TRACK_ARCHIVED, () -> tracks.update(turkish.id(), details("Yeni ad", RU_TR)));
    }

    // ---------- switching, archiving, restoring

    @Test
    void switchingKeepsExactlyOneActiveTrack() {
        LearningTrack english = tracks.create(details("İngilizce", TR_EN));

        tracks.activate(turkish.id());
        tracks.activate(turkish.id());

        assertThat(tracks.findActive()).map(LearningTrack::id).contains(turkish.id());
        assertThat(tracks.get(english.id()).active()).isFalse();
    }

    @Test
    void archivedTrackCannotBeActivatedAndTheActiveOneStays() {
        LearningTrack english = tracks.create(details("İngilizce", TR_EN));
        tracks.archive(turkish.id());

        assertRule(BusinessError.TRACK_ARCHIVED, () -> tracks.activate(turkish.id()));
        assertThat(tracks.findActive()).map(LearningTrack::id).contains(english.id());
    }

    @Test
    void archivingTheActiveTrackActivatesAnotherAndKeepsWordsAndHistory() {
        LearningTrack english = tracks.create(details("İngilizce", TR_EN));
        addWord(english.id(), "book");
        addSession(english.id());

        LearningTrack archived = tracks.archive(english.id());

        assertThat(tracks.get(english.id())).isEqualTo(archived);
        assertThat(archived.archivedAt()).isEqualTo(NOW);
        assertThat(tracks.findActive()).map(LearningTrack::id).contains(turkish.id());
        assertThat(count("vocabulary_items")).isEqualTo(1);
        assertThat(count("study_sessions")).isEqualTo(1);
    }

    @Test
    void theOldestRemainingTrackTakesOver() {
        tracks.create(details("İngilizce", TR_EN));
        LearningTrack german = tracks.create(details("Almanca", new LanguagePair("ru", "de")));

        tracks.archive(german.id());

        assertThat(tracks.findActive()).map(LearningTrack::id).contains(turkish.id());
    }

    @Test
    void theLastTrackCannotBeArchivedOrDeleted() {
        assertRule(BusinessError.TRACK_LAST_ONE, () -> tracks.archive(turkish.id()));
        assertRule(BusinessError.TRACK_LAST_ONE, () -> tracks.delete(turkish.id()));
        assertThat(tracks.findActive()).contains(turkish);
    }

    @Test
    void archivedTrackDoesNotCountAsARemainingOne() {
        LearningTrack english = tracks.create(details("İngilizce", TR_EN));
        tracks.archive(turkish.id());

        assertRule(BusinessError.TRACK_LAST_ONE, () -> tracks.archive(english.id()));
    }

    @Test
    void restoredTrackReturnsWithoutBecomingActive() {
        LearningTrack english = tracks.create(details("İngilizce", TR_EN));
        tracks.archive(turkish.id());

        tracks.restore(turkish.id());

        assertThat(tracks.get(turkish.id()).isArchived()).isFalse();
        assertThat(tracks.findActive()).map(LearningTrack::id).contains(english.id());
    }

    // ---------- deleting

    @Test
    void emptyTrackCanBeDeletedAndAnotherBecomesActive() {
        LearningTrack english = tracks.create(details("İngilizce", TR_EN));
        assertThat(tracks.isEmpty(english.id())).isTrue();

        tracks.delete(english.id());

        assertThat(tracks.findAll()).extracting(LearningTrack::id).containsExactly(turkish.id());
        assertThat(tracks.findActive()).map(LearningTrack::id).contains(turkish.id());
    }

    @Test
    void trackWithWordsOrHistoryCannotBeDeleted() {
        LearningTrack english = tracks.create(details("İngilizce", TR_EN));
        addWord(english.id(), "book");
        addHistory(turkish.id());

        assertRule(BusinessError.TRACK_NOT_EMPTY, () -> tracks.delete(english.id()));
        assertRule(BusinessError.TRACK_NOT_EMPTY, () -> tracks.delete(turkish.id()));
        assertThat(tracks.findAll()).hasSize(2);
    }

    /** Started by accident and left at once: there is nothing to keep. */
    @Test
    void sessionWithoutAnswersIsNotHistory() {
        LearningTrack english = tracks.create(details("İngilizce", TR_EN));
        addSession(english.id());

        tracks.delete(english.id());

        assertThat(tracks.findAll()).extracting(LearningTrack::id).containsExactly(turkish.id());
        assertThat(count("study_sessions")).isZero();
    }

    @Test
    void missingTrackIsReported() {
        assertThatThrownBy(() -> tracks.get(999)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> tracks.delete(999)).isInstanceOf(NotFoundException.class);
    }

    private static TrackDetails details(String name, LanguagePair languages) {
        return new TrackDetails(name, "", languages, TrackGoals.DEFAULT);
    }
}
