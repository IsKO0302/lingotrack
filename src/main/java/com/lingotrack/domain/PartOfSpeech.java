package com.lingotrack.domain;

public enum PartOfSpeech {

    NOUN("İsim"),
    VERB("Fiil"),
    ADJECTIVE("Sıfat"),
    ADVERB("Zarf"),
    PRONOUN("Zamir"),
    NUMERAL("Sayı"),
    OTHER("Diğer");

    private final String turkishName;

    PartOfSpeech(String turkishName) {
        this.turkishName = turkishName;
    }

    public String turkishName() {
        return turkishName;
    }
}
