package com.lingotrack.learning;

/** Where the words of a session come from. */
public enum WordSource {
    /** Words to review, then new ones within the daily limit. */
    TODAY,
    /** The whole vocabulary, known words first. */
    ALL,
    CATEGORY,
    FAVORITES,
    /** Mistakes of the last finished session. */
    LAST_MISTAKES
}
