package com.lingotrack.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.init.ScriptUtils;

/**
 * Brings the database structure up to date. Files are named V1__name.sql, V2__name.sql and run once each.
 * The number of the last one is stored by SQLite itself in PRAGMA user_version.
 */
class SchemaMigrator {

    private static final Pattern FILE_NAME = Pattern.compile("V(\\d+)__\\w+\\.sql");

    private final DataSource dataSource;
    private final List<Migration> migrations;

    SchemaMigrator(DataSource dataSource, String location) {
        this.dataSource = dataSource;
        this.migrations = findMigrations(location);
    }

    int latestVersion() {
        return migrations.size();
    }

    /** Runs the missing files and returns the resulting version. */
    int migrate() {
        try (Connection connection = dataSource.getConnection()) {
            int current = readVersion(connection);
            if (current > migrations.size()) {
                throw new IllegalStateException("The database has schema version " + current
                        + ", but this program knows only " + migrations.size() + ". Use a newer program version.");
            }
            applyAll(connection, migrations.subList(current, migrations.size()));
            return migrations.size();
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot update the database structure", e);
        }
    }

    /**
     * SQLite can change a table only by creating a new one and dropping the old one. With foreign keys on, dropping
     * would also delete every row that refers to the table, so they are checked after each script instead.
     */
    private static void applyAll(Connection connection, List<Migration> missing) throws SQLException {
        execute(connection, "PRAGMA foreign_keys = OFF");
        try {
            for (Migration migration : missing) {
                apply(connection, migration);
            }
        } finally {
            execute(connection, "PRAGMA foreign_keys = ON");
        }
    }

    /** The script and the new version number are saved together or not at all. */
    private static void apply(Connection connection, Migration migration) throws SQLException {
        connection.setAutoCommit(false);
        try {
            ScriptUtils.executeSqlScript(connection, new EncodedResource(migration.script(), StandardCharsets.UTF_8));
            requireValidReferences(connection, migration);
            execute(connection, "PRAGMA user_version = " + migration.version());
            connection.commit();
            connection.setAutoCommit(true);
        } catch (SQLException | RuntimeException e) {
            undo(connection, e);
            throw e;
        }
    }

    private static void requireValidReferences(Connection connection, Migration migration) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet broken = statement.executeQuery("PRAGMA foreign_key_check")) {
            if (broken.next()) {
                throw new IllegalStateException("After " + migration.script().getFilename() + " the table "
                        + broken.getString("table") + " refers to missing rows");
            }
        }
    }

    /** SQLite may have undone everything by itself, for example on a full disk. The first error is the real one. */
    private static void undo(Connection connection, Exception cause) {
        try {
            connection.rollback();
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            cause.addSuppressed(e);
        }
    }

    private static void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static int readVersion(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("PRAGMA user_version")) {
            return result.getInt(1);
        }
    }

    private static List<Migration> findMigrations(String location) {
        List<Migration> found = Arrays.stream(findScripts(location))
                .map(Migration::of)
                .sorted(Comparator.comparingInt(Migration::version))
                .toList();
        for (int i = 0; i < found.size(); i++) {
            if (found.get(i).version() != i + 1) {
                throw new IllegalStateException("Migrations must be numbered 1, 2, 3… Check "
                        + found.get(i).script().getFilename());
            }
        }
        if (found.isEmpty()) {
            throw new IllegalStateException("No migrations found in " + location);
        }
        return found;
    }

    private static Resource[] findScripts(String location) {
        try {
            return new PathMatchingResourcePatternResolver().getResources(location);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read migrations from " + location, e);
        }
    }

    private record Migration(int version, Resource script) {

        static Migration of(Resource script) {
            Matcher name = FILE_NAME.matcher(String.valueOf(script.getFilename()));
            if (!name.matches()) {
                throw new IllegalStateException("Unexpected migration file name: " + script.getFilename());
            }
            return new Migration(Integer.parseInt(name.group(1)), script);
        }
    }
}
