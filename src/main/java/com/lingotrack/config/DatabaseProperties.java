package com.lingotrack.config;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Where the SQLite file lives. */
@ConfigurationProperties("lingotrack.database")
public record DatabaseProperties(String path) {

    public DatabaseProperties {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("lingotrack.database.path must be set");
        }
    }

    public Path file() {
        return Path.of(path).toAbsolutePath().normalize();
    }
}
