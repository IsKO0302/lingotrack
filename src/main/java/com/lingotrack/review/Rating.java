package com.lingotrack.review;

/** How well the user remembered a word. */
public enum Rating {

    AGAIN,
    HARD,
    GOOD,
    EASY;

    /** Only AGAIN counts as a mistake. */
    public boolean isCorrect() {
        return this != AGAIN;
    }
}
