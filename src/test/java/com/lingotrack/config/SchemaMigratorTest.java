package com.lingotrack.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

class SchemaMigratorTest {

    private static final String REAL_MIGRATIONS = "classpath:db/migration/V*.sql";
    private static final String PARENT_WITH_CHILD = """
            CREATE TABLE parent (id INTEGER PRIMARY KEY);
            CREATE TABLE child (parent_id INTEGER REFERENCES parent (id) ON DELETE CASCADE);
            INSERT INTO parent VALUES (1);
            INSERT INTO child VALUES (1);
            """;

    @TempDir
    private Path folder;

    private DataSource dataSource;
    private JdbcClient jdbc;

    @BeforeEach
    void openDatabase() {
        dataSource = new LingoSqliteDataSource(folder.resolve("test.db"));
        jdbc = JdbcClient.create(dataSource);
    }

    @Test
    void createsTheWholeSchemaInANewDatabase() {
        int version = new SchemaMigrator(dataSource, REAL_MIGRATIONS).migrate();

        assertThat(version).isEqualTo(8).isEqualTo(storedVersion());
        assertThat(countObjects("table")).isEqualTo(15);
        assertThat(countObjects("view")).isEqualTo(1);
        assertThat(jdbc.sql("SELECT COUNT(*) FROM languages").query(Integer.class).single()).isEqualTo(8);
    }

    @Test
    void secondStartChangesNothing() {
        new SchemaMigrator(dataSource, REAL_MIGRATIONS).migrate();
        jdbc.sql("INSERT INTO languages VALUES ('xx', 'Deneme', 'Deneme')").update();

        new SchemaMigrator(dataSource, REAL_MIGRATIONS).migrate();

        assertThat(jdbc.sql("SELECT COUNT(*) FROM languages").query(Integer.class).single()).isEqualTo(9);
    }

    @Test
    void runsOnlyTheMissingFiles() throws IOException {
        script("V1__first.sql", "CREATE TABLE first (id INTEGER); INSERT INTO first VALUES (1);");
        migrateFolder();
        script("V2__second.sql", "ALTER TABLE first ADD COLUMN note TEXT;");

        migrateFolder();

        assertThat(storedVersion()).isEqualTo(2);
        assertThat(jdbc.sql("SELECT COUNT(note IS NULL) FROM first").query(Integer.class).single()).isEqualTo(1);
    }

    @Test
    void failedFileIsUndoneCompletely() throws IOException {
        script("V1__first.sql", "CREATE TABLE first (id INTEGER);");
        script("V2__broken.sql", "CREATE TABLE second (id INTEGER); INSERT INTO missing VALUES (1);");

        assertThatThrownBy(this::migrateFolder).hasMessageContaining("V2__broken.sql");

        assertThat(storedVersion()).isEqualTo(1);
        assertThat(countObjects("table")).isEqualTo(1);
    }

    /** SQLite cannot change a CHECK, so a new kind of session means rebuilding the table that answers refer to. */
    @Test
    void rebuildingATableKeepsTheRowsThatReferToIt() throws IOException {
        script("V1__first.sql", PARENT_WITH_CHILD);
        migrateFolder();
        script("V2__rebuild.sql", """
                CREATE TABLE new_parent (id INTEGER PRIMARY KEY, note TEXT);
                INSERT INTO new_parent (id) SELECT id FROM parent;
                DROP TABLE parent;
                ALTER TABLE new_parent RENAME TO parent;
                """);

        migrateFolder();

        assertThat(jdbc.sql("SELECT COUNT(*) FROM child").query(Integer.class).single()).isEqualTo(1);
        assertThat(storedVersion()).isEqualTo(2);
    }

    @Test
    void fileThatLeavesBrokenReferencesIsUndone() throws IOException {
        script("V1__first.sql", PARENT_WITH_CHILD);
        script("V2__broken.sql", "DELETE FROM parent;");

        assertThatThrownBy(this::migrateFolder)
                .hasMessageContaining("V2__broken.sql").hasMessageContaining("child");

        assertThat(storedVersion()).isEqualTo(1);
        assertThat(jdbc.sql("SELECT COUNT(*) FROM parent").query(Integer.class).single()).isEqualTo(1);
    }

    /** The application receives the same connection afterwards. */
    @Test
    void foreignKeysWorkAgainAfterTheUpdate() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            DataSource shared = new SingleConnectionDataSource(connection, true);

            new SchemaMigrator(shared, REAL_MIGRATIONS).migrate();

            assertThat(JdbcClient.create(shared).sql("PRAGMA foreign_keys").query(Integer.class).single())
                    .isEqualTo(1);
        }
    }

    @Test
    void foreignKeysWorkAgainEvenAfterAFailure() throws IOException, SQLException {
        script("V1__broken.sql", "INSERT INTO missing VALUES (1);");
        try (Connection connection = dataSource.getConnection()) {
            DataSource shared = new SingleConnectionDataSource(connection, true);

            assertThatThrownBy(() -> new SchemaMigrator(shared, folder.toUri() + "V*.sql").migrate())
                    .hasMessageContaining("V1__broken.sql");

            assertThat(JdbcClient.create(shared).sql("PRAGMA foreign_keys").query(Integer.class).single())
                    .isEqualTo(1);
        }
    }

    @Test
    void fullDiskIsReportedAsItIs() throws IOException, SQLException {
        script("V1__big.sql", "CREATE TABLE big (data BLOB); INSERT INTO big VALUES (zeroblob(1000000));");
        try (Connection connection = dataSource.getConnection()) {
            DataSource shared = new SingleConnectionDataSource(connection, true);
            JdbcClient.create(shared).sql("PRAGMA max_page_count = 5").query(Integer.class).single();

            assertThatThrownBy(() -> new SchemaMigrator(shared, folder.toUri() + "V*.sql").migrate())
                    .rootCause().hasMessageContaining("SQLITE_FULL");
        }
        assertThat(storedVersion()).isZero();
        assertThat(countObjects("table")).isZero();
    }

    @Test
    void refusesADatabaseFromANewerProgram() throws IOException {
        script("V1__first.sql", "CREATE TABLE first (id INTEGER);");
        jdbc.sql("PRAGMA user_version = 8").update();

        assertThatThrownBy(this::migrateFolder).hasMessageContaining("schema version 8");

        assertThat(countObjects("table")).isZero();
    }

    @Test
    void refusesAGapInTheNumbering() throws IOException {
        script("V1__first.sql", "CREATE TABLE first (id INTEGER);");
        script("V3__third.sql", "CREATE TABLE third (id INTEGER);");

        assertThatThrownBy(this::migrateFolder).hasMessageContaining("V3__third.sql");
    }

    @Test
    void refusesAnEmptyFolder() {
        assertThatThrownBy(this::migrateFolder).hasMessageContaining("No migrations found");
    }

    private void script(String name, String sql) throws IOException {
        Files.writeString(folder.resolve(name), sql);
    }

    private void migrateFolder() {
        new SchemaMigrator(dataSource, folder.toUri() + "V*.sql").migrate();
    }

    private int storedVersion() {
        return jdbc.sql("PRAGMA user_version").query(Integer.class).single();
    }

    private int countObjects(String type) {
        return jdbc.sql("SELECT COUNT(*) FROM sqlite_master WHERE type = :type AND name NOT LIKE 'sqlite_%'")
                .param("type", type).query(Integer.class).single();
    }
}
