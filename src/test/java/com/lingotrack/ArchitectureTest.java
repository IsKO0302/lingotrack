package com.lingotrack;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The rules must work without the window, the database and Spring. */
class ArchitectureTest {

    private static final Path SOURCES = Path.of("src", "main", "java", "com", "lingotrack");

    private static final List<String> PLAIN_JAVA_AND_RULES = List.of(
            "java.lang.", "java.text.", "java.time.", "java.util.",
            "com.lingotrack.domain.", "com.lingotrack.learning.", "com.lingotrack.review.", "com.lingotrack.exception.",
            "com.lingotrack.grammar.");

    private static final List<String> FORBIDDEN_IN_SERVICES = List.of(
            "org.springframework.web", "org.springframework.http", "org.springframework.jdbc", "jakarta.servlet",
            "javafx", "java.sql", "javax.sql",
            "com.lingotrack.ui", "com.lingotrack.demo", "com.lingotrack.config");

    private static final List<String> FORBIDDEN_IN_THE_WINDOW = List.of(
            "java.sql", "javax.sql", "org.springframework.jdbc", "org.sqlite", "com.lingotrack.repository");

    @ParameterizedTest
    @ValueSource(strings = {"domain", "learning", "review", "grammar"})
    void rulesUseOnlyPlainJavaAndEachOther(String packageName) throws IOException {
        assertThat(importsOf(packageName)).isNotEmpty()
                .allMatch(name -> PLAIN_JAVA_AND_RULES.stream().anyMatch(name::startsWith));
    }

    @Test
    void servicesKnowNothingAboutTheInterfaceOrSql() throws IOException {
        assertThat(importsOf("service")).isNotEmpty()
                .noneMatch(name -> FORBIDDEN_IN_SERVICES.stream().anyMatch(name::startsWith));
    }

    @Test
    void windowReachesTheDatabaseOnlyThroughServices() throws IOException {
        assertThat(importsOf("ui")).isNotEmpty()
                .noneMatch(name -> FORBIDDEN_IN_THE_WINDOW.stream().anyMatch(name::startsWith));
    }

    private static List<String> importsOf(String packageName) throws IOException {
        try (Stream<Path> files = Files.walk(SOURCES.resolve(packageName))) {
            return files.filter(file -> file.toString().endsWith(".java"))
                    .flatMap(ArchitectureTest::lines)
                    .filter(line -> line.startsWith("import "))
                    .map(line -> line.replace("import ", "").replace("static ", ""))
                    .toList();
        }
    }

    private static Stream<String> lines(Path file) {
        try {
            return Files.readAllLines(file).stream();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
