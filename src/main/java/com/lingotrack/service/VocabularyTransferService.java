package com.lingotrack.service;

import com.lingotrack.domain.Category;
import com.lingotrack.domain.CategoryColor;
import com.lingotrack.domain.CategoryDetails;
import com.lingotrack.domain.CefrLevel;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.ItemType;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.PartOfSpeech;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.WordCard;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.repository.CategoryRepository;
import com.lingotrack.repository.VocabularyRepository;
import com.lingotrack.service.ImportReport.SkippedRow;
import com.lingotrack.service.VocabularyCsv.Row;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Words in and out of the application as a CSV table that Excel can open. */
@Service
public class VocabularyTransferService {

    private static final long MAX_BYTES = 2 * 1024 * 1024;
    private static final int MAX_ROWS = 5000;
    private static final String YES = "1";

    private final VocabularyRepository vocabulary;
    private final CategoryRepository categories;
    private final LearningTrackService tracks;
    private final ImageCatalog images;
    private final Clock clock;

    VocabularyTransferService(VocabularyRepository vocabulary, CategoryRepository categories,
                              LearningTrackService tracks, ImageCatalog images, Clock clock) {
        this.vocabulary = vocabulary;
        this.categories = categories;
        this.tracks = tracks;
        this.images = images;
        this.clock = clock;
    }

    /** Writes every word that is not in the archive and returns how many there were. */
    @Transactional(readOnly = true)
    public int exportTo(Path file, long trackId) {
        Map<Long, String> categoryNames = categories.findByTrack(tracks.get(trackId).id()).stream()
                .collect(Collectors.toMap(Category::id, category -> category.details().name()));
        List<Map<String, String>> rows = vocabulary.findAllActive(trackId).stream()
                .map(item -> toCells(item, categoryNames))
                .toList();
        try {
            Files.writeString(file, VocabularyCsv.write(rows), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new BusinessRuleException(BusinessError.FILE_NOT_WRITABLE);
        }
        return rows.size();
    }

    /**
     * Adds the words of the file. A wrong row is skipped and reported, the others are still imported.
     * Words that already exist are never changed.
     */
    @Transactional
    public ImportReport importFrom(Path file, long trackId) {
        LearningTrack track = tracks.requireEditable(trackId);
        List<Row> rows = VocabularyCsv.read(readText(file));
        if (rows.size() > MAX_ROWS) {
            throw new BusinessRuleException(BusinessError.IMPORT_FILE_TOO_BIG);
        }
        Map<String, Long> categoryIds = new HashMap<>();
        List<SkippedRow> skipped = new ArrayList<>();
        for (Row row : rows) {
            add(row, track, categoryIds)
                    .map(reason -> new SkippedRow(row.number(), row.get(VocabularyCsv.TERM), reason))
                    .ifPresent(skipped::add);
        }
        return new ImportReport(rows.size() - skipped.size(), skipped);
    }

    /** Returns the reason if the row cannot be added. */
    private Optional<BusinessError> add(Row row, LearningTrack track, Map<String, Long> categoryIds) {
        try {
            ItemDraft withoutCategory = toDraft(row, null);
            String term = withoutCategory.details().term();
            Optional<LearningItem> same = vocabulary.findByTerm(track.id(), term, track.details().languages());
            if (same.isPresent()) {
                return same.map(item -> item.isArchived() ? BusinessError.WORD_ARCHIVED : BusinessError.WORD_EXISTS);
            }
            ImageKey image = withoutCategory.details().image();
            if (image != null && vocabulary.findImages(track.id()).contains(image)) {
                return Optional.of(BusinessError.IMAGE_IN_USE);
            }
            Long category = findOrCreateCategory(row.get(VocabularyCsv.CATEGORY), track.id(), categoryIds);
            vocabulary.insert(toDraft(row, category).toNewItem(track.id(), clock.instant()),
                    track.details().languages());
            return Optional.empty();
        } catch (BusinessRuleException e) {
            return Optional.of(e.error());
        }
    }

    private Long findOrCreateCategory(String name, long trackId, Map<String, Long> known) {
        if (name.isEmpty()) {
            return null;
        }
        return known.computeIfAbsent(name, missing -> categories.findByName(trackId, missing)
                .orElseGet(() -> categories.insert(trackId, new CategoryDetails(missing, nextColor(trackId), null),
                        clock.instant()))
                .id());
    }

    private CategoryColor nextColor(long trackId) {
        CategoryColor[] colors = CategoryColor.values();
        return colors[categories.findByTrack(trackId).size() % colors.length];
    }

    private ItemDraft toDraft(Row row, Long categoryId) {
        ItemType type = valueOf(ItemType.class, row.get(VocabularyCsv.TYPE)).orElse(ItemType.WORD);
        PartOfSpeech partOfSpeech = valueOf(PartOfSpeech.class, row.get(VocabularyCsv.PART_OF_SPEECH)).orElse(null);
        return new ItemDraft(type, type == ItemType.WORD ? partOfSpeech : null, new ItemDetails(
                row.get(VocabularyCsv.TERM),
                row.get(VocabularyCsv.TRANSLATION),
                new Pronunciation(row.get(VocabularyCsv.PRONUNCIATION), row.get(VocabularyCsv.IPA)),
                valueOf(CefrLevel.class, row.get(VocabularyCsv.LEVEL)).orElse(null),
                new Example(row.get(VocabularyCsv.EXAMPLE), row.get(VocabularyCsv.EXAMPLE_TRANSLATION)),
                row.get(VocabularyCsv.NOTES),
                categoryId,
                imageOf(row.get(VocabularyCsv.IMAGE)),
                row.get(VocabularyCsv.FAVORITE).equals(YES)));
    }

    /** The file has only the key. An own picture of another computer stays there, but its word is still welcome. */
    private ImageKey imageOf(String key) {
        if (key.isEmpty()) {
            return null;
        }
        ImageKey image = new ImageKey(key);
        if (image.isOwn() && images.find(image).isEmpty()) {
            return null;
        }
        images.requireKnown(image);
        return image;
    }

    /** An empty cell is allowed, a misspelled one is not. */
    private static <E extends Enum<E>> Optional<E> valueOf(Class<E> type, String text) {
        if (text.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Enum.valueOf(type, text.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException(BusinessError.IMPORT_VALUE_UNKNOWN);
        }
    }

    private static Map<String, String> toCells(LearningItem item, Map<Long, String> categoryNames) {
        ItemDetails details = item.details();
        Map<String, String> cells = new HashMap<>();
        cells.put(VocabularyCsv.TERM, details.term());
        cells.put(VocabularyCsv.TRANSLATION, details.translation());
        cells.put(VocabularyCsv.PRONUNCIATION, details.pronunciation().reading());
        cells.put(VocabularyCsv.IPA, details.pronunciation().ipa());
        cells.put(VocabularyCsv.LEVEL, details.level() == null ? "" : details.level().name());
        cells.put(VocabularyCsv.TYPE, item.type().name());
        if (item instanceof WordCard word && word.partOfSpeech() != null) {
            cells.put(VocabularyCsv.PART_OF_SPEECH, word.partOfSpeech().name());
        }
        cells.put(VocabularyCsv.EXAMPLE, details.example().sentence());
        cells.put(VocabularyCsv.EXAMPLE_TRANSLATION, details.example().translation());
        cells.put(VocabularyCsv.NOTES, details.notes());
        cells.put(VocabularyCsv.CATEGORY, categoryNames.getOrDefault(details.categoryId(), ""));
        cells.put(VocabularyCsv.IMAGE, details.image() == null ? "" : details.image().value());
        cells.put(VocabularyCsv.FAVORITE, details.favorite() ? YES : "");
        return cells;
    }

    private static String readText(Path file) {
        try {
            if (Files.size(file) > MAX_BYTES) {
                throw new BusinessRuleException(BusinessError.IMPORT_FILE_TOO_BIG);
            }
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (CharacterCodingException e) {
            throw new BusinessRuleException(BusinessError.IMPORT_NOT_UTF8);
        } catch (IOException e) {
            throw new BusinessRuleException(BusinessError.IMPORT_FILE_UNREADABLE);
        }
    }
}
