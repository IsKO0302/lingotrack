package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The first screen must know the theme and the language before the database is open. */
class StartupLookTest {

    @TempDir
    private Path folder;

    @Test
    void withoutAFileTheFirstStartIsLightAndTurkish() {
        assertThat(StartupLook.read(folder.resolve("missing.properties"))).isEqualTo(StartupLook.DEFAULT);
        assertThat(StartupLook.DEFAULT).isEqualTo(new StartupLook(Theme.LIGHT, InterfaceLanguage.TR, false));
    }

    @Test
    void brokenFileIsIgnored() throws IOException {
        Path file = folder.resolve("look.properties");
        Files.writeString(file, "theme=PURPLE\nlanguage=xx\nreducedMotion=maybe");

        assertThat(StartupLook.read(file)).isEqualTo(StartupLook.DEFAULT);
    }

    @Test
    void lookOfTheLastSessionIsRememberedNextToItsDatabase() {
        Path database = folder.resolve("data").resolve("lingotrack.db");
        StartupLookFile file = new StartupLookFile(database.toString());

        file.remember(new ProfileDetails("Deniz", "tr", Theme.DARK, InterfaceLanguage.RU, true));

        Path saved = folder.resolve("data").resolve("lingotrack-look.properties");
        assertThat(StartupLook.fileOf(database)).isEqualTo(saved);
        assertThat(StartupLook.read(saved)).isEqualTo(new StartupLook(Theme.DARK, InterfaceLanguage.RU, true));
    }

    @Test
    void fileThatCannotBeWrittenDoesNotStopTheProgram() throws IOException {
        Path blocked = folder.resolve("blocked");
        Files.writeString(blocked, "a file where a folder should be");
        StartupLookFile file = new StartupLookFile(blocked.resolve("lingotrack.db").toString());

        file.remember(new ProfileDetails("Deniz", "tr", Theme.DARK, InterfaceLanguage.RU, false));

        assertThat(Files.isRegularFile(blocked)).isTrue();
    }

    @Test
    void databaseIsFoundBeforeSpringStartsLikeSpringWillFindIt() {
        Path home = folder.resolve("program");

        assertThat(StartupLook.databaseBeforeStart(home.toString(), List.of()))
                .isEqualTo(home.resolve("data").resolve("lingotrack.db"));
        assertThat(StartupLook.databaseBeforeStart(home.toString(), List.of("--spring.profiles.active=demo")))
                .isEqualTo(home.resolve("data").resolve("demo.db"));
        assertThat(StartupLook.databaseBeforeStart(home.toString(), List.of("--lingotrack.database.path=x/own.db")))
                .isEqualTo(Path.of("x/own.db"));
    }

    @Test
    void stagesAreReportedOnlyForwardAndOnlyWhenTheDatabaseIsReallyOpened() {
        List<StartupStage> seen = new ArrayList<>();
        StartupProgress progress = new StartupProgress(seen::add);

        progress.postProcessBeforeInstantiation(Object.class, "texts");
        progress.postProcessBeforeInstantiation(Object.class, "dataSource");
        progress.postProcessAfterInitialization(new Object(), "dataSource");
        progress.postProcessBeforeInstantiation(Object.class, "dataSource");

        assertThat(seen).containsExactly(StartupStage.DATABASE, StartupStage.RESOURCES);
    }
}
