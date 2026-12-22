package com.lingotrack.config;

import com.lingotrack.repository.DatabaseFile;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.support.SQLExceptionTranslator;

@Configuration
@EnableConfigurationProperties(DatabaseProperties.class)
public class DatabaseConfig {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConfig.class);
    private static final String MIGRATIONS = "classpath:db/migration/V*.sql";

    /** The structure is brought up to date before anyone can receive the data source. */
    @Bean
    HikariDataSource dataSource(DatabaseProperties properties) {
        Path file = properties.file();
        createFolder(file.getParent());
        HikariDataSource dataSource = openPool(file);
        try {
            int version = migratorOf(dataSource).migrate();
            log.info("Database {} is ready, schema version {}", file, version);
            return dataSource;
        } catch (RuntimeException e) {
            dataSource.close();
            throw e;
        }
    }

    @Bean
    DatabaseFile databaseFile(DataSource dataSource, DatabaseProperties properties) {
        return new SqliteDatabaseFile(dataSource, migratorOf(dataSource), properties.file());
    }

    @Bean
    SQLExceptionTranslator sqlExceptionTranslator() {
        return new SqliteExceptionTranslator();
    }

    private static SchemaMigrator migratorOf(DataSource dataSource) {
        return new SchemaMigrator(dataSource, MIGRATIONS);
    }

    private static HikariDataSource openPool(Path file) {
        HikariConfig config = new HikariConfig();
        config.setDataSource(new LingoSqliteDataSource(file));
        // SQLite has one writer at a time, so a single connection removes "database is locked" errors
        config.setMaximumPoolSize(1);
        return new HikariDataSource(config);
    }

    private static void createFolder(Path folder) {
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create the database folder " + folder, e);
        }
    }
}
