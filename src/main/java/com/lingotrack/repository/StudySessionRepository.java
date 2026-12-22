package com.lingotrack.repository;

import com.lingotrack.learning.GivenAnswer;
import com.lingotrack.learning.Question;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.learning.SessionType;
import com.lingotrack.learning.StudySession;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface StudySessionRepository {

    /** Saves a session with all its questions. They are numbered from 1. */
    StudySession insert(long trackId, SessionType type, List<Question> questions, Instant startedAt);

    Optional<StudySession> findById(long id);

    /** Sessions of any track that were started but not finished. */
    List<StudySession> findRunning();

    /** Questions in the order of the session, with answers where they exist. */
    List<SessionStep> findSteps(long sessionId);

    /** Returns false if the question already has an answer: the first one stays. */
    boolean saveAnswer(long sessionId, int position, GivenAnswer answer);

    /** Unanswered questions about the word will be skipped, as if it was deleted. */
    void detachOpenQuestions(long itemId);

    void complete(long id, Instant completedAt);

    void delete(long id);

    /** Words with a wrong answer in the last finished session of the track. */
    Set<Long> findLastMistakes(long trackId);
}
