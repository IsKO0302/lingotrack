package com.lingotrack.learning;

/** A finished session in the list of the last ones. */
public record SessionOverview(StudySession session, int answered, int correct) {
}
