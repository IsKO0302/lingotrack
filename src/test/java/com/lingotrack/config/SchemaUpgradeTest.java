package com.lingotrack.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.simple.JdbcClient;

/** A database that somebody already uses is opened by a newer program: V5 rebuilds two tables full of data. */
class SchemaUpgradeTest {

    private static final String ALL = "classpath:db/migration/V*.sql";
    private static final int BEFORE_THE_DICTIONARY = 4;
    private static final int LATEST_VERSION = 8;
    private static final String WORDS = """
            SELECT id, track_id, category_id, item_type, term, term_normalized, translation, translation_normalized,
                   pronunciation, part_of_speech, example_sentence, example_translation, notes, image_key,
                   is_favorite, created_at, updated_at, archived_at
            FROM vocabulary_items ORDER BY id
            """;
    private static final String ANSWERS = "SELECT * FROM session_answers ORDER BY id";

    @TempDir
    private Path folder;

    private DataSource dataSource;
    private JdbcClient jdbc;

    @BeforeEach
    void createAnOldDatabaseWithHistory() throws IOException {
        dataSource = new LingoSqliteDataSource(folder.resolve("old.db"));
        jdbc = JdbcClient.create(dataSource);
        for (Resource script : new PathMatchingResourcePatternResolver().getResources(ALL)) {
            String name = script.getFilename();
            if (name.charAt(1) - '0' <= BEFORE_THE_DICTIONARY) {
                Files.copy(script.getInputStream(), folder.resolve(name));
            }
        }
        new SchemaMigrator(dataSource, folder.toUri() + "V*.sql").migrate();
        run("INSERT INTO app_profile (id, display_name, native_language_code, created_at) VALUES (1, 'Test', 'ru', 't')");
        run("""
            INSERT INTO learning_tracks (id, profile_id, source_language_code, target_language_code, name, is_active, created_at)
            VALUES (1, 1, 'ru', 'tr', 'Türkçe', 1, 't')
            """);
        run("INSERT INTO categories (id, track_id, name, name_normalized, created_at) VALUES (3, 1, 'Ev', 'ev', 't')");
        run("""
            INSERT INTO vocabulary_items (id, track_id, category_id, item_type, term, term_normalized, translation,
                                          translation_normalized, pronunciation, part_of_speech, example_sentence,
                                          example_translation, notes, image_key, is_favorite, created_at, updated_at,
                                          archived_at)
            VALUES (7, 1, 3, 'WORD', 'Kitap', 'kitap', 'книга', 'книга', 'ki-TAP', 'NOUN', '[Kitap] masada.',
                    'Книга на столе.', 'not', 'vocabulary/book', 1, 't1', 't2', NULL),
                   (9, 1, NULL, 'PHRASE', 'Nasılsın?', 'nasılsın?', 'Как дела?', 'как дела?', NULL, NULL, NULL,
                    NULL, NULL, NULL, 0, 't3', 't4', 't5'),
                   (40, 1, NULL, 'WORD', 'silinen', 'silinen', 'x', 'x', NULL, NULL, NULL, NULL, NULL, NULL, 0,
                    't', 't', NULL)
            """);
        run("""
            INSERT INTO review_progress (vocabulary_item_id, box, due_at, introduced_at, mastered_at)
            VALUES (7, 4, '2026-12-25', '2026-12-01', NULL), (9, 1, 't', NULL, NULL)
            """);
        run("DELETE FROM vocabulary_items WHERE id = 40");
        run("INSERT INTO study_sessions (id, track_id, session_type, started_at) VALUES (5, 1, 'QUIZ', 't')");
        run("""
            INSERT INTO session_answers (id, session_id, vocabulary_item_id, position, question_type, direction, prompt,
                                         prompt_detail, expected_answer, options_json, given_answer, is_correct, rating,
                                         box_before, box_after, duration_seconds, answered_at, answered_on)
            VALUES (11, 5, 7, 1, 'MULTIPLE_CHOICE', 'TARGET_TO_NATIVE', 'Kitap', '', 'книга', '["книга","дом"]',
                    'книга', 1, 'GOOD', 3, 4, 6, 't', '2026-12-19'),
                   (12, 5, NULL, 2, 'TRUE_FALSE', 'TARGET_TO_NATIVE', 'silinen', 'x', 'true', NULL,
                    NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL)
            """);
    }

    @Test
    void everyWordAnswerAndProgressSurvives() {
        List<Map<String, Object>> words = rows(WORDS);
        List<Map<String, Object>> answers = rows(ANSWERS);
        List<Map<String, Object>> progress = rows("SELECT * FROM review_progress ORDER BY vocabulary_item_id");

        new SchemaMigrator(dataSource, ALL).migrate();

        assertThat(rows(WORDS)).hasSize(2).isEqualTo(words);
        assertThat(rows(ANSWERS)).hasSize(2).isEqualTo(answers);
        assertThat(rows("SELECT * FROM review_progress ORDER BY vocabulary_item_id")).hasSize(2).isEqualTo(progress);
    }

    /** Earlier versions allowed the picture of a category for a word. The category itself keeps it. */
    @Test
    void pictureOfACategoryIsTakenFromWordsOnly() {
        run("UPDATE categories SET image_key = 'categories/home'");
        run("UPDATE vocabulary_items SET image_key = 'categories/home' WHERE id = 9");

        new SchemaMigrator(dataSource, ALL).migrate();

        assertThat(number("SELECT COUNT(*) FROM vocabulary_items WHERE image_key IS NOT NULL")).isEqualTo(1);
        assertThat(number("SELECT COUNT(*) FROM vocabulary_items WHERE image_key = 'vocabulary/book'")).isEqualTo(1);
        assertThat(number("SELECT COUNT(*) FROM categories WHERE image_key = 'categories/home'")).isEqualTo(1);
    }

    @Test
    void newColumnsAreEmptyForOldWords() {
        new SchemaMigrator(dataSource, ALL).migrate();

        assertThat(number("SELECT COUNT(*) FROM vocabulary_overview WHERE ipa IS NULL AND cefr_level IS NULL"))
                .isEqualTo(2);
        assertThat(jdbc.sql("SELECT status || ' ' || category_name FROM vocabulary_overview WHERE id = 7")
                .query(String.class).single()).isEqualTo("LEARNING Ev");
    }

    /** The old tables also remembered the highest number: the number of a deleted word is never given again. */
    @Test
    void numberOfADeletedWordIsNotUsedAgain() {
        new SchemaMigrator(dataSource, ALL).migrate();

        run("""
            INSERT INTO vocabulary_items (track_id, item_type, term, term_normalized, translation,
                                          translation_normalized, created_at, updated_at)
            VALUES (1, 'WORD', 'yeni', 'yeni', 'новый', 'новый', 't', 't')
            """);

        assertThat(number("SELECT MAX(id) FROM vocabulary_items")).isEqualTo(41);
    }

    /** The rebuilt tables must still refer to each other by their real names. */
    @Test
    void deletionStillReachesTheConnectedRows() {
        new SchemaMigrator(dataSource, ALL).migrate();

        run("DELETE FROM vocabulary_items WHERE id = 7");
        run("DELETE FROM study_sessions WHERE id = 5");

        assertThat(number("SELECT COUNT(*) FROM review_progress WHERE vocabulary_item_id = 7")).isZero();
        assertThat(number("SELECT COUNT(*) FROM session_answers")).isZero();
        assertThat(number("SELECT COUNT(*) FROM sqlite_master WHERE sql LIKE '%items\\_new%' ESCAPE '\\'")).isZero();
        assertThat(number("SELECT COUNT(*) FROM sqlite_master WHERE sql LIKE '%answers\\_new%' ESCAPE '\\'")).isZero();
        assertThat(number("SELECT COUNT(*) FROM sqlite_master WHERE type = 'index' AND name LIKE 'ix\\_%' ESCAPE '\\'"
                + " AND name NOT LIKE 'ix\\_grammar%' ESCAPE '\\'"))
                .as("indexes are created again").isEqualTo(5);
    }

    /** The checks of SQLite itself after the upgrade, and a second start that finds nothing left to do. */
    @Test
    void upgradedDatabasePassesTheChecksOfSqliteAndASecondStartChangesNothing() {
        new SchemaMigrator(dataSource, ALL).migrate();
        List<Map<String, Object>> words = rows(WORDS);

        new SchemaMigrator(dataSource, ALL).migrate();

        assertThat(jdbc.sql("PRAGMA quick_check").query(String.class).single()).isEqualTo("ok");
        assertThat(rows("PRAGMA foreign_key_check")).isEmpty();
        assertThat(number("PRAGMA user_version")).isEqualTo(LATEST_VERSION);
        assertThat(rows(WORDS)).isEqualTo(words);
        assertThat(number("SELECT COUNT(*) FROM app_profile")).isEqualTo(1);
        assertThat(number("SELECT COUNT(*) FROM grammar_lesson_progress")).as("V8 adds empty grammar tables").isZero();
    }

    private List<Map<String, Object>> rows(String sql) {
        return jdbc.sql(sql).query().listOfRows();
    }

    private int number(String sql) {
        return jdbc.sql(sql).query(Integer.class).single();
    }

    private void run(String sql) {
        jdbc.sql(sql).update();
    }
}
