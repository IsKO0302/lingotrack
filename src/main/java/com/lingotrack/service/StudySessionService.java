package com.lingotrack.service;

import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ReviewState;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.exception.NotFoundException;
import com.lingotrack.learning.GivenAnswer;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.Question;
import com.lingotrack.learning.QuestionComposer;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.learning.SessionSummary;
import com.lingotrack.learning.StudySession;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.repository.StudySessionRepository;
import com.lingotrack.repository.VocabularyRepository;
import com.lingotrack.review.Rating;
import com.lingotrack.review.ReviewSchedulingStrategy;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Flashcards and quizzes: both are sessions of questions and take the same way. */
@Service
public class StudySessionService {

    private final StudySessionRepository sessions;
    private final VocabularyRepository vocabulary;
    private final LearningTrackService tracks;
    private final WordSelectionService words;
    private final QuestionComposer composer;
    private final ReviewSchedulingStrategy strategy;
    private final Clock clock;

    StudySessionService(StudySessionRepository sessions, VocabularyRepository vocabulary, LearningTrackService tracks,
                        WordSelectionService words, QuestionComposer composer, ReviewSchedulingStrategy strategy,
                        Clock clock) {
        this.sessions = sessions;
        this.vocabulary = vocabulary;
        this.tracks = tracks;
        this.words = words;
        this.composer = composer;
        this.strategy = strategy;
        this.clock = clock;
    }

    /** Modes that have enough words for at least one question. */
    public Set<PracticeMode> findAvailableModes(long trackId) {
        LanguagePair languages = tracks.get(trackId).details().languages();
        List<LearningItem> items = vocabulary.findAllActive(trackId);
        return Arrays.stream(PracticeMode.values())
                .filter(mode -> composer.isAvailable(mode, items, languages))
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Starts a session and saves all its questions. An unfinished one is closed first. */
    @Transactional
    public StartedSession start(long trackId, PracticeMode mode, WordSelection selection) {
        LearningTrack track = tracks.requireEditable(trackId);
        sessions.findRunning().forEach(this::close);

        List<LearningItem> items = vocabulary.findAllActive(trackId);
        List<LearningItem> chosen = words.select(track, items, selection);
        if (chosen.isEmpty()) {
            throw new BusinessRuleException(BusinessError.SESSION_NO_WORDS);
        }
        List<Question> questions =
                composer.compose(mode, chosen, selection.size(), items, track.details().languages());
        if (questions.isEmpty()) {
            throw new BusinessRuleException(BusinessError.SESSION_MODE_UNAVAILABLE);
        }
        StudySession session = sessions.insert(trackId, mode.sessionType(), questions, clock.instant());
        return new StartedSession(session, sessions.findSteps(session.id()));
    }

    /** A session of this track that was interrupted and still has questions. */
    public Optional<StartedSession> findUnfinished(long trackId) {
        return sessions.findRunning().stream()
                .filter(session -> session.trackId() == trackId)
                .map(session -> new StartedSession(session, sessions.findSteps(session.id())))
                .filter(started -> started.current().isPresent())
                .findFirst();
    }

    /** Where the word would go after each rating. Nothing is saved: the interface shows it under the buttons. */
    public Map<Rating, ReviewState> previewReviews(long itemId) {
        ReviewState current = vocabulary.findById(itemId)
                .orElseThrow(() -> new NotFoundException("No vocabulary item with id " + itemId))
                .item().review();
        ZonedDateTime now = ZonedDateTime.now(clock);
        Map<Rating, ReviewState> previews = new EnumMap<>(Rating.class);
        for (Rating rating : Rating.values()) {
            previews.put(rating, strategy.next(current, rating, now));
        }
        return previews;
    }

    public StartedSession get(long id) {
        return new StartedSession(getSession(id), sessions.findSteps(id));
    }

    /** Checks the answer, saves it and moves the word to its next box. All or nothing. */
    @Transactional
    public AnswerResult answer(long sessionId, int position, String text) {
        StudySession session = getSession(sessionId);
        LearningTrack track = tracks.requireEditable(session.trackId());
        if (session.isCompleted()) {
            throw new BusinessRuleException(BusinessError.SESSION_FINISHED);
        }
        List<SessionStep> steps = sessions.findSteps(sessionId);
        SessionStep step = requireOpen(steps, position);
        LearningItem item = vocabulary.findById(step.itemId()).orElseThrow().item();

        Question question = composer.restore(step.type(), item, step.content(), track.details().languages());
        Rating rating = question.rate(text);
        ZonedDateTime now = ZonedDateTime.now(clock);
        ReviewState next = strategy.next(item.review(), rating, now);

        GivenAnswer answer = new GivenAnswer(text, rating, item.review().box(), next.box(),
                secondsSinceLastAnswer(session, steps, now.toInstant()), now.toInstant(), now.toLocalDate());
        if (!sessions.saveAnswer(sessionId, position, answer)) {
            throw new BusinessRuleException(BusinessError.ANSWER_ALREADY_GIVEN);
        }
        vocabulary.updateReview(item.id(), next);
        return new AnswerResult(
                new SessionStep(position, item.id(), step.type(), step.content(), answer), item.withReview(next));
    }

    /** Ends the session and returns its results. A session without answers is not kept. */
    @Transactional
    public SessionSummary finish(long id) {
        StudySession session = getSession(id);
        SessionSummary summary = SessionSummary.of(sessions.findSteps(id));
        if (!session.isCompleted()) {
            close(session);
        }
        return summary;
    }

    private void close(StudySession session) {
        sessions.findSteps(session.id()).stream()
                .filter(SessionStep::isAnswered)
                .map(step -> step.answer().answeredAt())
                .max(Comparator.naturalOrder())
                .ifPresentOrElse(
                        lastAnswer -> sessions.complete(session.id(), lastAnswer),
                        () -> sessions.delete(session.id()));
    }

    private StudySession getSession(long id) {
        return sessions.findById(id).orElseThrow(() -> new NotFoundException("No study session with id " + id));
    }

    private static SessionStep requireOpen(List<SessionStep> steps, int position) {
        SessionStep step = steps.stream()
                .filter(candidate -> candidate.position() == position)
                .findFirst()
                .orElseThrow(() -> new NotFoundException("No question at position " + position));
        if (step.isAnswered()) {
            throw new BusinessRuleException(BusinessError.ANSWER_ALREADY_GIVEN);
        }
        if (step.itemId() == null) {
            throw new BusinessRuleException(BusinessError.ANSWER_WORD_GONE);
        }
        return step;
    }

    /** Time is measured here and not in the interface: from the previous answer or from the start. */
    private static int secondsSinceLastAnswer(StudySession session, List<SessionStep> steps, Instant now) {
        Instant previous = steps.stream()
                .filter(SessionStep::isAnswered)
                .map(step -> step.answer().answeredAt())
                .max(Comparator.naturalOrder())
                .orElse(session.startedAt());
        return Math.toIntExact(Duration.between(previous, now).toSeconds());
    }
}
