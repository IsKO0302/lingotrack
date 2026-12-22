package com.lingotrack.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads a table shipped with the application: the first line holds column names, cells are separated by tabs. */
final class TsvFile {

    private static final String TAB = "\t";

    private TsvFile() {
    }

    /** Every line as "column name → value". */
    static List<Map<String, String>> read(String resource) {
        try (InputStream file = TsvFile.class.getResourceAsStream(resource)) {
            if (file == null) {
                throw new IllegalStateException("The file is missing: " + resource);
            }
            List<String> lines = new String(file.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            String[] columns = lines.getFirst().split(TAB);
            return lines.stream().skip(1).map(line -> toRow(columns, line, resource)).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + resource, e);
        }
    }

    private static Map<String, String> toRow(String[] columns, String line, String resource) {
        String[] cells = line.split(TAB, -1);
        if (cells.length != columns.length) {
            throw new IllegalStateException("Wrong number of cells in " + resource + ": " + line);
        }
        Map<String, String> row = new LinkedHashMap<>();
        for (int i = 0; i < columns.length; i++) {
            row.put(columns[i], cells[i]);
        }
        return row;
    }
}
