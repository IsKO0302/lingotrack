package com.lingotrack.service;

import com.lingotrack.domain.CefrLevel;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.grammar.AnswerChecker;
import com.lingotrack.grammar.AttemptAnswer;
import com.lingotrack.grammar.CoursePlan;
import com.lingotrack.grammar.CourseState;
import com.lingotrack.grammar.GrammarAttempt;
import com.lingotrack.grammar.GrammarCourse;
import com.lingotrack.grammar.GrammarExercise;
import com.lingotrack.grammar.GrammarLesson;
import com.lingotrack.grammar.LessonProgress;
import com.lingotrack.grammar.PlacementResult;
import com.lingotrack.grammar.PlacementTest;
import com.lingotrack.grammar.Verdict;
import com.lingotrack.repository.GrammarProgressRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Grammar Academy of a track: where the user begins, the lessons, the practice and its results. The course is the one
 * of the language the track learns; the progress belongs to the track alone and never mixes with the vocabulary.
 */
@Service
public class GrammarService {

    private static final int MAX_ANSWER_LENGTH = 500;

    private final GrammarCatalog catalog;
    private final GrammarProgressRepository progress;
    private final LearningTrackService tracks;
    private final ProfileService profiles;
    private final Clock clock;

    GrammarService(GrammarCatalog catalog, GrammarProgressRepository progress, LearningTrackService tracks,
                   ProfileService profiles, Clock clock) {
        this.catalog = catalog;
        this.progress = progress;
        this.tracks = tracks;
        this.profiles = profiles;
        this.clock = clock;
    }

    public Optional<GrammarCourse> courseOf(long trackId) {
        return catalog.courseOf(tracks.get(trackId).details().languages().target());
    }

    public GrammarCourse requireCourse(long trackId) {
        return courseOf(trackId).orElseThrow(() -> new BusinessRuleException(BusinessError.GRAMMAR_UNAVAILABLE));
    }

    /** The language the lessons of this track are explained in: see {@link GrammarCourse#explanationLanguage}. */
    public String explanationLanguage(long trackId) {
        LearningTrack track = tracks.get(trackId);
        String shown = profiles.find()
                .map(profile -> profile.details().interfaceLanguage().name().toLowerCase(Locale.ROOT))
                .orElse("tr");
        return requireCourse(trackId).explanationLanguage(shown, track.details().languages().source());
    }

    public Optional<CourseState> state(long trackId) {
        return progress.findState(trackId);
    }

    /** "Start from zero" is the level A1. Choosing a level again keeps everything that was done. */
    @Transactional
    public CourseState begin(long trackId, CefrLevel level) {
        GrammarCourse course = requireCourse(trackId);
        Instant now = clock.instant();
        CourseState before = progress.findState(trackId).orElseGet(() -> new CourseState(trackId, course.language(),
                level, Optional.empty(), Optional.empty(), Optional.empty(), now));
        CoursePlan plan = new CoursePlan(course, level, progress.findProgress(trackId));
        CourseState state = before.startingAt(level, plan.next().map(GrammarLesson::id), now);
        progress.saveState(state);
        return state;
    }

    /** The plan from the level the user chose; from A1 before a choice. */
    public CoursePlan plan(long trackId) {
        GrammarCourse course = requireCourse(trackId);
        CefrLevel start = progress.findState(trackId).map(CourseState::startLevel).orElse(CefrLevel.A1);
        return new CoursePlan(course, start, progress.findProgress(trackId));
    }

    public GrammarLesson lesson(long trackId, String lessonId) {
        return requireCourse(trackId).lesson(lessonId)
                .orElseThrow(() -> new BusinessRuleException(BusinessError.GRAMMAR_LESSON_UNKNOWN));
    }

    /** Remembers the lesson as the last one opened, so the user finds it again after a restart. */
    @Transactional
    public void markOpened(long trackId, String lessonId) {
        lesson(trackId, lessonId);
        CourseState state = progress.findState(trackId).orElseGet(() -> begin(trackId, CefrLevel.A1));
        progress.saveState(state.opened(lessonId, clock.instant()));
    }

    /** The practice that was left unfinished, or a new one. */
    @Transactional
    public GrammarAttempt practise(long trackId, String lessonId) {
        GrammarCourse course = requireCourse(trackId);
        lesson(trackId, lessonId);
        return progress.findOpenAttempt(trackId, lessonId)
                .orElseGet(() -> progress.startAttempt(trackId, lessonId, course.version(), clock.instant()));
    }

    public Optional<GrammarAttempt> openAttempt(long trackId, String lessonId) {
        return progress.findOpenAttempt(trackId, lessonId);
    }

    public GrammarAttempt attempt(long attemptId) {
        return progress.findAttempt(attemptId).orElseThrow(() -> new BusinessRuleException(
                BusinessError.GRAMMAR_LESSON_UNKNOWN));
    }

    /** Checks and saves the answer at once. A second answer to the same exercise gets the first verdict back. */
    @Transactional
    public Verdict answer(long attemptId, String exerciseId, String given) {
        GrammarAttempt attempt = attempt(attemptId);
        if (attempt.isFinished()) {
            throw new BusinessRuleException(BusinessError.GRAMMAR_ATTEMPT_FINISHED);
        }
        GrammarCourse course = requireCourse(attempt.trackId());
        GrammarExercise exercise = lesson(attempt.trackId(), attempt.lessonId()).exercise(exerciseId)
                .orElseThrow(() -> new BusinessRuleException(BusinessError.ANSWER_INVALID));
        String text = given == null ? "" : given.strip();
        if (text.length() > MAX_ANSWER_LENGTH) {
            throw new BusinessRuleException(BusinessError.WORD_TEXT_TOO_LONG);
        }
        Optional<AttemptAnswer> earlier = attempt.answerTo(exerciseId);
        AttemptAnswer saved = earlier.orElseGet(() -> new AttemptAnswer(exerciseId, text,
                AnswerChecker.accepts(exercise, text, course.language()), clock.instant()));
        if (earlier.isEmpty()) {
            progress.saveAnswer(attemptId, saved);
        }
        return new Verdict(saved.correct(), saved.answer(), exercise.answers().getFirst(), exercise.why());
    }

    /**
     * Ends the practice: unanswered exercises count as wrong. The lesson progress and the next recommended lesson are
     * saved with it.
     */
    @Transactional
    public LessonProgress finish(long attemptId) {
        GrammarAttempt attempt = attempt(attemptId);
        long trackId = attempt.trackId();
        if (attempt.isFinished()) {
            return plan(trackId).of(lesson(trackId, attempt.lessonId()));
        }
        GrammarLesson lesson = lesson(trackId, attempt.lessonId());
        Instant now = clock.instant();
        int total = lesson.exercises().size();
        progress.finishAttempt(attemptId, attempt.correct(), total, now);
        LessonProgress updated = plan(trackId).of(lesson).after(attempt.correct(), total, now);
        progress.saveProgress(trackId, updated);
        CourseState state = progress.findState(trackId).orElseGet(() -> begin(trackId, CefrLevel.A1));
        progress.saveState(state.opened(lesson.id(), now).withNext(plan(trackId).next().map(GrammarLesson::id), now));
        return updated;
    }

    public List<GrammarExercise> placementQuestions(long trackId) {
        return PlacementTest.questions(requireCourse(trackId));
    }

    /**
     * Scores the placement test and keeps the result. The level is only recommended: the user decides with
     * {@link #begin}.
     *
     * @param answers exercise id → given answer
     */
    @Transactional
    public PlacementResult placement(long trackId, Map<String, String> answers) {
        GrammarCourse course = requireCourse(trackId);
        Map<String, Boolean> right = new HashMap<>();
        for (GrammarExercise question : PlacementTest.questions(course)) {
            right.put(question.id(), AnswerChecker.accepts(question, answers.get(question.id()), course.language()));
        }
        Instant now = clock.instant();
        PlacementResult result = PlacementTest.score(course, right, now);
        CourseState state = progress.findState(trackId).orElseGet(() -> new CourseState(trackId, course.language(),
                CefrLevel.A1, Optional.empty(), Optional.empty(), Optional.empty(), now));
        progress.saveState(state.withPlacement(result, now));
        return result;
    }

    /** Empty when the language of the track has no grammar course. */
    public Optional<GrammarSummary> summary(long trackId) {
        Optional<GrammarCourse> course = courseOf(trackId);
        if (course.isEmpty()) {
            return Optional.empty();
        }
        CoursePlan plan = plan(trackId);
        int done = (int) course.get().lessons().stream().filter(lesson -> plan.of(lesson).isCompleted()).count();
        return Optional.of(new GrammarSummary(course.get().language(), progress.findState(trackId).isPresent(),
                plan.currentLevel(), plan.percent(), done, course.get().lessons().size(), plan.next(),
                progress.findLastFinished(trackId).map(GrammarAttempt::finishedAt)));
    }
}
