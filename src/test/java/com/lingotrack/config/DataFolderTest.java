package com.lingotrack.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.support.ResourcePropertySource;

/** LingoTrack.exe names its own folder in "lingotrack.home". Only the paths are read here, no file is created. */
class DataFolderTest {

    private static final String DATABASE = "lingotrack.database.path";

    @Test
    void exampleDataNeverGoToTheDatabaseOfTheUser() throws IOException {
        Map<String, Object> exe = Map.of("lingotrack.home", "C:/Programs/LingoTrack");

        assertThat(start(exe).getProperty(DATABASE)).isEqualTo("C:/Programs/LingoTrack/data/lingotrack.db");
        assertThat(startDemo(exe).getProperty(DATABASE)).isEqualTo("C:/Programs/LingoTrack/data/demo.db");
    }

    @Test
    void withoutAFolderTheDataAreNextToTheProgram() throws IOException {
        assertThat(start(Map.of()).getProperty(DATABASE)).isEqualTo("./data/lingotrack.db");
        assertThat(startDemo(Map.of()).getProperty(DATABASE)).isEqualTo("./data/demo.db");
        assertThat(start(Map.of()).getProperty("logging.file.name")).isEqualTo("./logs/lingotrack.log");
    }

    private static StandardEnvironment start(Map<String, Object> arguments) throws IOException {
        StandardEnvironment environment = new StandardEnvironment();
        MutablePropertySources sources = environment.getPropertySources();
        sources.addFirst(new MapPropertySource("arguments", arguments));
        sources.addLast(new ResourcePropertySource("classpath:application.properties"));
        return environment;
    }

    private static StandardEnvironment startDemo(Map<String, Object> arguments) throws IOException {
        StandardEnvironment environment = start(arguments);
        environment.getPropertySources()
                .addAfter("arguments", new ResourcePropertySource("classpath:application-demo.properties"));
        return environment;
    }
}
