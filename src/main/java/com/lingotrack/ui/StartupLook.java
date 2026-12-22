package com.lingotrack.ui;

import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.Theme;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

/**
 * Theme, language and motion of the last session. The profile with them is in the database, which is opened only
 * after Spring has started, so a copy lies next to the database in a small text file for the first screen.
 */
record StartupLook(Theme theme, InterfaceLanguage language, boolean reducedMotion) {

    static final StartupLook DEFAULT = new StartupLook(Theme.LIGHT, InterfaceLanguage.TR, false);

    private static final String DATABASE_ARGUMENT = "--lingotrack.database.path=";
    private static final String DEMO_ARGUMENT = "--spring.profiles.active=demo";

    /** A missing or damaged file is no problem: the first screen is then light and Turkish. */
    static StartupLook read(Path file) {
        if (!Files.isRegularFile(file)) {
            return DEFAULT;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Properties values = new Properties();
            values.load(reader);
            return new StartupLook(Theme.valueOf(values.getProperty("theme")),
                    InterfaceLanguage.valueOf(values.getProperty("language")),
                    Boolean.parseBoolean(values.getProperty("reducedMotion")));
        } catch (IOException | IllegalArgumentException | NullPointerException e) {
            return DEFAULT;
        }
    }

    void save(Path file) {
        Properties values = new Properties();
        values.setProperty("theme", theme.name());
        values.setProperty("language", language.name());
        values.setProperty("reducedMotion", String.valueOf(reducedMotion));
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                values.store(writer, "Look of the first screen of LingoTrack, copied from the profile");
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** "data/lingotrack.db" → "data/lingotrack-look.properties": the demo has its own look. */
    static Path fileOf(Path database) {
        String name = database.getFileName().toString().replaceFirst("\\.db$", "");
        return database.resolveSibling(name + "-look.properties");
    }

    /** The same database that "application.properties" will give Spring a moment later. */
    static Path databaseBeforeStart(String home, List<String> arguments) {
        return arguments.stream()
                .filter(argument -> argument.startsWith(DATABASE_ARGUMENT))
                .map(argument -> Path.of(argument.substring(DATABASE_ARGUMENT.length())))
                .findFirst()
                .orElseGet(() -> Path.of(home, "data", arguments.contains(DEMO_ARGUMENT) ? "demo.db" : "lingotrack.db"));
    }
}
