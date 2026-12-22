package com.lingotrack.service;

import com.lingotrack.exception.BusinessError;
import java.util.List;
import java.util.Set;

/** What happened to the rows of an imported file. */
public record ImportReport(int added, List<SkippedRow> skipped) {

    private static final Set<BusinessError> DUPLICATE = Set.of(BusinessError.WORD_EXISTS, BusinessError.WORD_ARCHIVED);

    /**
     * A row that was not imported.
     *
     * @param number the row as a spreadsheet numbers it, the header is row 1
     */
    public record SkippedRow(long number, String term, BusinessError reason) {

        public boolean isDuplicate() {
            return DUPLICATE.contains(reason);
        }
    }

    public ImportReport {
        skipped = List.copyOf(skipped);
    }

    public List<SkippedRow> duplicates() {
        return skipped.stream().filter(SkippedRow::isDuplicate).toList();
    }

    public List<SkippedRow> errors() {
        return skipped.stream().filter(row -> !row.isDuplicate()).toList();
    }
}
