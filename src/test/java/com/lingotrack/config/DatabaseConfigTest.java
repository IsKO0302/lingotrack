package com.lingotrack.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.zaxxer.hikari.HikariDataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;

class DatabaseConfigTest {

    @TempDir
    private Path folder;

    @Test
    void dataIsStillThereAfterARestart() {
        Path file = folder.resolve("veri klasörü").resolve("kelimeler ğüşıöç.db");

        try (HikariDataSource firstStart = open(file)) {
            JdbcClient.create(firstStart).sql("""
                    INSERT INTO app_profile (id, display_name, native_language_code, created_at)
                    VALUES (1, 'Айше Işık', 'ru', '2026-12-19T10:00:00Z')
                    """).update();
        }

        assertThat(Files.exists(file)).isTrue();
        try (HikariDataSource secondStart = open(file)) {
            assertThat(JdbcClient.create(secondStart).sql("SELECT display_name FROM app_profile")
                    .query(String.class).single()).isEqualTo("Айше Işık");
        }
    }

    /** The pool replaces its connection from time to time, and SQLite does not remember this setting. */
    @Test
    void everyNewConnectionChecksForeignKeys() {
        LingoSqliteDataSource connections = new LingoSqliteDataSource(folder.resolve("test.db"));

        assertThat(JdbcClient.create(connections).sql("PRAGMA foreign_keys").query(Integer.class).single())
                .isEqualTo(1);
    }

    private static HikariDataSource open(Path file) {
        return new DatabaseConfig().dataSource(new DatabaseProperties(file.toString()));
    }
}
