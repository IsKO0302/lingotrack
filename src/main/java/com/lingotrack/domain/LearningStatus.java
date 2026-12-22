package com.lingotrack.domain;

/** Computed from the review state and the archive date, never stored. */
public enum LearningStatus {
    NEW,
    LEARNING,
    MASTERED,
    ARCHIVED
}
