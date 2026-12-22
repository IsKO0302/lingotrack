package com.lingotrack.repository;

import com.lingotrack.domain.CefrLevel;
import com.lingotrack.grammar.AttemptAnswer;
import com.lingotrack.grammar.CourseState;
import com.lingotrack.grammar.GrammarAttempt;
import com.lingotrack.grammar.LessonProgress;
import com.lingotrack.grammar.PlacementResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
class JdbcGrammarProgressRepository implements GrammarProgressRepository {

    private static final String SELECT_ATTEMPT = """
            SELECT id, track_id, lesson_id, content_version, started_at, finished_at FROM grammar_attempts
            """;

    private final JdbcClient jdbc;

    JdbcGrammarProgressRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<CourseState> findState(long trackId) {
        return jdbc.sql("SELECT * FROM grammar_course_state WHERE track_id = :track")
                .param("track", trackId)
                .query(JdbcGrammarProgressRepository::toState)
                .optional();
    }

    @Override
    public void saveState(CourseState state) {
        Optional<PlacementResult> placement = state.placement();
        jdbc.sql("""
                INSERT INTO grammar_course_state (track_id, course_language, start_level, placement_level,
                                                  placement_correct, placement_total, placement_at, last_lesson_id,
                                                  next_lesson_id, updated_at)
                VALUES (:track, :language, :start, :placementLevel, :placementCorrect, :placementTotal, :placementAt,
                        :last, :next, :updated)
                ON CONFLICT (track_id) DO UPDATE SET
                    course_language = excluded.course_language, start_level = excluded.start_level,
                    placement_level = excluded.placement_level, placement_correct = excluded.placement_correct,
                    placement_total = excluded.placement_total, placement_at = excluded.placement_at,
                    last_lesson_id = excluded.last_lesson_id, next_lesson_id = excluded.next_lesson_id,
                    updated_at = excluded.updated_at
                """)
                .param("track", state.trackId())
                .param("language", state.courseLanguage())
                .param("start", state.startLevel().name())
                .param("placementLevel", placement.map(result -> result.recommended().name()).orElse(null))
                .param("placementCorrect", placement.map(PlacementResult::correct).orElse(null))
                .param("placementTotal", placement.map(PlacementResult::total).orElse(null))
                .param("placementAt", placement.map(result -> result.takenAt().toString()).orElse(null))
                .param("last", state.lastLesson().orElse(null))
                .param("next", state.nextLesson().orElse(null))
                .param("updated", state.updatedAt().toString())
                .update();
    }

    @Override
    public Map<String, LessonProgress> findProgress(long trackId) {
        return jdbc.sql("SELECT * FROM grammar_lesson_progress WHERE track_id = :track")
                .param("track", trackId)
                .query(JdbcGrammarProgressRepository::toProgress)
                .list().stream()
                .collect(Collectors.toUnmodifiableMap(LessonProgress::lessonId, Function.identity()));
    }

    @Override
    public void saveProgress(long trackId, LessonProgress progress) {
        jdbc.sql("""
                INSERT INTO grammar_lesson_progress (track_id, lesson_id, attempts, best_correct, best_total,
                                                     last_correct, last_total, completed_at, last_attempt_at)
                VALUES (:track, :lesson, :attempts, :bestCorrect, :bestTotal, :lastCorrect, :lastTotal, :completed,
                        :lastAttempt)
                ON CONFLICT (track_id, lesson_id) DO UPDATE SET
                    attempts = excluded.attempts, best_correct = excluded.best_correct,
                    best_total = excluded.best_total, last_correct = excluded.last_correct,
                    last_total = excluded.last_total, completed_at = excluded.completed_at,
                    last_attempt_at = excluded.last_attempt_at
                """)
                .param("track", trackId)
                .param("lesson", progress.lessonId())
                .param("attempts", progress.attempts())
                .param("bestCorrect", progress.bestCorrect())
                .param("bestTotal", progress.bestTotal())
                .param("lastCorrect", progress.lastCorrect())
                .param("lastTotal", progress.lastTotal())
                .param("completed", text(progress.completedAt()))
                .param("lastAttempt", text(progress.lastAttemptAt()))
                .update();
    }

    @Override
    public GrammarAttempt startAttempt(long trackId, String lessonId, int contentVersion, Instant startedAt) {
        KeyHolder generated = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO grammar_attempts (track_id, lesson_id, content_version, started_at)
                VALUES (:track, :lesson, :version, :started)
                """)
                .param("track", trackId)
                .param("lesson", lessonId)
                .param("version", contentVersion)
                .param("started", startedAt.toString())
                .update(generated);
        return new GrammarAttempt(generated.getKey().longValue(), trackId, lessonId, contentVersion, startedAt, null,
                List.of());
    }

    @Override
    public Optional<GrammarAttempt> findAttempt(long id) {
        return attempt(SELECT_ATTEMPT + "WHERE id = :id", Map.of("id", id));
    }

    @Override
    public Optional<GrammarAttempt> findOpenAttempt(long trackId, String lessonId) {
        return attempt(SELECT_ATTEMPT + """
                WHERE track_id = :track AND lesson_id = :lesson AND finished_at IS NULL
                ORDER BY id DESC LIMIT 1
                """, Map.of("track", trackId, "lesson", lessonId));
    }

    @Override
    public Optional<GrammarAttempt> findLastFinished(long trackId) {
        return attempt(SELECT_ATTEMPT + """
                WHERE track_id = :track AND finished_at IS NOT NULL ORDER BY finished_at DESC, id DESC LIMIT 1
                """, Map.of("track", trackId));
    }

    private Optional<GrammarAttempt> attempt(String sql, Map<String, ?> params) {
        record Head(long id, long track, String lesson, int version, Instant started, Instant finished) {
        }
        return jdbc.sql(sql).params(params)
                .query((row, number) -> new Head(row.getLong("id"), row.getLong("track_id"),
                        row.getString("lesson_id"), row.getInt("content_version"),
                        Instant.parse(row.getString("started_at")), instant(row.getString("finished_at"))))
                .optional()
                .map(head -> new GrammarAttempt(head.id(), head.track(), head.lesson(), head.version(), head.started(),
                        head.finished(), answers(head.id())));
    }

    private List<AttemptAnswer> answers(long attemptId) {
        return jdbc.sql("SELECT * FROM grammar_answers WHERE attempt_id = :attempt ORDER BY answered_at, rowid")
                .param("attempt", attemptId)
                .query((row, number) -> new AttemptAnswer(row.getString("exercise_id"), row.getString("answer"),
                        row.getInt("is_correct") == 1, Instant.parse(row.getString("answered_at"))))
                .list();
    }

    @Override
    public boolean saveAnswer(long attemptId, AttemptAnswer answer) {
        return jdbc.sql("""
                INSERT INTO grammar_answers (attempt_id, exercise_id, answer, is_correct, answered_at)
                VALUES (:attempt, :exercise, :answer, :correct, :answered)
                ON CONFLICT (attempt_id, exercise_id) DO NOTHING
                """)
                .param("attempt", attemptId)
                .param("exercise", answer.exerciseId())
                .param("answer", answer.answer())
                .param("correct", answer.correct() ? 1 : 0)
                .param("answered", answer.answeredAt().toString())
                .update() == 1;
    }

    @Override
    public void finishAttempt(long attemptId, int correct, int total, Instant finishedAt) {
        jdbc.sql("""
                UPDATE grammar_attempts SET finished_at = :finished, correct = :correct, total = :total
                WHERE id = :id AND finished_at IS NULL
                """)
                .param("id", attemptId)
                .param("finished", finishedAt.toString())
                .param("correct", correct)
                .param("total", total)
                .update();
    }

    private static CourseState toState(ResultSet row, int number) throws SQLException {
        String placementLevel = row.getString("placement_level");
        Optional<PlacementResult> placement = placementLevel == null ? Optional.empty()
                : Optional.of(new PlacementResult(CefrLevel.valueOf(placementLevel), row.getInt("placement_correct"),
                        row.getInt("placement_total"), Instant.parse(row.getString("placement_at"))));
        return new CourseState(row.getLong("track_id"), row.getString("course_language"),
                CefrLevel.valueOf(row.getString("start_level")), placement,
                Optional.ofNullable(row.getString("last_lesson_id")), Optional.ofNullable(row.getString("next_lesson_id")),
                Instant.parse(row.getString("updated_at")));
    }

    private static LessonProgress toProgress(ResultSet row, int number) throws SQLException {
        return new LessonProgress(row.getString("lesson_id"), row.getInt("attempts"), row.getInt("best_correct"),
                row.getInt("best_total"), row.getInt("last_correct"), row.getInt("last_total"),
                instant(row.getString("completed_at")), instant(row.getString("last_attempt_at")));
    }

    private static Instant instant(String text) {
        return text == null ? null : Instant.parse(text);
    }

    private static String text(Instant instant) {
        return instant == null ? null : instant.toString();
    }
}
