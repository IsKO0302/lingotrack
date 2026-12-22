package com.lingotrack.service;

import com.lingotrack.domain.ImageKey;

/** Places of the interface that always show the same illustration. */
public enum ScreenIllustration {

    DASHBOARD_HERO("core/hero-learning"),
    VOCABULARY("core/illustration-vocabulary"),
    VOCABULARY_EMPTY("core/empty-vocabulary"),
    FLASHCARDS("core/illustration-flashcards"),
    PRACTICE("core/illustration-practice"),
    REVIEW("core/illustration-review"),
    REVIEW_EMPTY("core/empty-review"),
    ACHIEVEMENTS("core/illustration-achievements");

    private final ImageKey key;

    ScreenIllustration(String key) {
        this.key = new ImageKey(key);
    }

    public ImageKey key() {
        return key;
    }
}
