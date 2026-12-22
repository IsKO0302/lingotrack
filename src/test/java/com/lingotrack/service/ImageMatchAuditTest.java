package com.lingotrack.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** A person has looked at the picture of every word and written down what it shows. New words need that too. */
class ImageMatchAuditTest {

    private static final Path AUDIT = Path.of("docs/IMAGE_MATCH_AUDIT.tsv");
    private static final Path IMAGES = Path.of("src/main/resources/assets/images");

    @Test
    void everyWordOfEveryLanguageHasItsOwnCheckedPicture() throws IOException {
        List<String> expected = Stream.of("tr", "ru", "en")
                .flatMap(language -> TsvFile.read("/packs/" + language + ".tsv").stream()
                        .map(word -> word.get("term") + " = vocabulary/" + language + "/" + word.get("image")))
                .toList();

        List<Map<String, String>> audit = readAudit();

        assertThat(audit).extracting(row -> row.get("term") + " = " + row.get("image_key"))
                .containsExactlyElementsOf(expected);
        assertThat(audit).extracting(row -> row.get("image_key")).doesNotHaveDuplicates();
        assertThat(audit).allSatisfy(row -> {
            assertThat(IMAGES.resolve(row.get("filename"))).exists();
            assertThat(row.get("semantic_match")).isIn("EXACT", "SYMBOLIC");
            assertThat(row.get("result")).isIn("OK", "REPLACED");
            assertThat(row.get("comment")).isNotBlank();
        });
    }

    private static List<Map<String, String>> readAudit() throws IOException {
        List<String> lines = Files.readAllLines(AUDIT);
        String[] columns = lines.getFirst().split("\t");
        return lines.stream().skip(1).map(line -> line.split("\t", -1))
                .map(cells -> toRow(columns, cells))
                .toList();
    }

    private static Map<String, String> toRow(String[] columns, String[] cells) {
        assertThat(cells).hasSameSizeAs(columns);
        return IntStream.range(0, columns.length).boxed()
                .collect(Collectors.toMap(i -> columns[i], i -> cells[i]));
    }
}
