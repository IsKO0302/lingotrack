package com.lingotrack.repository;

import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemMetadata;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.Page;
import com.lingotrack.domain.ReviewState;
import com.lingotrack.domain.TextNormalizer;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.domain.WordCard;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.core.simple.JdbcClient.StatementSpec;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class JdbcVocabularyRepository implements VocabularyRepository {

    private static final int PAGE_SIZE = 20;

    /** A missing condition is passed as NULL and switches its line off. */
    private static final String MATCHES = """
            FROM vocabulary_overview
            WHERE track_id = :track
              AND (instr(replace(term_normalized, 'ё', 'е'), :term) > 0
                   OR instr(replace(translation_normalized, 'ё', 'е'), :translation) > 0)
              AND (:category IS NULL OR category_id = :category)
              AND (CASE WHEN :status IS NULL THEN status <> 'ARCHIVED' ELSE status = :status END)
              AND (:favorites = 0 OR is_favorite = 1)
              AND (:type IS NULL OR item_type = :type)
              AND (:partOfSpeech IS NULL OR part_of_speech = :partOfSpeech)
              AND (:level IS NULL OR cefr_level = :level)
              AND (:pictures = 0 OR image_key IS NOT NULL)
            """;

    private final JdbcClient jdbc;

    JdbcVocabularyRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<VocabularyEntry> findById(long id) {
        return jdbc.sql("SELECT * FROM vocabulary_overview WHERE id = :id")
                .param("id", id)
                .query(VocabularyRows::toEntry)
                .optional();
    }

    @Override
    public Optional<LearningItem> findByTerm(long trackId, String term, LanguagePair languages) {
        return jdbc.sql("SELECT * FROM vocabulary_overview WHERE track_id = :track AND term_normalized = :term")
                .param("track", trackId)
                .param("term", TextNormalizer.normalize(term, languages.targetLocale()))
                .query(VocabularyRows::toEntry)
                .optional()
                .map(VocabularyEntry::item);
    }

    @Override
    public List<LearningItem> findAllActive(long trackId) {
        return jdbc.sql("SELECT * FROM vocabulary_overview WHERE track_id = :track AND archived_at IS NULL ORDER BY id")
                .param("track", trackId)
                .query(VocabularyRows::toEntry)
                .list().stream()
                .map(VocabularyEntry::item)
                .toList();
    }

    @Override
    public Set<ImageKey> findImages(long trackId) {
        return jdbc.sql("SELECT image_key FROM vocabulary_items WHERE track_id = :track AND image_key IS NOT NULL")
                .param("track", trackId)
                .query((row, number) -> new ImageKey(row.getString("image_key")))
                .set();
    }

    @Override
    public Page<VocabularyEntry> search(long trackId, VocabularyFilter filter, LanguagePair languages) {
        long total = withFilter(jdbc.sql("SELECT COUNT(*) " + MATCHES), trackId, filter, languages)
                .query(Long.class)
                .single();
        List<VocabularyEntry> items = withFilter(
                jdbc.sql("SELECT * " + MATCHES + orderBy(filter.sort()) + " LIMIT :limit OFFSET :offset"),
                trackId, filter, languages)
                .param("limit", PAGE_SIZE)
                .param("offset", (long) (filter.pageNumber() - 1) * PAGE_SIZE)
                .query(VocabularyRows::toEntry)
                .list();
        return new Page<>(items, filter.pageNumber(), PAGE_SIZE, total);
    }

    @Override
    @Transactional
    public LearningItem insert(LearningItem item, LanguagePair languages) {
        KeyHolder generated = new GeneratedKeyHolder();
        withContents(jdbc.sql("""
                INSERT INTO vocabulary_items (track_id, category_id, item_type, term, term_normalized, translation,
                                              translation_normalized, pronunciation, ipa, part_of_speech, cefr_level,
                                              example_sentence, example_translation, notes, image_key, is_favorite,
                                              created_at, updated_at, archived_at)
                VALUES (:track, :category, :type, :term, :termNormalized, :translation, :translationNormalized,
                        :pronunciation, :ipa, :partOfSpeech, :level, :example, :exampleTranslation, :notes, :image,
                        :favorite, :createdAt, :updatedAt, :archivedAt)
                """), item, languages)
                .param("track", item.metadata().trackId())
                .param("createdAt", item.metadata().createdAt().toString())
                .update(generated);
        LearningItem saved = item.withId(generated.getKey().longValue());
        withReview(jdbc.sql("""
                INSERT INTO review_progress (vocabulary_item_id, box, due_at, introduced_at, mastered_at)
                VALUES (:id, :box, :dueAt, :introducedAt, :masteredAt)
                """), saved.id(), saved.review()).update();
        return saved;
    }

    @Override
    public void update(LearningItem item, LanguagePair languages) {
        withContents(jdbc.sql("""
                UPDATE vocabulary_items
                SET category_id = :category, item_type = :type, term = :term, term_normalized = :termNormalized,
                    translation = :translation, translation_normalized = :translationNormalized,
                    pronunciation = :pronunciation, ipa = :ipa, part_of_speech = :partOfSpeech,
                    cefr_level = :level, example_sentence = :example,
                    example_translation = :exampleTranslation, notes = :notes, image_key = :image,
                    is_favorite = :favorite, updated_at = :updatedAt, archived_at = :archivedAt
                WHERE id = :id
                """), item, languages)
                .param("id", item.id())
                .update();
    }

    @Override
    public void updateReview(long id, ReviewState review) {
        withReview(jdbc.sql("""
                UPDATE review_progress
                SET box = :box, due_at = :dueAt, introduced_at = :introducedAt, mastered_at = :masteredAt
                WHERE vocabulary_item_id = :id
                """), id, review).update();
    }

    @Override
    public void delete(long id) {
        jdbc.sql("DELETE FROM vocabulary_items WHERE id = :id").param("id", id).update();
    }

    private static StatementSpec withFilter(StatementSpec statement, long trackId, VocabularyFilter filter,
                                            LanguagePair languages) {
        return statement
                .param("track", trackId)
                .param("term", searched(filter, languages.targetLocale()))
                .param("translation", searched(filter, languages.sourceLocale()))
                .param("category", filter.categoryId())
                .param("status", nameOrNull(filter.status()))
                .param("favorites", filter.favoritesOnly() ? 1 : 0)
                .param("type", nameOrNull(filter.type()))
                .param("partOfSpeech", nameOrNull(filter.partOfSpeech()))
                .param("level", nameOrNull(filter.level()))
                .param("pictures", filter.picturesOnly() ? 1 : 0);
    }

    private static String searched(VocabularyFilter filter, Locale language) {
        return TextNormalizer.withoutYo(TextNormalizer.normalize(filter.text(), language));
    }

    /** Only these fixed texts can get into the query, never the user's input. */
    private static String orderBy(VocabularyFilter.Sort sort) {
        return switch (sort) {
            case NEWEST -> "ORDER BY created_at DESC, id DESC";
            case ALPHABET -> "ORDER BY term COLLATE LINGO, id";
            case NEXT_REVIEW -> "ORDER BY introduced_at IS NULL, due_at, id";
        };
    }

    private static StatementSpec withContents(StatementSpec statement, LearningItem item, LanguagePair languages) {
        ItemDetails details = item.details();
        ItemMetadata metadata = item.metadata();
        return statement
                .param("category", details.categoryId())
                .param("type", item.type().name())
                .param("term", details.term())
                .param("termNormalized", TextNormalizer.normalize(details.term(), languages.targetLocale()))
                .param("translation", details.translation())
                .param("translationNormalized",
                        TextNormalizer.normalize(details.translation(), languages.sourceLocale()))
                .param("pronunciation", details.pronunciation().reading())
                .param("ipa", details.pronunciation().ipa())
                .param("partOfSpeech", item instanceof WordCard word ? nameOrNull(word.partOfSpeech()) : null)
                .param("level", nameOrNull(details.level()))
                .param("example", details.example().sentence())
                .param("exampleTranslation", details.example().translation())
                .param("notes", details.notes())
                .param("image", details.image() == null ? null : details.image().value())
                .param("favorite", details.favorite() ? 1 : 0)
                .param("updatedAt", metadata.updatedAt().toString())
                .param("archivedAt", textOrNull(metadata.archivedAt()));
    }

    private static StatementSpec withReview(StatementSpec statement, long id, ReviewState review) {
        return statement
                .param("id", id)
                .param("box", review.box())
                .param("dueAt", review.dueAt().toString())
                .param("introducedAt", textOrNull(review.introducedAt()))
                .param("masteredAt", textOrNull(review.masteredAt()));
    }

    private static String nameOrNull(Enum<?> value) {
        return value == null ? null : value.name();
    }

    private static String textOrNull(Instant moment) {
        return moment == null ? null : moment.toString();
    }
}
