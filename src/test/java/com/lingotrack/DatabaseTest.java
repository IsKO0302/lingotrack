package com.lingotrack;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.config.DatabaseProperties;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Base for tests on a real SQLite file. Every test starts with empty user data and the same time. */
@SpringBootTest
@Import(DatabaseTest.TestTime.class)
public abstract class DatabaseTest {

    protected static final Instant NOW = Instant.parse("2026-12-19T10:00:00Z");

    private static final List<String> USER_TABLES = List.of(
            "grammar_answers", "grammar_attempts", "grammar_lesson_progress", "grammar_course_state",
            "earned_achievements", "session_answers", "study_sessions", "review_progress",
            "vocabulary_items", "own_pictures", "categories", "learning_tracks", "app_profile");

    @Autowired
    protected JdbcClient jdbc;

    /** Stands still until a test moves it. */
    @Autowired
    protected MovableClock clock;

    @Autowired
    private DatabaseProperties database;

    @BeforeEach
    void resetTime() {
        clock.setTo(NOW);
    }

    @BeforeEach
    void removeUserData() {
        assertThat(database.file().getParent()).as("tests must never touch real data").endsWithRaw(
                Path.of("target", "test-db"));
        USER_TABLES.forEach(table -> jdbc.sql("DELETE FROM " + table).update());
    }

    protected long addWord(long trackId, String term) {
        long id = jdbc.sql("""
                INSERT INTO vocabulary_items (track_id, item_type, term, term_normalized, translation,
                                              translation_normalized, created_at, updated_at)
                VALUES (:track, 'WORD', :term, :term, 'x', 'x', :now, :now) RETURNING id
                """).param("track", trackId).param("term", term).param("now", NOW.toString())
                .query(Long.class).single();
        jdbc.sql("INSERT INTO review_progress (vocabulary_item_id, due_at) VALUES (:id, :now)")
                .param("id", id).param("now", NOW.toString()).update();
        return id;
    }

    protected long addSession(long trackId) {
        return jdbc.sql("""
                INSERT INTO study_sessions (track_id, session_type, started_at)
                VALUES (:track, 'QUIZ', :now) RETURNING id
                """).param("track", trackId).param("now", NOW.toString()).query(Long.class).single();
    }

    /** A session with an answer about a word that does not exist any more. */
    protected void addHistory(long trackId) {
        jdbc.sql("""
                INSERT INTO session_answers (session_id, position, question_type, direction, prompt, expected_answer,
                                             given_answer, is_correct, rating, duration_seconds, answered_at, answered_on)
                VALUES (:session, 1, 'TRANSLATION', 'TARGET_TO_NATIVE', 'ev', 'дом', 'дом', 1, 'GOOD', 5, :now,
                        '2026-12-19')
                """).param("session", addSession(trackId)).param("now", NOW.toString()).update();
    }

    protected long count(String table) {
        return jdbc.sql("SELECT COUNT(*) FROM " + table).query(Long.class).single();
    }

    @TestConfiguration
    static class TestTime {

        @Bean
        @Primary
        MovableClock movableClock() {
            return new MovableClock(NOW, ZoneId.of("Europe/Istanbul"));
        }
    }
}
