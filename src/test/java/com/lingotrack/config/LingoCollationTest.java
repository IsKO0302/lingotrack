package com.lingotrack.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class LingoCollationTest {

    private final LingoCollation collation = new LingoCollation();

    @Test
    void turkishLettersStandAtTheirPlacesInTheAlphabet() {
        assertThat(sorted("şal", "zil", "çam", "ırmak", "cam", "iz", "sal", "dal", "hal"))
                .containsExactly("cam", "çam", "dal", "hal", "ırmak", "iz", "sal", "şal", "zil");
    }

    @Test
    void russianLetterYoStandsNextToYe() {
        assertThat(sorted("яма", "ёлка", "жук", "ель")).containsExactly("ёлка", "ель", "жук", "яма");
    }

    @Test
    void capitalLettersDoNotComeFirst() {
        assertThat(sorted("яблоко", "Увидимся.", "дом", "Где вокзал?", "Çok", "cam", "çam"))
                .containsExactly("cam", "çam", "Çok", "Где вокзал?", "дом", "Увидимся.", "яблоко");
    }

    private List<String> sorted(String... words) {
        return List.of(words).stream().sorted(collation::xCompare).toList();
    }
}
