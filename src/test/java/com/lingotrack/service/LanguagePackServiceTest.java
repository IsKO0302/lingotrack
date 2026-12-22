package com.lingotrack.service;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.DatabaseTest;
import com.lingotrack.DemoWords;
import com.lingotrack.domain.CategoryColor;
import com.lingotrack.domain.CategoryDetails;
import com.lingotrack.domain.CefrLevel;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.PartOfSpeech;
import com.lingotrack.domain.PhraseCard;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.repository.VocabularyRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

/** Collections of ready-made words inside the tracks of a user. LanguagePackFilesTest checks the files themselves. */
class LanguagePackServiceTest extends DatabaseTest {

    private static final LanguagePair RU_TR = new LanguagePair("ru", "tr");

    @Autowired
    private OnboardingService onboarding;
    @Autowired
    private LanguagePackService packs;
    @Autowired
    private VocabularyService vocabulary;
    @Autowired
    private VocabularyRepository repository;
    @Autowired
    private LearningTrackService tracks;
    @Autowired
    private ProfileService profiles;
    @Autowired
    private CategoryService categories;

    // ---------- a new track

    @ParameterizedTest
    @CsvSource({"ru, tr", "ru, en", "tr, ru", "tr, en", "en, tr", "en, ru"})
    void firstStartCanFillTheTrackForEveryPair(String source, String target) {
        long track = startWithWords(new LanguagePair(source, target));

        int words = TsvFile.read(LanguagePackService.fileOf(target)).size();
        assertThat(words).isGreaterThanOrEqualTo(120);
        assertThat(count("vocabulary_items")).isEqualTo(words);
        assertThat(count("review_progress")).isEqualTo(words);
        assertThat(count("categories")).isEqualTo(DemoWords.TOPICS);
        assertThat(packs.countMissing(track)).isZero();
        assertThat(repository.findAllActive(track)).allSatisfy(item -> {
            assertThat(item.details().categoryId()).isNotNull();
            assertThat(item.details().level()).isNotNull();
            assertThat(item.details().pronunciation().ipa()).isNotEmpty();
            assertThat(item.details().example().translation()).isNotEmpty().doesNotContain("[", "]");
        });
    }

    @Test
    void wordHasEverythingTheDictionaryShows() {
        long track = startWithWords(RU_TR);

        VocabularyEntry plane = find(track, "uçak");
        ItemDetails details = plane.item().details();
        assertThat(details.translation()).isEqualTo("самолёт");
        assertThat(details.pronunciation()).isEqualTo(new Pronunciation("u-ÇAK", "uˈtʃak"));
        assertThat(details.level()).isEqualTo(CefrLevel.A1);
        assertThat(details.example().markedForm()).isEqualTo("Uçak");
        assertThat(details.example().translation()).isEqualTo("Самолёт вылетает в пять часов.");
        assertThat(details.image()).isEqualTo(new ImageKey("vocabulary/tr/ucak"));
        assertThat(plane.category().details().name()).isEqualTo("Ulaşım");
        assertThat(plane.category().details().image()).isEqualTo(new ImageKey("categories/transport"));
        assertThat(find(track, "Merhaba!").item()).isInstanceOf(PhraseCard.class);
        assertThat(find(track, "simit").item().details().notes()).startsWith("Продают на улице");
    }

    /** The user gave the picture to another word first. Two words must not share it, and the user is right. */
    @Test
    void pictureAlreadyTakenByAWordOfTheUserStaysThere() {
        long track = emptyTrack(RU_TR);
        vocabulary.create(track, ItemDraft.word(null, new ItemDetails("roman", "роман", Pronunciation.NONE, null,
                Example.NONE, "", null, new ImageKey("vocabulary/tr/kitap"), false)));

        packs.addTo(track);

        assertThat(find(track, "kitap").item().details().image()).isNull();
        assertThat(find(track, "roman").item().details().image()).isEqualTo(new ImageKey("vocabulary/tr/kitap"));
    }

    /** Each language has its own words and its own pictures of them. */
    @Test
    void sameThingHasItsOwnPictureInEveryLanguage() {
        onboarding.startDemo(new ProfileDetails("Deniz", "tr", Theme.LIGHT));

        assertThat(pictureOf("tr", "uçak")).isEqualTo("vocabulary/tr/ucak");
        assertThat(pictureOf("ru", "самолёт")).isEqualTo("vocabulary/ru/samolyot");
        assertThat(pictureOf("en", "helicopter")).isEqualTo("vocabulary/en/helicopter");
    }

    @ParameterizedTest
    @CsvSource({
            "ru, tr, doktor, доктор",
            "ru, tr, toplantı, собрание",
            "en, tr, uçak, plane",
            "en, tr, ev, home",
            "ru, en, house, дом",
            "tr, ru, врач, hekim"})
    void commonSynonymIsARightAnswer(String source, String target, String term, String answer) {
        LanguagePair pair = new LanguagePair(source, target);
        LearningItem item = find(startWithWords(pair), term).item();

        assertThat(item.accepts(answer, item.details().translation(), pair.sourceLocale())).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"TR, Hava Durumu", "EN, Weather", "RU, Погода"})
    void topicsAreNamedInTheLanguageOfTheMenus(InterfaceLanguage menus, String name) {
        long track = onboarding.start(new ProfileDetails("Test", "ru", Theme.LIGHT, menus),
                new TrackDetails("Demo", "", RU_TR, TrackGoals.DEFAULT), true).id();

        assertThat(categories.findByTrack(track)).extracting(category -> category.details().name()).contains(name);
    }

    @Test
    void nothingIsSavedWhenThereIsNoCollectionForThePair() {
        assertThat(packs.isAvailableFor(RU_TR)).isTrue();
        assertThat(packs.isAvailableFor(new LanguagePair("ru", "de"))).isFalse();
        assertThat(packs.isAvailableFor(new LanguagePair("de", "ru"))).isFalse();

        assertRule(BusinessError.READY_WORDS_UNAVAILABLE, () -> startWithWords(new LanguagePair("ru", "de")));

        assertThat(count("app_profile")).isZero();
        assertThat(count("learning_tracks")).isZero();
    }

    @Test
    void demoHasATrackWithItsOwnWordsForEveryLanguage() {
        LearningTrack active = onboarding.startDemo(new ProfileDetails("Deniz", "tr", Theme.LIGHT));

        assertThat(tracks.findAll()).extracting(track -> track.details().languages())
                .containsExactlyInAnyOrder(new LanguagePair("tr", "ru"), new LanguagePair("tr", "en"), RU_TR);
        assertThat(active.details().languages()).isEqualTo(new LanguagePair("tr", "ru"));
        assertThat(repository.findAllActive(track("tr"))).hasSize(DemoWords.TURKISH);
        assertThat(repository.findAllActive(track("ru"))).hasSize(DemoWords.RUSSIAN);
        assertThat(repository.findAllActive(track("en"))).hasSize(DemoWords.ENGLISH);
        assertThat(count("vocabulary_items")).isEqualTo(DemoWords.ALL);
    }

    // ---------- a track that is already used

    @Test
    void secondCallAddsNothing() {
        long track = startWithWords(RU_TR);
        long words = count("vocabulary_items");

        PackReport report = packs.addTo(track);

        assertThat(report).isEqualTo(new PackReport(0, 0));
        assertThat(count("vocabulary_items")).isEqualTo(words);
        assertThat(count("categories")).isEqualTo(DemoWords.TOPICS);
    }

    @Test
    void wordsOfTheUserAreKeptAndOnlyCompleted() {
        long track = emptyTrack(RU_TR);
        long book = vocabulary.create(track, ItemDraft.word(PartOfSpeech.NOUN, new ItemDetails("Kitap", "моя книга",
                Pronunciation.NONE, null, new Example("[Kitabım] yok.", ""), "benim notum", null, null, true))).id();
        long own = vocabulary.create(track, ItemDraft.word(null, ItemDetails.of("kelebekçi", "ловец бабочек"))).id();
        int ready = packs.countMissing(track);

        PackReport report = packs.addTo(track);

        assertThat(report).isEqualTo(new PackReport(ready, 1));
        ItemDetails details = vocabulary.get(book).item().details();
        assertThat(details.term()).isEqualTo("Kitap");
        assertThat(details.translation()).isEqualTo("моя книга");
        assertThat(details.notes()).isEqualTo("benim notum");
        assertThat(details.example()).isEqualTo(new Example("[Kitabım] yok.", ""));
        assertThat(details.favorite()).isTrue();
        assertThat(details.pronunciation()).isEqualTo(new Pronunciation("ki-TAP", "kiˈtap"));
        assertThat(details.level()).isEqualTo(CefrLevel.A1);
        assertThat(details.image()).isEqualTo(new ImageKey("vocabulary/tr/kitap"));
        assertThat(vocabulary.get(own).item().details()).isEqualTo(ItemDetails.of("kelebekçi", "ловец бабочек"));
    }

    /** "Ay" is the moon in the collection, but the user may have learned it as something else. */
    @Test
    void wordWithAnotherMeaningGetsNoForeignPicture() {
        long track = emptyTrack(RU_TR);
        ItemDetails another = ItemDetails.of("ay", "ой");
        long own = vocabulary.create(track, ItemDraft.word(null, another)).id();

        assertThat(packs.addTo(track).completed()).isZero();

        assertThat(vocabulary.get(own).item().details()).isEqualTo(another);
    }

    @Test
    void progressOfAKnownWordIsNotTouched() {
        long track = startWithWords(RU_TR);
        LearningItem word = find(track, "uçak").item();
        vocabulary.update(word.id(), ItemDraft.word(null, ItemDetails.of("uçak", "самолёт")));
        jdbc.sql("UPDATE review_progress SET box = 4, introduced_at = due_at WHERE vocabulary_item_id = :id")
                .param("id", word.id()).update();

        assertThat(packs.addTo(track)).isEqualTo(new PackReport(0, 1));

        assertThat(vocabulary.get(word.id()).item().review().box()).isEqualTo(4);
    }

    @Test
    void existingCategoryIsUsedEvenIfItWasRenamed() {
        long track = emptyTrack(RU_TR);
        long renamed = categories.create(track, new CategoryDetails(
                "Uçaklar ve trenler", CategoryColor.CORAL, new ImageKey("categories/transport"))).id();
        long withoutPicture = categories.create(track, new CategoryDetails("animals", CategoryColor.BLUE, null)).id();

        packs.addTo(track);

        assertThat(count("categories")).isEqualTo(DemoWords.TOPICS);
        assertThat(find(track, "uçak").category().id()).isEqualTo(renamed);
        assertThat(find(track, "kaplumbağa").category().id()).isEqualTo(withoutPicture);
    }

    @Test
    void archivedWordStaysInTheArchive() {
        long track = startWithWords(RU_TR);
        long word = find(track, "uçak").item().id();
        vocabulary.archive(word);

        assertThat(packs.countMissing(track)).isZero();
        assertThat(packs.addTo(track).added()).isZero();

        assertThat(vocabulary.get(word).item().isArchived()).isTrue();
    }

    // ---------- tracks of the dictionary

    @Test
    void languageWithoutATrackCanBeStarted() {
        long turkish = startWithWords(RU_TR);
        assertThat(packs.languages()).containsExactly("tr", "ru", "en");
        assertThat(packs.findTrack("tr")).map(LearningTrack::id).contains(turkish);
        assertThat(packs.findTrack("en")).isEmpty();

        LearningTrack english = packs.startTrack("en");

        assertThat(english.details().languages()).isEqualTo(new LanguagePair("ru", "en"));
        assertThat(english.active()).isTrue();
        assertThat(packs.findTrack("en")).map(LearningTrack::id).contains(english.id());
        assertThat(packs.countMissing(english.id())).isZero();
    }

    /** A native speaker can look at the own language too, it is explained in another one. */
    @ParameterizedTest
    @CsvSource({"tr, tr, en", "en, en, ru", "de, tr, en", "ru, ru, en"})
    void ownLanguageIsExplainedInAnotherOne(String nativeLanguage, String dictionary, String expectedSource) {
        onboarding.start(new ProfileDetails("Test", nativeLanguage, Theme.LIGHT),
                new TrackDetails("Almanca", "", new LanguagePair("it", "de"), TrackGoals.DEFAULT), false);

        assertThat(packs.startTrack(dictionary).details().languages().source()).isEqualTo(expectedSource);
    }

    @Test
    void activeTrackIsPreferredAndArchivedOnesAreIgnored() {
        long first = startWithWords(RU_TR);
        long second = emptyTrack(new LanguagePair("en", "tr"));
        assertThat(packs.findTrack("tr")).map(LearningTrack::id).contains(second);

        tracks.archive(second);

        assertThat(packs.findTrack("tr")).map(LearningTrack::id).contains(first);
    }

    @Test
    void languageWhoseOnlyTrackIsArchivedHasNoTrack() {
        startWithWords(RU_TR);
        long english = emptyTrack(new LanguagePair("ru", "en"));

        tracks.archive(english);

        assertThat(packs.findTrack("en")).isEmpty();
    }

    @Test
    void trackWithoutACollectionMissesNothing() {
        startWithWords(RU_TR);

        assertThat(packs.countMissing(emptyTrack(new LanguagePair("ru", "de")))).isZero();
    }

    private long startWithWords(LanguagePair pair) {
        return onboarding.start(new ProfileDetails("Test", pair.source(), Theme.LIGHT),
                new TrackDetails("Demo", "", pair, TrackGoals.DEFAULT), true).id();
    }

    private long emptyTrack(LanguagePair pair) {
        if (profiles.find().isEmpty()) {
            return onboarding.start(new ProfileDetails("Test", pair.source(), Theme.LIGHT),
                    new TrackDetails("Boş", "", pair, TrackGoals.DEFAULT), false).id();
        }
        return tracks.create(new TrackDetails("Boş", "", pair, TrackGoals.DEFAULT)).id();
    }

    private long track(String language) {
        return packs.findTrack(language).orElseThrow().id();
    }

    private String pictureOf(String language, String term) {
        return find(track(language), term).item().details().image().value();
    }

    private VocabularyEntry find(long track, String term) {
        List<VocabularyEntry> found = vocabulary.search(track, VocabularyFilter.ALL.withText(term)).items();
        return found.stream().filter(entry -> entry.item().details().term().equals(term)).findFirst().orElseThrow();
    }
}
