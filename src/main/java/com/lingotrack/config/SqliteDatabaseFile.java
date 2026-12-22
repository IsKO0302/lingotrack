package com.lingotrack.config;

import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.repository.DatabaseFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteConnection;
import org.sqlite.SQLiteDataSource;
import org.sqlite.core.Codes;

/** Uses the backup function of SQLite: simply copying the file could catch it in the middle of a change. */
class SqliteDatabaseFile implements DatabaseFile {

    private static final Logger log = LoggerFactory.getLogger(SqliteDatabaseFile.class);
    private static final String MAIN = "main";
    private static final String COLUMNS = """
            SELECT objects.name || '.' || columns.name
            FROM sqlite_master AS objects, pragma_table_info(objects.name) AS columns
            WHERE objects.type IN ('table', 'view') AND substr(objects.name, 1, 7) <> 'sqlite_'
            """;

    private final DataSource dataSource;
    private final SchemaMigrator migrator;
    private final Path file;

    SqliteDatabaseFile(DataSource dataSource, SchemaMigrator migrator, Path file) {
        this.dataSource = dataSource;
        this.migrator = migrator;
        this.file = file;
    }

    @Override
    public Path folder() {
        return file.getParent();
    }

    @Override
    public void copyTo(Path target) {
        if (target.toAbsolutePath().normalize().equals(file)) {
            throw new BusinessRuleException(BusinessError.FILE_NOT_WRITABLE);
        }
        Path unfinished = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            Files.deleteIfExists(unfinished);
            runOnDatabase(connection -> connection.getDatabase().backup(MAIN, unfinished.toString(), null));
            Files.move(unfinished, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | SQLException e) {
            removeUnfinished(unfinished);
            throw new BusinessRuleException(BusinessError.FILE_NOT_WRITABLE);
        }
    }

    private static void removeUnfinished(Path unfinished) {
        try {
            Files.deleteIfExists(unfinished);
        } catch (IOException e) {
            log.warn("An unfinished copy stays in {}", unfinished.getParent(), e);
        }
    }

    @Override
    public void requireUsable(Path backup) {
        if (!Files.isRegularFile(backup) || backup.toAbsolutePath().normalize().equals(file)) {
            throw new BusinessRuleException(BusinessError.BACKUP_INVALID);
        }
        try (Connection connection = openForReading(backup); Statement statement = connection.createStatement()) {
            int version = number(statement, "PRAGMA user_version");
            if (version > migrator.latestVersion()) {
                throw new BusinessRuleException(BusinessError.BACKUP_TOO_NEW);
            }
            boolean healthy = "ok".equals(text(statement, "PRAGMA integrity_check"));
            if (version < 1 || !healthy || number(statement, "SELECT COUNT(*) FROM app_profile") != 1) {
                throw new BusinessRuleException(BusinessError.BACKUP_INVALID);
            }
        } catch (SQLException e) {
            throw new BusinessRuleException(BusinessError.BACKUP_INVALID);
        }
    }

    /** The version number of a file does not prove that its tables are ours, so they are compared afterwards. */
    @Override
    public void replaceWith(Path backup) {
        Set<String> needed = columns();
        try {
            runOnDatabase(connection -> connection.getDatabase().restore(MAIN, backup.toString(), null));
        } catch (SQLException e) {
            throw new IllegalStateException("The backup could not be restored, the old data stays", e);
        }
        migrator.migrate();
        if (!columns().containsAll(needed)) {
            throw new IllegalStateException("The backup has other tables than this program needs");
        }
    }

    /** Every column of the database as "table.column". */
    private Set<String> columns() {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(COLUMNS)) {
            Set<String> columns = new HashSet<>();
            while (result.next()) {
                columns.add(result.getString(1));
            }
            return columns;
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot read the structure of the database", e);
        }
    }

    private void runOnDatabase(FileOperation operation) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            int result = operation.run(connection.unwrap(SQLiteConnection.class));
            if (result != Codes.SQLITE_OK) {
                throw new SQLException("SQLite stopped with code " + result);
            }
        }
    }

    private static Connection openForReading(Path backup) throws SQLException {
        SQLiteConfig readOnly = new SQLiteConfig();
        readOnly.setReadOnly(true);
        SQLiteDataSource source = new SQLiteDataSource(readOnly);
        source.setUrl("jdbc:sqlite:" + backup);
        return source.getConnection();
    }

    private static int number(Statement statement, String query) throws SQLException {
        try (ResultSet result = statement.executeQuery(query)) {
            return result.getInt(1);
        }
    }

    private static String text(Statement statement, String query) throws SQLException {
        try (ResultSet result = statement.executeQuery(query)) {
            return result.getString(1);
        }
    }

    @FunctionalInterface
    private interface FileOperation {

        int run(SQLiteConnection connection) throws SQLException;
    }
}
