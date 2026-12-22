package com.lingotrack.service;

import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.repository.DatabaseFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Saves all data in one file and brings it back. */
@Service
public class BackupService {

    private static final Logger log = LoggerFactory.getLogger(BackupService.class);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss");

    private final DatabaseFile database;
    private final Clock clock;

    BackupService(DatabaseFile database, Clock clock) {
        this.database = database;
        this.clock = clock;
    }

    /** A file name with the current time, so that old backups stay. */
    public String suggestName() {
        return "lingotrack-" + LocalDateTime.now(clock).format(STAMP) + ".db";
    }

    public void saveTo(Path target) {
        database.copyTo(target);
    }

    /**
     * Replaces all data with the backup. If the backup turns out to be unusable, the old data comes back.
     *
     * @return the copy of the data as it was before, in case the wrong file was chosen
     */
    public Path restoreFrom(Path backup) {
        database.requireUsable(backup);
        Path before = freeName(createFolder(), "before-restore-" + LocalDateTime.now(clock).format(STAMP));
        database.copyTo(before);
        try {
            database.replaceWith(backup);
        } catch (RuntimeException e) {
            log.warn("The backup cannot be used, the old data comes back", e);
            database.replaceWith(before);
            throw new BusinessRuleException(BusinessError.BACKUP_INVALID);
        }
        return before;
    }

    /** An earlier copy is never overwritten: it may be the very file that is being restored. */
    private static Path freeName(Path folder, String name) {
        return IntStream.iterate(1, number -> number + 1)
                .mapToObj(number -> folder.resolve(number == 1 ? name + ".db" : name + "-" + number + ".db"))
                .filter(Files::notExists)
                .findFirst()
                .orElseThrow();
    }

    private Path createFolder() {
        try {
            return Files.createDirectories(database.folder().resolve("backups"));
        } catch (IOException e) {
            throw new BusinessRuleException(BusinessError.FILE_NOT_WRITABLE);
        }
    }
}
