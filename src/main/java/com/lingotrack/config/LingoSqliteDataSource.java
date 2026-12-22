package com.lingotrack.config;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import org.sqlite.Collation;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteConnection;
import org.sqlite.SQLiteDataSource;

/** SQLite forgets foreign keys and custom sorting between connections, so every new one is prepared here. */
class LingoSqliteDataSource extends SQLiteDataSource {

    LingoSqliteDataSource(Path file) {
        super(foreignKeysOn());
        setUrl("jdbc:sqlite:" + file);
    }

    @Override
    public Connection getConnection() throws SQLException {
        return getConnection(null, null);
    }

    @Override
    public SQLiteConnection getConnection(String username, String password) throws SQLException {
        SQLiteConnection connection = super.getConnection(username, password);
        Collation.create(connection, LingoCollation.NAME, new LingoCollation());
        return connection;
    }

    private static SQLiteConfig foreignKeysOn() {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        return config;
    }
}
