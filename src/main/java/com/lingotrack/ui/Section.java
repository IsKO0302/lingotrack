package com.lingotrack.ui;

import com.lingotrack.ui.component.Icon;

/** Items of the side menu in their order. */
public enum Section {

    DASHBOARD(Icon.HOUSE),
    TRACKS(Icon.TRANSLATE),
    DICTIONARY(Icon.IMAGE),
    VOCABULARY(Icon.BOOKS),
    CATEGORIES(Icon.SQUARES_FOUR),
    FLASHCARDS(Icon.CARDS),
    PRACTICE(Icon.EXAM),
    REVIEW(Icon.STACK),
    GRAMMAR(Icon.GRADUATION_CAP),
    STATISTICS(Icon.CHART_BAR),
    SETTINGS(Icon.GEAR_SIX);

    private final Icon icon;

    Section(Icon icon) {
        this.icon = icon;
    }

    public Icon icon() {
        return icon;
    }

    /** Key of the title in the text files: "section.DASHBOARD". */
    public String titleKey() {
        return "section." + name();
    }
}
