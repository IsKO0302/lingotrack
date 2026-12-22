package com.lingotrack.grammar;

import java.util.List;
import java.util.Objects;

/** A table of forms, for example a conjugation. Headings are translated, cells may be the same in every language. */
public record GrammarTable(LocalizedLines columns, List<List<LocalizedText>> rows) {

    public GrammarTable {
        Objects.requireNonNull(columns, "columns");
        rows = rows.stream().map(List::copyOf).toList();
        int width = columns.byLanguage().values().iterator().next().size();
        if (rows.isEmpty() || rows.stream().anyMatch(row -> row.size() != width)) {
            throw new IllegalArgumentException("Every row of a table needs " + width + " cells");
        }
    }
}
