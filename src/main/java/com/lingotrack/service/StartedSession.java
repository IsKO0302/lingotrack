package com.lingotrack.service;

import com.lingotrack.learning.SessionStep;
import com.lingotrack.learning.StudySession;
import java.util.List;
import java.util.Optional;

/** A session with its questions, new or continued. */
public record StartedSession(StudySession session, List<SessionStep> steps) {

    public StartedSession {
        steps = List.copyOf(steps);
    }

    /** The question to show now. Nothing is left when the session can be finished. */
    public Optional<SessionStep> current() {
        return session.isCompleted() ? Optional.empty() : steps.stream().filter(SessionStep::isOpen).findFirst();
    }
}
