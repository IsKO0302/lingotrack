package com.lingotrack.repository;

import com.lingotrack.domain.LearningStatus;
import com.lingotrack.domain.LeitnerShelf;
import com.lingotrack.domain.WordCounts;
import com.lingotrack.learning.Accuracy;
import com.lingotrack.learning.DayActivity;
import com.lingotrack.learning.SessionOverview;
import com.lingotrack.learning.SessionType;
import com.lingotrack.learning.StudySession;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcProgressRepository implements ProgressRepository {

    private final JdbcClient jdbc;

    JdbcProgressRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public WordCounts countWords(long trackId) {
        record Row(LearningStatus status, int words) {
        }
        return WordCounts.of(jdbc.sql("""
                SELECT status, COUNT(*) AS words FROM vocabulary_overview WHERE track_id = :track GROUP BY status
                """)
                .param("track", trackId)
                .query((row, number) -> new Row(LearningStatus.valueOf(row.getString("status")), row.getInt("words")))
                .list().stream()
                .collect(Collectors.toMap(Row::status, Row::words)));
    }

    @Override
    public LeitnerShelf findShelf(long trackId) {
        Map<Integer, Integer> wordsByBox = countWordsBy("box", "introduced_at IS NOT NULL", trackId).entrySet().stream()
                .collect(Collectors.toMap(entry -> entry.getKey().intValue(), Map.Entry::getValue));
        return LeitnerShelf.of(countWords(trackId).fresh(), wordsByBox);
    }

    @Override
    public Map<Long, Integer> countWordsByCategory(long trackId) {
        return countWordsBy("category_id", "category_id IS NOT NULL", trackId);
    }

    /** Both texts come from this class, never from the user. */
    private Map<Long, Integer> countWordsBy(String column, String condition, long trackId) {
        record Row(long group, int words) {
        }
        return jdbc.sql("""
                SELECT %1$s AS word_group, COUNT(*) AS words FROM vocabulary_overview
                WHERE track_id = :track AND archived_at IS NULL AND %2$s GROUP BY %1$s
                """.formatted(column, condition))
                .param("track", trackId)
                .query((row, number) -> new Row(row.getLong("word_group"), row.getInt("words")))
                .list().stream()
                .collect(Collectors.toUnmodifiableMap(Row::group, Row::words));
    }

    @Override
    public List<Instant> findDueDates(long trackId, Instant before) {
        return jdbc.sql("""
                SELECT due_at FROM vocabulary_overview
                WHERE track_id = :track AND archived_at IS NULL AND introduced_at IS NOT NULL AND due_at < :before
                """)
                .param("track", trackId)
                .param("before", before.toString())
                .query((row, number) -> Instant.parse(row.getString("due_at")))
                .list();
    }

    @Override
    public int countIntroducedSince(long trackId, Instant moment) {
        return jdbc.sql("""
                SELECT COUNT(*) FROM vocabulary_overview
                WHERE track_id = :track AND introduced_at >= :moment
                """)
                .param("track", trackId)
                .param("moment", moment.toString())
                .query(Integer.class)
                .single();
    }

    @Override
    public Map<LocalDate, Integer> countAnswersByDay(long trackId, LocalDate from) {
        return jdbc.sql("""
                SELECT answer.answered_on AS day, COUNT(*) AS answers
                FROM session_answers answer JOIN study_sessions session ON session.id = answer.session_id
                WHERE session.track_id = :track AND answer.answered_on >= :from
                GROUP BY answer.answered_on
                """)
                .param("track", trackId)
                .param("from", from.toString())
                .query((row, number) -> new DayActivity(LocalDate.parse(row.getString("day")), row.getInt("answers")))
                .list().stream()
                .collect(Collectors.toUnmodifiableMap(DayActivity::day, DayActivity::answers));
    }

    @Override
    public Set<LocalDate> findStudyDays() {
        return jdbc.sql("SELECT DISTINCT answered_on FROM session_answers WHERE answered_on IS NOT NULL")
                .query((row, number) -> LocalDate.parse(row.getString("answered_on")))
                .set();
    }

    @Override
    public Accuracy findQuizAccuracy(long trackId) {
        return jdbc.sql("""
                SELECT COUNT(answer.is_correct) AS answered, COALESCE(SUM(answer.is_correct), 0) AS correct
                FROM session_answers answer JOIN study_sessions session ON session.id = answer.session_id
                WHERE session.track_id = :track AND session.session_type = 'QUIZ'
                """)
                .param("track", trackId)
                .query((row, number) -> new Accuracy(row.getInt("answered"), row.getInt("correct")))
                .single();
    }

    @Override
    public OptionalDouble findAverageAnswerSeconds(long trackId) {
        return jdbc.sql("""
                SELECT AVG(answer.duration_seconds) AS seconds
                FROM session_answers answer JOIN study_sessions session ON session.id = answer.session_id
                WHERE session.track_id = :track
                """)
                .param("track", trackId)
                .query((row, number) -> {
                    double seconds = row.getDouble("seconds");
                    return row.wasNull() ? OptionalDouble.empty() : OptionalDouble.of(seconds);
                })
                .single();
    }

    @Override
    public int countCompletedSessions(long trackId) {
        return jdbc.sql("SELECT COUNT(*) FROM study_sessions WHERE track_id = :track AND completed_at IS NOT NULL")
                .param("track", trackId)
                .query(Integer.class)
                .single();
    }

    @Override
    public List<SessionOverview> findLastSessions(long trackId, int limit) {
        return jdbc.sql("""
                SELECT session.id, session.track_id, session.session_type, session.started_at, session.completed_at,
                       COUNT(answer.is_correct) AS answered, COALESCE(SUM(answer.is_correct), 0) AS correct
                FROM study_sessions session LEFT JOIN session_answers answer ON answer.session_id = session.id
                WHERE session.track_id = :track AND session.completed_at IS NOT NULL
                GROUP BY session.id
                ORDER BY session.id DESC
                LIMIT :limit
                """)
                .param("track", trackId)
                .param("limit", limit)
                .query((row, number) -> new SessionOverview(
                        new StudySession(
                                row.getLong("id"),
                                row.getLong("track_id"),
                                SessionType.valueOf(row.getString("session_type")),
                                Instant.parse(row.getString("started_at")),
                                Instant.parse(row.getString("completed_at"))),
                        row.getInt("answered"),
                        row.getInt("correct")))
                .list();
    }
}
