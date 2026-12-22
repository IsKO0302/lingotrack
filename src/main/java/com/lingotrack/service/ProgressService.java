package com.lingotrack.service;

import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.LeitnerShelf;
import com.lingotrack.learning.DayActivity;
import com.lingotrack.learning.SessionOverview;
import com.lingotrack.learning.StudyStreak;
import com.lingotrack.repository.ProgressRepository;
import com.lingotrack.review.ReviewSchedule;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Statistics. The database counts, this class only decides where a day begins and ends. */
@Service
@Transactional(readOnly = true)
public class ProgressService {

    private static final int WEEK = 7;
    private static final int LAST_SESSIONS = 5;

    /** Used for the estimate until there are real answers. */
    private static final double USUAL_ANSWER_SECONDS = 10;

    private final ProgressRepository progress;
    private final LearningTrackService tracks;
    private final Clock clock;

    ProgressService(ProgressRepository progress, LearningTrackService tracks, Clock clock) {
        this.progress = progress;
        this.tracks = tracks;
        this.clock = clock;
    }

    /** All tracks with their numbers, the oldest first. */
    public List<TrackOverview> getTracks() {
        return tracks.findAll().stream().map(this::overviewOf).toList();
    }

    public Dashboard getDashboard(long trackId) {
        LocalDate today = now().toLocalDate();
        return new Dashboard(
                overviewOf(tracks.get(trackId)),
                StudyStreak.count(progress.findStudyDays(), today),
                progress.findQuizAccuracy(trackId),
                progress.countCompletedSessions(trackId),
                lastWeek(trackId, today),
                progress.findLastSessions(trackId, LAST_SESSIONS));
    }

    public LeitnerShelf getShelf(long trackId) {
        return progress.findShelf(tracks.get(trackId).id());
    }

    /** "Category id → words". Categories without words are missing. */
    public Map<Long, Integer> countWordsByCategory(long trackId) {
        return progress.countWordsByCategory(tracks.get(trackId).id());
    }

    /** Finished sessions, the latest first. */
    public List<SessionOverview> getHistory(long trackId, int limit) {
        return progress.findLastSessions(tracks.get(trackId).id(), limit);
    }

    public ReviewPlan getReviewPlan(long trackId) {
        LearningTrack track = tracks.get(trackId);
        ReviewSchedule schedule = scheduleOf(trackId);
        int newWords = Math.min(countNewWordsLeft(track), progress.countWords(trackId).fresh());
        double seconds = progress.findAverageAnswerSeconds(trackId).orElse(USUAL_ANSWER_SECONDS);
        int minutes = (int) Math.ceil((schedule.untilTonight() + newWords) * seconds / 60);
        return new ReviewPlan(schedule, newWords, minutes);
    }

    /** How many new words the daily limit still allows today. */
    int countNewWordsLeft(LearningTrack track) {
        ZonedDateTime now = now();
        Instant startOfDay = now.toLocalDate().atStartOfDay(now.getZone()).toInstant();
        int metToday = progress.countIntroducedSince(track.id(), startOfDay);
        return Math.max(0, track.details().goals().dailyNewWords() - metToday);
    }

    private TrackOverview overviewOf(LearningTrack track) {
        LocalDate today = now().toLocalDate();
        int answeredToday = progress.countAnswersByDay(track.id(), today).getOrDefault(today, 0);
        return new TrackOverview(
                track, progress.countWords(track.id()), scheduleOf(track.id()).ready(), answeredToday);
    }

    private ReviewSchedule scheduleOf(long trackId) {
        ZonedDateTime now = now();
        return ReviewSchedule.of(progress.findDueDates(trackId, ReviewSchedule.horizon(now)), now);
    }

    /** Days without answers are shown too. */
    private List<DayActivity> lastWeek(long trackId, LocalDate today) {
        LocalDate firstDay = today.minusDays(WEEK - 1);
        Map<LocalDate, Integer> answers = progress.countAnswersByDay(trackId, firstDay);
        return IntStream.range(0, WEEK)
                .mapToObj(firstDay::plusDays)
                .map(day -> new DayActivity(day, answers.getOrDefault(day, 0)))
                .toList();
    }

    private ZonedDateTime now() {
        return ZonedDateTime.now(clock);
    }
}
