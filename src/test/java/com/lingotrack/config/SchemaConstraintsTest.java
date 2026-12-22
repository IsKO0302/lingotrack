package com.lingotrack.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lingotrack.DatabaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.support.TransactionTemplate;

/** Rules that the database protects by itself, even if the Java code has a mistake. */
class SchemaConstraintsTest extends DatabaseTest {

    private static final long TURKISH = 1;
    private static final long ENGLISH = 2;

    @Autowired
    private TransactionTemplate transaction;

    @BeforeEach
    void createTwoTracks() {
        run("INSERT INTO app_profile (id, display_name, native_language_code, created_at) VALUES (1, 'Test', 'ru', 't')");
        run("""
            INSERT INTO learning_tracks (id, profile_id, source_language_code, target_language_code, name, is_active, created_at)
            VALUES (1, 1, 'ru', 'tr', 'Türkçe', 1, 't'), (2, 1, 'tr', 'en', 'İngilizce', 0, 't')
            """);
        run("""
            INSERT INTO categories (id, track_id, name, name_normalized, created_at)
            VALUES (1, 1, 'Seyahat', 'seyahat', 't'), (2, 2, 'Travel', 'travel', 't')
            """);
    }

    // ---------- profile and tracks

    @Test
    void onlyOneProfileCanExist() {
        rejected("INSERT INTO app_profile (id, display_name, native_language_code, created_at) VALUES (2, 'B', 'ru', 't')");
    }

    @Test
    void onlyOneTrackCanBeActive() {
        duplicate("UPDATE learning_tracks SET is_active = 1 WHERE id = 2");
    }

    @Test
    void activeTrackCannotBeArchived() {
        rejected("UPDATE learning_tracks SET archived_at = 't' WHERE id = 1");
    }

    @Test
    void languagePairCannotRepeat() {
        duplicate(newTrack("'ru'", "'tr'", "'Again'"));
    }

    @Test
    void languagesOfATrackMustDiffer() {
        rejected(newTrack("'ru'", "'ru'", "'Same'"));
    }

    @Test
    void languageMustBeInTheList() {
        rejected(newTrack("'ru'", "'zz'", "'Unknown'"));
    }

    @Test
    void trackNameIsRequired() {
        rejected(newTrack("'ru'", "'en'", "'  '"));
        rejected(newTrack("'ru'", "'en'", "NULL"));
        rejected(newTrack("'ru'", "'en'", "'" + "a".repeat(61) + "'"));
    }

    @Test
    void trackDescriptionIsLimited() {
        rejected("UPDATE learning_tracks SET description = '" + "a".repeat(301) + "'");
        accepted("UPDATE learning_tracks SET description = '" + "a".repeat(300) + "'");
    }

    @Test
    void numericColumnRejectsText() {
        rejected("UPDATE learning_tracks SET daily_goal = 'abc'");
    }

    // ---------- history is protected from deletion

    @Test
    void trackWithWordsCannotBeDeleted() {
        addWord(TURKISH, "kitap");

        rejected("DELETE FROM learning_tracks WHERE id = 1");
    }

    @Test
    void trackWithSessionsCannotBeDeleted() {
        addSession(TURKISH);

        rejected("DELETE FROM learning_tracks WHERE id = 1");
    }

    @Test
    void emptyTrackIsDeletedWithItsCategories() {
        run("DELETE FROM learning_tracks WHERE id = 1");

        assertThat(text("SELECT group_concat(name) FROM categories")).isEqualTo("Travel");
        assertThat(jdbc.sql("PRAGMA foreign_key_check").query().listOfRows()).isEmpty();
    }

    // ---------- words and categories

    @Test
    void wordCannotRepeatInsideATrack() {
        addWord(TURKISH, "kitap");

        assertThatThrownBy(() -> addWord(TURKISH, "kitap")).isInstanceOf(DuplicateKeyException.class);
        assertThatCode(() -> addWord(ENGLISH, "kitap")).doesNotThrowAnyException();
    }

    @Test
    void wordCannotUseACategoryOfAnotherTrack() {
        addWord(TURKISH, "kitap");

        rejected("UPDATE vocabulary_items SET category_id = 2");
        accepted("UPDATE vocabulary_items SET category_id = 1");
    }

    @Test
    void usedCategoryIsDeletedOnlyAfterDetachingItsWords() {
        addWord(TURKISH, "kitap");
        run("UPDATE vocabulary_items SET category_id = 1");
        rejected("DELETE FROM categories WHERE id = 1");

        transaction.executeWithoutResult(status -> {
            run("UPDATE vocabulary_items SET category_id = NULL WHERE category_id = 1");
            run("DELETE FROM categories WHERE id = 1");
        });

        assertThat(count("vocabulary_items")).isEqualTo(1);
    }

    @Test
    void boxIsFromOneToFive() {
        addWord(TURKISH, "kitap");

        rejected("UPDATE review_progress SET box = 6");
        rejected("UPDATE review_progress SET box = 0");
        accepted("UPDATE review_progress SET box = 5");
    }

    // ---------- illustrations

    @ParameterizedTest
    @ValueSource(strings = {"vocabulary/airplane", "categories/travel", "vocabulary/tea-2"})
    void imageKeyOfABuiltInPictureIsAccepted(String key) {
        addWord(TURKISH, "kitap");

        accepted("UPDATE vocabulary_items SET image_key = '" + key + "'");
        accepted("UPDATE categories SET image_key = '" + key + "'");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "airplane", "/airplane", "vocabulary/", "C:\\photo.png", "C:/photo", "../secret",
            "vocabulary/../secret", "https://site.com/a", "vocabulary/airplane.webp", "Vocabulary/airplane",
            "vocabulary/tr/", "vocabulary//kitap", "vocabulary/tr/-kitap", "a/b/c/d"})
    void pathOrWebAddressIsNotAnImageKey(String key) {
        addWord(TURKISH, "kitap");

        rejected("UPDATE vocabulary_items SET image_key = '" + key + "'");
        rejected("UPDATE categories SET image_key = '" + key + "'");
    }

    /** Every language has its own folder of words. Categories are shared and need only one folder. */
    @Test
    void onlyWordsHavePicturesOfALanguageCollection() {
        addWord(TURKISH, "kitap");

        accepted("UPDATE vocabulary_items SET image_key = 'vocabulary/tr/kitap'");
        rejected("UPDATE categories SET image_key = 'vocabulary/tr/kitap'");
    }

    @Test
    void overviewShowsThePictureOfTheWordAndOfItsCategory() {
        addWord(TURKISH, "uçak");
        run("UPDATE categories SET image_key = 'categories/travel' WHERE id = 1");
        run("UPDATE vocabulary_items SET category_id = 1, image_key = 'vocabulary/airplane'");

        assertThat(text("SELECT image_key || ' ' || category_image_key FROM vocabulary_overview"))
                .isEqualTo("vocabulary/airplane categories/travel");
    }

    // ---------- study information

    @Test
    void levelIsOneOfTheSixEuropeanOnes() {
        addWord(TURKISH, "kitap");

        accepted("UPDATE vocabulary_items SET cefr_level = 'B1', ipa = 'kiˈtap'");
        rejected("UPDATE vocabulary_items SET cefr_level = 'B3'");
        rejected("UPDATE vocabulary_items SET ipa = '" + "a".repeat(501) + "'");
    }

    @ParameterizedTest
    @ValueSource(strings = {"PICTURE_CARD", "PICTURE_TO_WORD", "WORD_TO_PICTURE"})
    void questionsWithPicturesAreKnown(String type) {
        addQuestion(addWord(TURKISH, "kitap"));

        accepted("UPDATE session_answers SET question_type = '" + type + "'");
        rejected("UPDATE session_answers SET question_type = 'PICTURE'");
    }

    // ---------- learning state and answers

    @Test
    void statusIsComputed() {
        long fresh = addWord(TURKISH, "yeni");
        long learning = addWord(TURKISH, "kalem");
        long mastered = addWord(TURKISH, "defter");
        long archived = addWord(TURKISH, "masa");
        run("UPDATE review_progress SET introduced_at = 't' WHERE vocabulary_item_id = " + learning);
        run("UPDATE review_progress SET introduced_at = 't', mastered_at = 't' WHERE vocabulary_item_id = " + mastered);
        run("UPDATE vocabulary_items SET archived_at = 't' WHERE id = " + archived);

        assertThat(statusOf(fresh)).isEqualTo("NEW");
        assertThat(statusOf(learning)).isEqualTo("LEARNING");
        assertThat(statusOf(mastered)).isEqualTo("MASTERED");
        assertThat(statusOf(archived)).isEqualTo("ARCHIVED");
    }

    @Test
    void onlyStudiedWordsWhoseTimeHasComeAreDue() {
        long due = addWord(TURKISH, "kalem");
        long later = addWord(TURKISH, "defter");
        addWord(TURKISH, "yeni");
        run("UPDATE review_progress SET introduced_at = 't' WHERE vocabulary_item_id IN (" + due + "," + later + ")");
        run("UPDATE review_progress SET due_at = '2026-12-20T10:00:00Z' WHERE vocabulary_item_id = " + later);

        assertThat(jdbc.sql("""
                SELECT id FROM vocabulary_overview
                WHERE track_id = 1 AND status IN ('LEARNING', 'MASTERED') AND due_at <= :now ORDER BY due_at
                """).param("now", NOW.toString()).query(Long.class).list()).containsExactly(due);
    }

    @Test
    void answerIsFilledCompletelyOrNotAtAll() {
        addQuestion(addWord(TURKISH, "kitap"));

        rejected("UPDATE session_answers SET answered_at = 't'");
    }

    @Test
    void secondAnswerDoesNotReplaceTheFirst() {
        addQuestion(addWord(TURKISH, "kitap"));

        assertThat(run(answer("книга"))).isEqualTo(1);
        assertThat(run(answer("ручка"))).isZero();
        assertThat(text("SELECT given_answer FROM session_answers")).isEqualTo("книга");
    }

    @Test
    void historySurvivesDeletionOfTheWord() {
        long word = addWord(TURKISH, "kitap");
        addQuestion(word);
        run(answer("книга"));

        run("DELETE FROM vocabulary_items WHERE id = " + word);

        assertThat(text("SELECT prompt || ' ' || given_answer FROM session_answers WHERE vocabulary_item_id IS NULL"))
                .isEqualTo("kitap книга");
        assertThat(count("review_progress")).isZero();
    }

    // ---------- helpers

    private void addQuestion(long wordId) {
        run("""
            INSERT INTO session_answers (session_id, vocabulary_item_id, position, question_type, direction, prompt, expected_answer)
            VALUES (%d, %d, 1, 'TRANSLATION', 'TARGET_TO_NATIVE', 'kitap', 'книга')
            """.formatted(addSession(TURKISH), wordId));
    }

    private static String answer(String text) {
        return """
            UPDATE session_answers SET given_answer = '%s', is_correct = 1, rating = 'GOOD', duration_seconds = 4,
                                       answered_at = 't', answered_on = '2026-12-19'
            WHERE answered_at IS NULL
            """.formatted(text);
    }

    private static String newTrack(String source, String target, String name) {
        return "INSERT INTO learning_tracks (profile_id, source_language_code, target_language_code, name, created_at) "
                + "VALUES (1, " + source + ", " + target + ", " + name + ", 't')";
    }

    private String statusOf(long wordId) {
        return text("SELECT status FROM vocabulary_overview WHERE id = " + wordId);
    }

    private int run(String sql) {
        return jdbc.sql(sql).update();
    }

    private String text(String sql) {
        return jdbc.sql(sql).query(String.class).single();
    }

    private void accepted(String sql) {
        assertThatCode(() -> run(sql)).doesNotThrowAnyException();
    }

    private void rejected(String sql) {
        assertThatThrownBy(() -> run(sql)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private void duplicate(String sql) {
        assertThatThrownBy(() -> run(sql)).isInstanceOf(DuplicateKeyException.class);
    }
}
