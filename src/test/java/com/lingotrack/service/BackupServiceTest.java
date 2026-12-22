package com.lingotrack.service;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.DatabaseTest;
import com.lingotrack.DemoWords;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.repository.DatabaseFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

class BackupServiceTest extends DatabaseTest {

    @Autowired
    private BackupService backups;

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private VocabularyService vocabulary;

    @Autowired
    private DatabaseFile database;

    /** A folder with spaces and letters that are not English, as on a real computer. */
    private Path folder;
    private LearningTrack track;

    @BeforeEach
    void prepare(@TempDir Path temporary) throws IOException {
        folder = Files.createDirectory(temporary.resolve("Yedek klasörü ış"));
        track = onboarding.startDemo(new ProfileDetails("Deniz", "tr", Theme.DARK));
    }

    @Test
    void everythingReturnsFromABackup() {
        Path backup = folder.resolve(backups.suggestName());
        backups.saveTo(backup);
        addOneWord();
        jdbc.sql("DELETE FROM review_progress").update();

        backups.restoreFrom(backup);

        assertThat(backup).hasFileName("lingotrack-2026-12-19-130000.db");
        assertThat(count("vocabulary_items")).isEqualTo(DemoWords.ALL);
        assertThat(count("review_progress")).isEqualTo(DemoWords.ALL);
        addOneWord();
    }

    /** SQLite keeps its own tables in the same file. They say nothing about our data. */
    @Test
    void backupWithoutTheStatisticsOfSqliteIsAccepted() {
        Path backup = folder.resolve("yedek.db");
        backups.saveTo(backup);
        jdbc.sql("ANALYZE").update();

        backups.restoreFrom(backup);

        assertThat(count("vocabulary_items")).isEqualTo(DemoWords.ALL);
    }

    @Test
    void dataBeforeTheRestoreIsKeptInItsOwnFile() {
        Path backup = folder.resolve("yedek.db");
        backups.saveTo(backup);
        addOneWord();

        Path before = backups.restoreFrom(backup);

        assertThat(before).hasParent(database.folder().resolve("backups"));
        backups.restoreFrom(before);
        assertThat(count("vocabulary_items")).isEqualTo(DemoWords.ALL + 1);
    }

    @Test
    void newBackupReplacesAnOldOneCompletely() throws IOException {
        Path backup = Files.writeString(folder.resolve("yedek.db"), "something else");

        backups.saveTo(backup);

        assertThat(backups.restoreFrom(backup)).exists();
        assertThat(folder).isDirectoryNotContaining("glob:**.tmp");
    }

    @Test
    void restoreStillChecksReferences() {
        Path backup = folder.resolve("yedek.db");
        backups.saveTo(backup);
        backups.restoreFrom(backup);

        assertThat(jdbc.sql("PRAGMA foreign_keys").query(Integer.class).single()).isEqualTo(1);
    }

    @Test
    void foreignDamagedAndNewerFilesAreRefused() throws Exception {
        Path text = Files.writeString(folder.resolve("text.db"), "this is not a database, only a long enough text");
        Path foreign = folder.resolve("foreign.db");
        execute(foreign, "CREATE TABLE notes (id INTEGER)");
        Path newer = folder.resolve("newer.db");
        backups.saveTo(newer);
        execute(newer, "PRAGMA user_version = 999");
        Path withoutProfile = folder.resolve("without-profile.db");
        backups.saveTo(withoutProfile);
        execute(withoutProfile, "DELETE FROM app_profile");
        Path damaged = folder.resolve("damaged.db");
        backups.saveTo(damaged);
        byte[] bytes = Files.readAllBytes(damaged);
        Files.write(damaged, Arrays.copyOf(bytes, bytes.length / 2));

        assertRule(BusinessError.BACKUP_INVALID, () -> backups.restoreFrom(text));
        assertRule(BusinessError.BACKUP_INVALID, () -> backups.restoreFrom(foreign));
        assertRule(BusinessError.BACKUP_TOO_NEW, () -> backups.restoreFrom(newer));
        assertRule(BusinessError.BACKUP_INVALID, () -> backups.restoreFrom(withoutProfile));
        assertRule(BusinessError.BACKUP_INVALID, () -> backups.restoreFrom(damaged));
        assertRule(BusinessError.BACKUP_INVALID, () -> backups.restoreFrom(folder.resolve("missing.db")));
        assertThat(count("vocabulary_items")).isEqualTo(DemoWords.ALL);
    }

    /** The version number alone proves nothing: such a file used to replace the data and then broke in the migration. */
    @ParameterizedTest
    @ValueSource(ints = {3, 5})
    void fileWithOtherTablesLeavesTheDataUntouched(int version) throws SQLException {
        Path other = folder.resolve("other.db");
        execute(other, "CREATE TABLE app_profile (id INTEGER)");
        execute(other, "INSERT INTO app_profile VALUES (1)");
        execute(other, "PRAGMA user_version = " + version);
        addOneWord();

        assertRule(BusinessError.BACKUP_INVALID, () -> backups.restoreFrom(other));

        assertThat(count("vocabulary_items")).isEqualTo(DemoWords.ALL + 1);
        assertThat(jdbc.sql("PRAGMA foreign_keys").query(Integer.class).single()).isEqualTo(1);
    }

    @Test
    void databaseIsNotOverwrittenByItsOwnBackup() {
        Path itself = database.folder().resolve(jdbc.sql("SELECT file FROM pragma_database_list WHERE name = 'main'")
                .query(String.class).single());

        assertRule(BusinessError.FILE_NOT_WRITABLE, () -> backups.saveTo(itself));
        assertRule(BusinessError.BACKUP_INVALID, () -> backups.restoreFrom(itself));
    }

    private void addOneWord() {
        vocabulary.create(track.id(), ItemDraft.word(null, ItemDetails.of("новое слово", "yeni kelime")));
    }

    private static void execute(Path file, String sql) throws SQLException {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file);
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
