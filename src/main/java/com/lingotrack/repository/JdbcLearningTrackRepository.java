package com.lingotrack.repository;

import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.core.simple.JdbcClient.StatementSpec;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class JdbcLearningTrackRepository implements LearningTrackRepository {

    private static final String SELECT = """
            SELECT id, source_language_code, target_language_code, name, description,
                   daily_goal, daily_new_limit, is_active, created_at, archived_at
            FROM learning_tracks
            """;

    private final JdbcClient jdbc;

    JdbcLearningTrackRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<LearningTrack> findAll() {
        return jdbc.sql(SELECT + "ORDER BY created_at, id")
                .query(JdbcLearningTrackRepository::toTrack)
                .list();
    }

    @Override
    public Optional<LearningTrack> findById(long id) {
        return jdbc.sql(SELECT + "WHERE id = :id")
                .param("id", id)
                .query(JdbcLearningTrackRepository::toTrack)
                .optional();
    }

    @Override
    public Optional<LearningTrack> findActive() {
        return jdbc.sql(SELECT + "WHERE is_active = 1")
                .query(JdbcLearningTrackRepository::toTrack)
                .optional();
    }

    @Override
    public Optional<LearningTrack> findByLanguages(LanguagePair languages) {
        return jdbc.sql(SELECT + "WHERE source_language_code = :source AND target_language_code = :target")
                .param("source", languages.source())
                .param("target", languages.target())
                .query(JdbcLearningTrackRepository::toTrack)
                .optional();
    }

    @Override
    public boolean isEmpty(long id) {
        return jdbc.sql("""
                SELECT NOT EXISTS (SELECT 1 FROM vocabulary_items WHERE track_id = :id)
                   AND NOT EXISTS (SELECT 1 FROM study_sessions session
                                   JOIN session_answers answer ON answer.session_id = session.id
                                   WHERE session.track_id = :id AND answer.answered_at IS NOT NULL)
                   AND NOT EXISTS (SELECT 1 FROM grammar_attempts WHERE track_id = :id)
                """)
                .param("id", id)
                .query(Boolean.class)
                .single();
    }

    @Override
    public LearningTrack insertActive(TrackDetails details, Instant createdAt) {
        KeyHolder generated = new GeneratedKeyHolder();
        withDetails(jdbc.sql("""
                INSERT INTO learning_tracks (profile_id, source_language_code, target_language_code, name,
                                             description, daily_goal, daily_new_limit, is_active, created_at)
                VALUES (:profileId, :source, :target, :name, :description, :goal, :newLimit, 1, :createdAt)
                """), details)
                .param("profileId", JdbcProfileRepository.PROFILE_ID)
                .param("createdAt", createdAt.toString())
                .update(generated);
        return new LearningTrack(generated.getKey().longValue(), details, true, createdAt, null);
    }

    @Override
    public void update(LearningTrack track) {
        withDetails(jdbc.sql("""
                UPDATE learning_tracks
                SET source_language_code = :source, target_language_code = :target, name = :name,
                    description = :description, daily_goal = :goal, daily_new_limit = :newLimit,
                    is_active = :active, archived_at = :archivedAt
                WHERE id = :id
                """), track.details())
                .param("active", track.active() ? 1 : 0)
                .param("archivedAt", track.isArchived() ? track.archivedAt().toString() : null)
                .param("id", track.id())
                .update();
    }

    @Override
    @Transactional
    public void delete(long id) {
        jdbc.sql("""
                DELETE FROM study_sessions
                WHERE track_id = :id
                  AND id NOT IN (SELECT session_id FROM session_answers WHERE answered_at IS NOT NULL)
                """).param("id", id).update();
        jdbc.sql("DELETE FROM learning_tracks WHERE id = :id").param("id", id).update();
    }

    /** The same columns are written when a track is created and when it is changed. */
    private static StatementSpec withDetails(StatementSpec statement, TrackDetails details) {
        return statement
                .param("source", details.languages().source())
                .param("target", details.languages().target())
                .param("name", details.name())
                .param("description", details.description())
                .param("goal", details.goals().dailyAnswers())
                .param("newLimit", details.goals().dailyNewWords());
    }

    private static LearningTrack toTrack(ResultSet row, int number) throws SQLException {
        TrackDetails details = new TrackDetails(
                row.getString("name"),
                row.getString("description"),
                new LanguagePair(row.getString("source_language_code"), row.getString("target_language_code")),
                new TrackGoals(row.getInt("daily_goal"), row.getInt("daily_new_limit")));
        String archivedAt = row.getString("archived_at");
        return new LearningTrack(
                row.getLong("id"),
                details,
                row.getBoolean("is_active"),
                Instant.parse(row.getString("created_at")),
                archivedAt == null ? null : Instant.parse(archivedAt));
    }
}
