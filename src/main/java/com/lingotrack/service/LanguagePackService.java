package com.lingotrack.service;

import com.lingotrack.domain.Category;
import com.lingotrack.domain.CategoryColor;
import com.lingotrack.domain.CategoryDetails;
import com.lingotrack.domain.CefrLevel;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.ItemType;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.PartOfSpeech;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.domain.Variants;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.repository.CategoryRepository;
import com.lingotrack.repository.VocabularyRepository;
import java.time.Clock;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ready-made collections of the visual dictionary: one file for each language, every word with its own picture.
 * A collection becomes ordinary words of a track, so reviews, quizzes and statistics work with it at once.
 */
@Service
public class LanguagePackService {

    static final String TOPICS = "/packs/topics.tsv";

    /** A word of any of these languages is translated into the two others. */
    private static final List<String> LANGUAGES = List.of("tr", "ru", "en");
    /** Languages in which a collection is explained when the user's own one does not fit. */
    private static final List<String> EXPLAINING_LANGUAGES = List.of("en", "ru");

    private final VocabularyRepository vocabulary;
    private final CategoryRepository categories;
    private final LearningTrackService tracks;
    private final ProfileService profiles;
    private final ImageCatalog images;
    private final Clock clock;

    LanguagePackService(VocabularyRepository vocabulary, CategoryRepository categories, LearningTrackService tracks,
                        ProfileService profiles, ImageCatalog images, Clock clock) {
        this.vocabulary = vocabulary;
        this.categories = categories;
        this.tracks = tracks;
        this.profiles = profiles;
        this.images = images;
        this.clock = clock;
    }

    static String fileOf(String language) {
        return "/packs/" + language + ".tsv";
    }

    /** Codes of the languages that have a collection. */
    public List<String> languages() {
        return LANGUAGES;
    }

    public boolean isAvailableFor(LanguagePair pair) {
        return LANGUAGES.contains(pair.source()) && LANGUAGES.contains(pair.target());
    }

    /** The track in which this language is learned, the active one first. */
    public Optional<LearningTrack> findTrack(String language) {
        return tracks.findAll().stream()
                .filter(track -> !track.isArchived() && track.details().languages().target().equals(language))
                .max(Comparator.comparing(LearningTrack::active));
    }

    /** A new active track with the whole collection of this language. */
    @Transactional
    public LearningTrack startTrack(String language) {
        Stream<String> own = profiles.find().map(profile -> profile.details().nativeLanguage()).stream();
        String source = Stream.concat(own, EXPLAINING_LANGUAGES.stream())
                .filter(candidate -> !candidate.equals(language) && LANGUAGES.contains(candidate))
                .findFirst()
                .orElseThrow();
        LanguagePair pair = new LanguagePair(source, language);
        LearningTrack track = tracks.create(new TrackDetails(tracks.suggestName(pair), "", pair, TrackGoals.DEFAULT));
        addTo(track.id());
        return track;
    }

    /** How many words of the collection the track does not have. */
    public int countMissing(long trackId) {
        LanguagePair pair = tracks.get(trackId).details().languages();
        if (!isAvailableFor(pair)) {
            return 0;
        }
        return (int) TsvFile.read(fileOf(pair.target())).stream()
                .filter(row -> vocabulary.findByTerm(trackId, row.get("term"), pair).isEmpty())
                .count();
    }

    /**
     * Adds the missing words, so a second call changes nothing. Words the user already has keep their contents and
     * progress, only empty fields are filled in.
     */
    @Transactional
    public PackReport addTo(long trackId) {
        LanguagePair pair = tracks.requireEditable(trackId).details().languages();
        if (!isAvailableFor(pair)) {
            throw new BusinessRuleException(BusinessError.READY_WORDS_UNAVAILABLE);
        }
        Map<String, Long> topics = new HashMap<>();
        Set<ImageKey> taken = vocabulary.findImages(trackId);
        int added = 0;
        int completed = 0;
        for (Map<String, String> row : TsvFile.read(fileOf(pair.target()))) {
            Optional<LearningItem> saved = vocabulary.findByTerm(trackId, row.get("term"), pair);
            if (saved.isEmpty()) {
                Long topic = topics.computeIfAbsent(row.get("topic"), name -> findOrCreateTopic(trackId, name).id());
                vocabulary.insert(toDraft(row, pair, topic, taken).toNewItem(trackId, clock.instant()), pair);
                added++;
            } else if (complete(saved.get(), toDraft(row, pair, null, taken).details(), pair)) {
                completed++;
            }
        }
        return new PackReport(added, completed);
    }

    /** One spelling can have two meanings: "ay" is the moon, but also "oh". The picture would then be wrong. */
    private boolean complete(LearningItem saved, ItemDetails ready, LanguagePair pair) {
        if (!Variants.haveCommonWord(saved.details().translation(), ready.translation(), pair.sourceLocale())) {
            return false;
        }
        ItemDetails filled = saved.details().withEmptyFieldsFrom(ready);
        if (filled.equals(saved.details())) {
            return false;
        }
        vocabulary.update(saved.withDetails(filled, clock.instant()), pair);
        return true;
    }

    private Category findOrCreateTopic(long trackId, String name) {
        Map<String, String> topic = TsvFile.read(TOPICS).stream()
                .filter(row -> row.get("image").equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No topic " + name + " in " + TOPICS));
        return categories.findByTrack(trackId).stream()
                .filter(category -> isTopic(category, topic))
                .findFirst()
                .orElseGet(() -> createTopic(trackId, topic));
    }

    /** The user may have renamed the category or chosen another language for the menus since the last time. */
    private static boolean isTopic(Category category, Map<String, String> topic) {
        return pictureOfTopic(topic).equals(category.details().image())
                || LANGUAGES.stream().anyMatch(code -> topic.get(code).equalsIgnoreCase(category.details().name()));
    }

    /** The name is written in the language of the menus. */
    private Category createTopic(long trackId, Map<String, String> topic) {
        String language = profiles.find()
                .map(profile -> profile.details().interfaceLanguage())
                .orElse(InterfaceLanguage.TR)
                .name().toLowerCase(Locale.ROOT);
        return categories.insert(trackId, new CategoryDetails(topic.get(language),
                CategoryColor.valueOf(topic.get("color")), existing(pictureOfTopic(topic))), clock.instant());
    }

    private static ImageKey pictureOfTopic(Map<String, String> topic) {
        return new ImageKey("categories/" + topic.get("image"));
    }

    /** @param taken pictures the user has already given to words, they stay there */
    private ItemDraft toDraft(Map<String, String> row, LanguagePair pair, Long topicId, Set<ImageKey> taken) {
        String source = pair.source();
        ImageKey image = existing(new ImageKey(ImageKey.VOCABULARY + "/" + pair.target() + "/" + row.get("image")));
        ItemDetails details = new ItemDetails(
                row.get("term"),
                row.get("translation_" + source),
                new Pronunciation(row.get("pronunciation"), row.get("ipa")),
                CefrLevel.valueOf(row.get("level")),
                new Example(row.get("example"), row.get("example_" + source)),
                row.get("note_" + source),
                topicId,
                taken.contains(image) ? null : image,
                false);
        String partOfSpeech = row.get("part_of_speech");
        return new ItemDraft(ItemType.valueOf(row.get("type")),
                partOfSpeech.isEmpty() ? null : PartOfSpeech.valueOf(partOfSpeech), details);
    }

    /** A picture that is missing or damaged is not written into the database. */
    private ImageKey existing(ImageKey key) {
        return images.find(key).map(ImageAsset::key).orElse(null);
    }
}
