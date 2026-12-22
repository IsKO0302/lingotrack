package com.lingotrack.repository;

import java.nio.file.Path;

/** The whole database as one file: for backups. */
public interface DatabaseFile {

    /** The folder of the database. */
    Path folder();

    /** Writes a complete copy, also while the application is working. An existing file is replaced only at the end. */
    void copyTo(Path target);

    /**
     * Checks a file before it replaces the data.
     *
     * @throws com.lingotrack.exception.BusinessRuleException if it is damaged, foreign or from a newer program
     */
    void requireUsable(Path backup);

    /** Replaces all data with the backup and brings its structure up to date. */
    void replaceWith(Path backup);
}
