package com.lingotrack.ui;

import com.lingotrack.domain.ProfileDetails;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Keeps the copy of the look for the next first screen up to date. */
@Component
class StartupLookFile {

    private static final Logger log = LoggerFactory.getLogger(StartupLookFile.class);

    private final Path file;
    /** The page is refreshed often, the file is written only when the look really changed. */
    private StartupLook saved;

    StartupLookFile(@Value("${lingotrack.database.path}") String database) {
        this.file = StartupLook.fileOf(Path.of(database));
    }

    /** Only a nicer first screen depends on it, so a file that cannot be written is just noted in the log. */
    void remember(ProfileDetails profile) {
        StartupLook look = new StartupLook(profile.theme(), profile.interfaceLanguage(), profile.reducedMotion());
        if (look.equals(saved)) {
            return;
        }
        try {
            look.save(file);
            saved = look;
        } catch (UncheckedIOException e) {
            log.warn("The look of the first screen could not be saved in {}", file, e);
        }
    }
}
