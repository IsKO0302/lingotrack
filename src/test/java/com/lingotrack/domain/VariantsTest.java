package com.lingotrack.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VariantsTest {

    @Test
    void meaningsAreSeparatedBySemicolons() {
        assertThat(Variants.split(" лицо ;; сто; ")).containsExactly("лицо", "сто");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "моя книга    | книга; том       | true",
        "САМОЛЕТ      | самолёт          | true",
        "ад           | ад; пекло        | true",
        "ой           | луна; месяц      | false",
        "to go        | to come          | false",
        "''           | книга            | false"})
    void sameMeaningIsRecognizedByACommonWord(String first, String second, boolean common) {
        assertThat(Variants.haveCommonWord(first, second, Locale.of("ru"))).isEqualTo(common);
    }
}
