package com.lingotrack.domain;

import java.util.Locale;

/** Languages of the menus and messages. They have nothing to do with the languages being learned. */
public enum InterfaceLanguage {

    TR("Türkçe"),
    EN("English"),
    RU("Русский");

    private final String ownName;

    InterfaceLanguage(String ownName) {
        this.ownName = ownName;
    }

    public String ownName() {
        return ownName;
    }

    public Locale locale() {
        return Locale.forLanguageTag(name().toLowerCase(Locale.ROOT));
    }
}
