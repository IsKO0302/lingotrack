package com.lingotrack.repository;

import com.lingotrack.learning.Direction;
import com.lingotrack.learning.GivenAnswer;
import com.lingotrack.learning.Question;
import com.lingotrack.learning.QuestionContent;
import com.lingotrack.learning.QuestionType;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.learning.SessionType;
import com.lingotrack.learning.StudySession;
import com.lingotrack.review.Rating;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class JdbcStudySessionRepository implements StudySessionRepository {

    private static final String SELECT_SESSION =
            "SELECT id, track_id, session_type, started_at, completed_at FROM study_sessions ";

    private final JdbcClient jdbc;

    JdbcStudySessionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public StudySession insert(long trackId, SessionType type, List<Question> questions, Instant startedAt) {
        KeyHolder generated = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO study_sessions (track_id, session_type, started_at) VALUES (:track, :type, :startedAt)")
                .param("track", trackId)
                .param("type", type.name())
                .param("startedAt", startedAt.toString())
                .update(generated);
        long id = generated.getKey().longValue();
        for (int i = 0; i < questions.size(); i++) {
            insertQuestion(id, i + 1, questions.get(i));
        }
        return new StudySession(id, trackId, type, startedAt, null);
    }

    private void insertQuestion(long sessionId, int position, Question question) {
        QuestionContent content = question.content();
        // SQLite turns the list into a JSON array by itself
        String options = content.options().isEmpty() ? "NULL" : "json_array(:options)";
        JdbcClient.StatementSpec statement = jdbc.sql("""
                INSERT INTO session_answers (session_id, vocabulary_item_id, position, question_type, direction,
                                             prompt, prompt_detail, expected_answer, options_json)
                VALUES (:session, :item, :position, :type, :direction, :prompt, :detail, :expected, %s)
                """.formatted(options))
                .param("session", sessionId)
                .param("item", question.item().id())
                .param("position", position)
                .param("type", question.type().name())
                .param("direction", content.direction().name())
                .param("prompt", content.prompt())
                .param("detail", content.promptDetail())
                .param("expected", content.expectedAnswer());
        (content.options().isEmpty() ? statement : statement.param("options", content.options())).update();
    }

    @Override
    public Optional<StudySession> findById(long id) {
        return jdbc.sql(SELECT_SESSION + "WHERE id = :id")
                .param("id", id)
                .query(JdbcStudySessionRepository::toSession)
                .optional();
    }

    @Override
    public List<StudySession> findRunning() {
        return jdbc.sql(SELECT_SESSION + "WHERE completed_at IS NULL ORDER BY id")
                .query(JdbcStudySessionRepository::toSession)
                .list();
    }

    @Override
    public List<SessionStep> findSteps(long sessionId) {
        Map<Integer, List<String>> options = findOptions(sessionId);
        return jdbc.sql("SELECT * FROM session_answers WHERE session_id = :session ORDER BY position")
                .param("session", sessionId)
                .query((row, number) -> toStep(row, options.getOrDefault(row.getInt("position"), List.of())))
                .list();
    }

    private Map<Integer, List<String>> findOptions(long sessionId) {
        record Option(int position, String text) {
        }
        return jdbc.sql("""
                SELECT question.position, option.value AS text
                FROM session_answers question, json_each(question.options_json) option
                WHERE question.session_id = :session
                ORDER BY question.position, option.key
                """)
                .param("session", sessionId)
                .query((row, number) -> new Option(row.getInt("position"), row.getString("text")))
                .list().stream()
                .collect(Collectors.groupingBy(Option::position, Collectors.mapping(Option::text, Collectors.toList())));
    }

    @Override
    public boolean saveAnswer(long sessionId, int position, GivenAnswer answer) {
        int updated = jdbc.sql("""
                UPDATE session_answers
                SET given_answer = :text, is_correct = :correct, rating = :rating, box_before = :boxBefore,
                    box_after = :boxAfter, duration_seconds = :seconds, answered_at = :answeredAt,
                    answered_on = :answeredOn
                WHERE session_id = :session AND position = :position AND answered_at IS NULL
                """)
                .param("text", answer.text())
                .param("correct", answer.rating().isCorrect() ? 1 : 0)
                .param("rating", answer.rating().name())
                .param("boxBefore", answer.boxBefore())
                .param("boxAfter", answer.boxAfter())
                .param("seconds", answer.seconds())
                .param("answeredAt", answer.answeredAt().toString())
                .param("answeredOn", answer.answeredOn().toString())
                .param("session", sessionId)
                .param("position", position)
                .update();
        return updated == 1;
    }

    @Override
    public void detachOpenQuestions(long itemId) {
        jdbc.sql("""
                UPDATE session_answers SET vocabulary_item_id = NULL
                WHERE vocabulary_item_id = :item AND answered_at IS NULL
                """)
                .param("item", itemId)
                .update();
    }

    @Override
    public void complete(long id, Instant completedAt) {
        jdbc.sql("UPDATE study_sessions SET completed_at = :completedAt WHERE id = :id AND completed_at IS NULL")
                .param("completedAt", completedAt.toString())
                .param("id", id)
                .update();
    }

    @Override
    public void delete(long id) {
        jdbc.sql("DELETE FROM study_sessions WHERE id = :id").param("id", id).update();
    }

    @Override
    public Set<Long> findLastMistakes(long trackId) {
        return jdbc.sql("""
                SELECT DISTINCT vocabulary_item_id
                FROM session_answers
                WHERE is_correct = 0 AND vocabulary_item_id IS NOT NULL
                  AND session_id = (SELECT MAX(id) FROM study_sessions
                                    WHERE track_id = :track AND completed_at IS NOT NULL)
                """)
                .param("track", trackId)
                .query(Long.class)
                .set();
    }

    private static StudySession toSession(ResultSet row, int number) throws SQLException {
        return new StudySession(
                row.getLong("id"),
                row.getLong("track_id"),
                SessionType.valueOf(row.getString("session_type")),
                Instant.parse(row.getString("started_at")),
                momentOrNull(row.getString("completed_at")));
    }

    private static SessionStep toStep(ResultSet row, List<String> options) throws SQLException {
        QuestionContent content = new QuestionContent(
                Direction.valueOf(row.getString("direction")),
                row.getString("prompt"),
                row.getString("prompt_detail"),
                row.getString("expected_answer"),
                options);
        long item = row.getLong("vocabulary_item_id");
        Long itemId = row.wasNull() ? null : item;
        return new SessionStep(
                row.getInt("position"), itemId, QuestionType.valueOf(row.getString("question_type")), content,
                toAnswer(row));
    }

    private static GivenAnswer toAnswer(ResultSet row) throws SQLException {
        Instant answeredAt = momentOrNull(row.getString("answered_at"));
        if (answeredAt == null) {
            return null;
        }
        return new GivenAnswer(
                row.getString("given_answer"),
                Rating.valueOf(row.getString("rating")),
                row.getInt("box_before"),
                row.getInt("box_after"),
                row.getInt("duration_seconds"),
                answeredAt,
                LocalDate.parse(row.getString("answered_on")));
    }

    private static Instant momentOrNull(String text) {
        return text == null ? null : Instant.parse(text);
    }
}
