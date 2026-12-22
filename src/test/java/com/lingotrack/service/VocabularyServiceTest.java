package com.lingotrack.service;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lingotrack.DatabaseTest;
import com.lingotrack.domain.Category;
import com.lingotrack.domain.CategoryColor;
import com.lingotrack.domain.CategoryDetails;
import com.lingotrack.domain.CefrLevel;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.ItemType;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.LearningStatus;
import com.lingotrack.domain.Page;
import com.lingotrack.domain.PartOfSpeech;
import com.lingotrack.domain.PhraseCard;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.ReviewState;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.domain.VocabularyFilter.Sort;
import com.lingotrack.domain.WordCard;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.NotFoundException;
import com.lingotrack.repository.VocabularyRepository;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;

class VocabularyServiceTest extends DatabaseTest {

    private static final ImageKey PICTURE = new ImageKey("vocabulary/airplane");
    private static final VocabularyFilter ALPHABETICAL = VocabularyFilter.ALL.withSort(Sort.ALPHABET);

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private LearningTrackService tracks;

    @Autowired
    private CategoryService categories;

    @Autowired
    private VocabularyService vocabulary;

    @Autowired
    private VocabularyRepository repository;

    private long turkish;
    private long english;

    @BeforeEach
    void createTwoTracks() {
        turkish = onboarding.start(new ProfileDetails("Test", "ru", Theme.LIGHT),
                new TrackDetails("Türkçe", "", new LanguagePair("ru", "tr"), TrackGoals.DEFAULT), false).id();
        english = tracks.create(
                new TrackDetails("İngilizce", "", new LanguagePair("ru", "en"), TrackGoals.DEFAULT)).id();
    }

    @AfterEach
    void removeTrigger() {
        jdbc.sql("DROP TRIGGER IF EXISTS refuse_progress").update();
    }

    // ---------- saving

    @Test
    void everyFieldOfAWordSurvivesSavingAndLoading() {
        Category travel = categories.create(turkish, new CategoryDetails("Seyahat", CategoryColor.MINT, null));
        ItemDetails details = new ItemDetails("uçak", "самолёт", new Pronunciation("u-ÇAK", "uˈtʃak"), CefrLevel.A1,
                new Example("[Uçak] kalktı.", "Самолёт взлетел."),
                "ç → c", travel.id(), PICTURE, true);

        LearningItem created = vocabulary.create(turkish, ItemDraft.word(PartOfSpeech.NOUN, details));

        VocabularyEntry loaded = vocabulary.get(created.id());
        assertThat(loaded.category()).isEqualTo(travel);
        assertThat(loaded.item().details()).isEqualTo(details);
        assertThat(loaded.item().metadata()).isEqualTo(created.metadata());
        assertThat(loaded.item().review()).isEqualTo(ReviewState.fresh(NOW));
        assertThat(loaded.item()).isInstanceOfSatisfying(WordCard.class,
                word -> assertThat(word.partOfSpeech()).isEqualTo(PartOfSpeech.NOUN));
    }

    @Test
    void phraseIsLoadedAsAPhrase() {
        long id = vocabulary.create(turkish, ItemDraft.phrase(ItemDetails.of("Nasılsın?", "Как дела?"))).id();

        assertThat(vocabulary.get(id).item()).isInstanceOf(PhraseCard.class);
    }

    /** A word without a review state would disappear from every list. */
    @Test
    void wordIsNotSavedWithoutItsReviewState() {
        jdbc.sql("""
                CREATE TRIGGER refuse_progress BEFORE INSERT ON review_progress
                BEGIN SELECT RAISE(ABORT, 'test'); END
                """).update();

        assertThatThrownBy(() -> add(turkish, "ev", "дом")).isInstanceOf(DataAccessException.class);

        assertThat(count("vocabulary_items")).isZero();
    }

    @Test
    void duplicateIsFoundByTheRulesOfTheLearnedLanguage() {
        add(turkish, "ısparta", "город");

        assertRule(BusinessError.WORD_EXISTS, () -> add(turkish, " ISPARTA ", "город"));
        add(turkish, "isparta", "другое слово");
        add(english, "ısparta", "тот же текст в другом треке");
        assertThat(count("vocabulary_items")).isEqualTo(3);
    }

    @Test
    void duplicateFromTheArchiveIsOfferedForRestoring() {
        vocabulary.archive(add(turkish, "ev", "дом"));

        assertRule(BusinessError.WORD_ARCHIVED, () -> add(turkish, "Ev", "дом"));
    }

    @Test
    void categoryMustBelongToTheSameTrack() {
        long foreign = categories.create(english, new CategoryDetails("Home", CategoryColor.BLUE, null)).id();

        assertRule(BusinessError.CATEGORY_OF_ANOTHER_TRACK, () -> vocabulary.create(turkish, inCategory("ev", foreign)));
        assertRule(BusinessError.CATEGORY_OF_ANOTHER_TRACK, () -> vocabulary.create(turkish, inCategory("ev", 999)));
        assertThat(count("vocabulary_items")).isZero();
    }

    @Test
    void pictureOutsideTheLibraryIsRejected() {
        ItemDetails details = new ItemDetails(
                "ev", "дом", Pronunciation.NONE, null, Example.NONE, "", null, new ImageKey("vocabulary/no-such"), false);

        assertRule(BusinessError.IMAGE_UNKNOWN, () -> vocabulary.create(turkish, ItemDraft.word(null, details)));
    }

    /** Two words with one picture could not be told apart in a visual exercise. */
    @Test
    void pictureBelongsToOneWordOfTheTrack() {
        long plane = vocabulary.create(turkish, withPicture("uçak")).id();
        long ticket = add(turkish, "bilet", "билет");

        assertRule(BusinessError.IMAGE_IN_USE, () -> vocabulary.create(turkish, withPicture("jet")));
        assertRule(BusinessError.IMAGE_IN_USE, () -> vocabulary.update(ticket, withPicture("bilet")));
        vocabulary.archive(plane);
        assertRule(BusinessError.IMAGE_IN_USE, () -> vocabulary.update(ticket, withPicture("bilet")));

        vocabulary.create(english, withPicture("airplane"));
        vocabulary.delete(plane);
        assertThat(vocabulary.update(ticket, withPicture("bilet")).details().image()).isEqualTo(PICTURE);
    }

    /** An older version allowed shared pictures. Such a word can still be edited without losing anything. */
    @Test
    void sharedPictureOfAnOldDatabaseDoesNotBlockEditing() {
        long first = vocabulary.create(turkish, withPicture("uçak")).id();
        long second = add(turkish, "jet", "самолёт");
        jdbc.sql("UPDATE vocabulary_items SET image_key = 'vocabulary/airplane' WHERE id = ?").param(second).update();

        assertThat(vocabulary.update(first, withPicture("uçaklar")).details().term()).isEqualTo("uçaklar");
    }

    // ---------- changing

    @Test
    void editingChangesTheContentsAndKeepsTheProgress() {
        long id = add(turkish, "kitap", "книга");
        ReviewState progress = new ReviewState(4, NOW.plusSeconds(60), NOW, null);
        repository.updateReview(id, progress);

        vocabulary.update(id, ItemDraft.phrase(ItemDetails.of("kitap okumak", "читать книгу")));

        LearningItem edited = vocabulary.get(id).item();
        assertThat(edited).isInstanceOf(PhraseCard.class);
        assertThat(edited.details().term()).isEqualTo("kitap okumak");
        assertThat(edited.review()).isEqualTo(progress);
        assertThat(found("okumak")).containsExactly("kitap okumak");
    }

    @Test
    void wordMayChangeItsLetterCaseButNotBecomeAnotherWord() {
        long id = add(turkish, "ankara", "Анкара");
        add(turkish, "izmir", "Измир");

        vocabulary.update(id, ItemDraft.word(null, ItemDetails.of("Ankara", "Анкара")));

        assertThat(vocabulary.get(id).item().details().term()).isEqualTo("Ankara");
        assertRule(BusinessError.WORD_EXISTS,
                () -> vocabulary.update(id, ItemDraft.word(null, ItemDetails.of("İzmir", "Измир"))));
    }

    @Test
    void favoriteCanBeSwitched() {
        long id = add(turkish, "ev", "дом");

        vocabulary.setFavorite(id, true);
        assertThat(vocabulary.get(id).item().details().favorite()).isTrue();

        vocabulary.setFavorite(id, false);
        assertThat(vocabulary.get(id).item().details().favorite()).isFalse();
    }

    @Test
    void archivedWordComesBackWithItsProgress() {
        long id = add(turkish, "ev", "дом");
        ReviewState mastered = new ReviewState(5, NOW.plusSeconds(60), NOW, NOW);
        repository.updateReview(id, mastered);

        vocabulary.archive(id);
        assertThat(vocabulary.get(id).item().status()).isEqualTo(LearningStatus.ARCHIVED);

        vocabulary.restore(id);
        assertThat(vocabulary.get(id).item().status()).isEqualTo(LearningStatus.MASTERED);
        assertThat(vocabulary.get(id).item().review()).isEqualTo(mastered);
    }

    @Test
    void deletingRemovesTheWordWithItsProgress() {
        long id = add(turkish, "ev", "дом");

        vocabulary.delete(id);

        assertThatThrownBy(() -> vocabulary.get(id)).isInstanceOf(NotFoundException.class);
        assertThat(count("review_progress")).isZero();
    }

    @Test
    void wordsOfAnArchivedTrackCanOnlyBeRead() {
        long id = add(turkish, "ev", "дом");
        tracks.archive(turkish);

        assertThat(found("")).containsExactly("ev");
        assertRule(BusinessError.TRACK_ARCHIVED, () -> add(turkish, "kapı", "дверь"));
        assertRule(BusinessError.TRACK_ARCHIVED,
                () -> vocabulary.update(id, ItemDraft.word(null, ItemDetails.of("ev", "дома"))));
        assertRule(BusinessError.TRACK_ARCHIVED, () -> vocabulary.setFavorite(id, true));
        assertRule(BusinessError.TRACK_ARCHIVED, () -> vocabulary.archive(id));
        assertRule(BusinessError.TRACK_ARCHIVED, () -> vocabulary.delete(id));
    }

    // ---------- picture

    @Test
    void wordDoesNotTakeThePictureOfItsCategory() {
        long withPicture = categories.create(
                turkish, new CategoryDetails("Seyahat", CategoryColor.MINT, PICTURE)).id();

        VocabularyEntry ticket = vocabulary.get(vocabulary.create(turkish, inCategory("bilet", withPicture)).id());

        assertThat(ticket.category().details().image()).isEqualTo(PICTURE);
        assertThat(ticket.item().details().image()).isNull();
    }

    // ---------- searching

    @Test
    void searchTreatsTwoRussianLettersAsOne() {
        add(turkish, "uçak", "самолёт");
        add(turkish, "kar", "снег");

        assertThat(terms(VocabularyFilter.ALL.withText("САМОЛЕТ"))).containsExactly("uçak");
        assertThat(terms(VocabularyFilter.ALL.withText("самолёт"))).containsExactly("uçak");
        assertThat(terms(VocabularyFilter.ALL.withText("снёг"))).containsExactly("kar");
    }

    @Test
    void searchLooksInTermsAndTranslationsOfThisTrackOnly() {
        add(turkish, "IŞIK", "свет");
        add(turkish, "kitap", "книга");
        add(turkish, "kitaplık", "Книжный шкаф");
        add(english, "kit", "набор");

        assertThat(found("ışık")).containsExactly("IŞIK");
        assertThat(found("KİTAP")).containsExactlyInAnyOrder("kitap", "kitaplık");
        assertThat(found("книж")).containsExactly("kitaplık");
        assertThat(found("yok")).isEmpty();
    }

    @Test
    void specialCharactersAreSearchedAsPlainText() {
        add(turkish, "yüzde 50%", "50 процентов");
        add(turkish, "kitap", "книга");

        assertThat(found("%")).containsExactly("yüzde 50%");
        assertThat(found("_")).isEmpty();
        assertThat(found("' OR 1=1 --")).isEmpty();
    }

    @Test
    void filtersCanBeCombined() {
        long category = categories.create(turkish, new CategoryDetails("Ev", CategoryColor.BLUE, null)).id();
        long door = vocabulary.create(turkish, inCategory("kapı", category)).id();
        long window = vocabulary.create(turkish, inCategory("pencere", category)).id();
        long road = add(turkish, "yol", "дорога");
        vocabulary.setFavorite(door, true);
        vocabulary.setFavorite(road, true);
        repository.updateReview(window, new ReviewState(2, NOW, NOW, null));

        assertThat(terms(VocabularyFilter.ALL.withCategory(category).withFavoritesOnly(true))).containsExactly("kapı");
        assertThat(terms(VocabularyFilter.ALL.withCategory(category).withStatus(LearningStatus.LEARNING)))
                .containsExactly("pencere");
        assertThat(terms(VocabularyFilter.ALL.withStatus(LearningStatus.NEW).withSort(Sort.ALPHABET)))
                .containsExactly("kapı", "yol");
    }

    @Test
    void dictionaryIsFilteredByKindLevelAndPicture() {
        studied("ev", PartOfSpeech.NOUN, CefrLevel.A1, PICTURE);
        studied("koşmak", PartOfSpeech.VERB, CefrLevel.A1, null);
        studied("gitmek", PartOfSpeech.VERB, CefrLevel.B1, new ImageKey("vocabulary/student"));
        vocabulary.create(turkish, ItemDraft.phrase(ItemDetails.of("Nasılsın?", "Как дела?")));

        assertThat(terms(ALPHABETICAL.withKind(ItemType.WORD, PartOfSpeech.VERB))).containsExactly("gitmek", "koşmak");
        assertThat(terms(ALPHABETICAL.withKind(ItemType.PHRASE, null))).containsExactly("Nasılsın?");
        assertThat(terms(ALPHABETICAL.withLevel(CefrLevel.A1))).containsExactly("ev", "koşmak");
        assertThat(terms(ALPHABETICAL.withPicturesOnly(true))).containsExactly("ev", "gitmek");
        assertThat(terms(ALPHABETICAL.withPicturesOnly(true).withLevel(CefrLevel.B1))).containsExactly("gitmek");
    }

    @Test
    void archivedWordsAppearOnlyWhenAskedFor() {
        add(turkish, "ev", "дом");
        vocabulary.archive(add(turkish, "kapı", "дверь"));

        assertThat(found("")).containsExactly("ev");
        assertThat(terms(VocabularyFilter.ALL.withStatus(LearningStatus.ARCHIVED)))
                .containsExactly("kapı");
    }

    @Test
    void sortingWorksInEveryMode() {
        long stone = add(turkish, "taş", "камень");
        add(turkish, "çay", "чай");
        long mountain = add(turkish, "dağ", "гора");
        add(turkish, "cam", "стекло");
        repository.updateReview(stone, new ReviewState(2, NOW.plusSeconds(200), NOW, null));
        repository.updateReview(mountain, new ReviewState(1, NOW.plusSeconds(100), NOW, null));

        assertThat(sorted(Sort.NEWEST)).containsExactly("cam", "dağ", "çay", "taş");
        assertThat(sorted(Sort.ALPHABET)).containsExactly("cam", "çay", "dağ", "taş");
        assertThat(sorted(Sort.NEXT_REVIEW)).containsExactly("dağ", "taş", "çay", "cam");
    }

    @Test
    void longListIsDividedIntoPages() {
        IntStream.rangeClosed(1, 23).forEach(i -> add(turkish, "kelime %02d".formatted(i), "слово"));

        Page<VocabularyEntry> second =
                vocabulary.search(turkish, VocabularyFilter.ALL.withSort(Sort.ALPHABET).withPage(2));

        assertThat(second.items()).extracting(entry -> entry.item().details().term())
                .containsExactly("kelime 21", "kelime 22", "kelime 23");
        assertThat(second.total()).isEqualTo(23);
        assertThat(second.count()).isEqualTo(2);
    }

    /** The only word of the last page was archived, or the next track has fewer words. */
    @Test
    void pageThatDoesNotExistAnyMoreBecomesTheLastOne() {
        IntStream.rangeClosed(1, 21).forEach(i -> add(turkish, "kelime %02d".formatted(i), "слово"));

        Page<VocabularyEntry> page = vocabulary.search(turkish, ALPHABETICAL.withPage(5));

        assertThat(page.number()).isEqualTo(2);
        assertThat(page.items()).extracting(entry -> entry.item().details().term()).containsExactly("kelime 21");
        assertThat(vocabulary.search(turkish, ALPHABETICAL.withText("yok").withPage(5)).items()).isEmpty();
    }

    private static ItemDraft withPicture(String term) {
        return ItemDraft.word(null, new ItemDetails(term, "самолёт", Pronunciation.NONE, null, Example.NONE, "", null,
                PICTURE, false));
    }

    private long add(long track, String term, String translation) {
        return vocabulary.create(track, ItemDraft.word(null, ItemDetails.of(term, translation))).id();
    }

    private void studied(String term, PartOfSpeech partOfSpeech, CefrLevel level, ImageKey image) {
        vocabulary.create(turkish, ItemDraft.word(partOfSpeech, new ItemDetails(
                term, "x", Pronunciation.NONE, level, Example.NONE, "", null, image, false)));
    }

    private static ItemDraft inCategory(String term, long category) {
        return ItemDraft.word(null,
                new ItemDetails(term, "x", Pronunciation.NONE, null, Example.NONE, "", category, null, false));
    }

    private List<String> found(String text) {
        return terms(VocabularyFilter.ALL.withText(text));
    }

    private List<String> sorted(Sort sort) {
        return terms(VocabularyFilter.ALL.withSort(sort));
    }

    private List<String> terms(VocabularyFilter filter) {
        return vocabulary.search(turkish, filter).items().stream()
                .map(entry -> entry.item().details().term())
                .toList();
    }
}
