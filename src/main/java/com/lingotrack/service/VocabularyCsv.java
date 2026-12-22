package com.lingotrack.service;

import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

/** The table format of the vocabulary. Knows columns and separators but nothing about words. */
final class VocabularyCsv {

    static final String TERM = "term";
    static final String TRANSLATION = "translation";
    static final String PRONUNCIATION = "pronunciation";
    static final String IPA = "ipa";
    static final String TYPE = "type";
    static final String PART_OF_SPEECH = "part_of_speech";
    static final String LEVEL = "level";
    static final String EXAMPLE = "example";
    static final String EXAMPLE_TRANSLATION = "example_translation";
    static final String NOTES = "notes";
    static final String CATEGORY = "category";
    static final String IMAGE = "image";
    static final String FAVORITE = "favorite";

    private static final List<String> COLUMNS = List.of(TERM, TRANSLATION, PRONUNCIATION, IPA, TYPE, PART_OF_SPEECH,
            LEVEL, EXAMPLE, EXAMPLE_TRANSLATION, NOTES, CATEGORY, IMAGE, FAVORITE);
    private static final Set<String> REQUIRED = Set.of(TERM, TRANSLATION);

    /** Excel recognises UTF-8 only by this invisible sign at the beginning. */
    private static final String UTF8_MARK = "\uFEFF";
    /** Excel with Turkish settings separates columns with a semicolon. */
    private static final char EXCEL_SEPARATOR = ';';
    private static final int HEADER_ROWS = 1;
    private static final String FORMULA_SIGNS = "=+-@";
    private static final String TEXT_SIGN = "'";

    /** A row of the file with empty texts instead of missing cells. */
    record Row(long number, Map<String, String> cells) {

        String get(String column) {
            return cells.getOrDefault(column, "");
        }

        boolean isEmpty() {
            return cells.values().stream().allMatch(String::isEmpty);
        }
    }

    private VocabularyCsv() {
    }

    static String write(List<Map<String, String>> rows) {
        StringBuilder text = new StringBuilder(UTF8_MARK);
        CSVFormat format = CSVFormat.EXCEL.builder()
                .setDelimiter(EXCEL_SEPARATOR)
                .setHeader(COLUMNS.toArray(String[]::new))
                .get();
        try (CSVPrinter printer = new CSVPrinter(text, format)) {
            for (Map<String, String> row : rows) {
                printer.printRecord(COLUMNS.stream().map(column -> protect(row.getOrDefault(column, ""))));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Writing to memory cannot fail", e);
        }
        return text.toString();
    }

    /** Reads any order of columns. Columns with other names are ignored. */
    static List<Row> read(String text) {
        String content = text.startsWith(UTF8_MARK) ? text.substring(UTF8_MARK.length()) : text;
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setDelimiter(separatorOf(content))
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreHeaderCase(true)
                .setIgnoreEmptyLines(false)
                .setTrim(true)
                .get();
        try (CSVParser parser = CSVParser.parse(content, format)) {
            List<String> header = parser.getHeaderNames().stream().map(name -> name.toLowerCase(Locale.ROOT)).toList();
            if (!header.containsAll(REQUIRED)) {
                throw new BusinessRuleException(BusinessError.IMPORT_COLUMNS_MISSING);
            }
            return parser.stream().map(VocabularyCsv::toRow).filter(row -> !row.isEmpty()).toList();
        } catch (IOException | UncheckedIOException | IllegalArgumentException e) {
            throw new BusinessRuleException(BusinessError.IMPORT_FILE_UNREADABLE);
        }
    }

    private static Row toRow(CSVRecord record) {
        Map<String, String> cells = COLUMNS.stream()
                .filter(record::isSet)
                .collect(Collectors.toMap(column -> column, column -> unprotect(record.get(column))));
        return new Row(record.getRecordNumber() + HEADER_ROWS, cells);
    }

    /** Excel would calculate a word like "=1+1". An apostrophe in front of it says that this is a text. */
    private static String protect(String cell) {
        return startsLikeFormula(cell) ? TEXT_SIGN + cell : cell;
    }

    private static String unprotect(String cell) {
        boolean isProtected = cell.startsWith(TEXT_SIGN) && startsLikeFormula(cell.substring(TEXT_SIGN.length()));
        return isProtected ? cell.substring(TEXT_SIGN.length()) : cell;
    }

    private static boolean startsLikeFormula(String cell) {
        return !cell.isEmpty() && FORMULA_SIGNS.indexOf(cell.charAt(0)) >= 0;
    }

    /** The header has no texts in quotes, so the separator can be seen there. */
    private static char separatorOf(String content) {
        String header = content.lines().findFirst().orElse("");
        if (header.indexOf(EXCEL_SEPARATOR) >= 0) {
            return EXCEL_SEPARATOR;
        }
        return header.indexOf('\t') >= 0 ? '\t' : ',';
    }
}
