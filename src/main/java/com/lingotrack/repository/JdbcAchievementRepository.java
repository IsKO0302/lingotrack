package com.lingotrack.repository;

import com.lingotrack.domain.Achievement;
import com.lingotrack.domain.AchievementMetric;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcAchievementRepository implements AchievementRepository {

    private final JdbcClient jdbc;

    JdbcAchievementRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Achievement> findAll() {
        return jdbc.sql("SELECT code, metric, threshold FROM achievements ORDER BY rowid")
                .query((row, number) -> new Achievement(
                        row.getString("code"),
                        AchievementMetric.valueOf(row.getString("metric")),
                        row.getInt("threshold")))
                .list();
    }

    @Override
    public Map<String, Instant> findEarned() {
        record Row(String code, Instant earnedAt) {
        }
        return jdbc.sql("SELECT achievement_code, earned_at FROM earned_achievements WHERE profile_id = :profile")
                .param("profile", JdbcProfileRepository.PROFILE_ID)
                .query((row, number) -> new Row(
                        row.getString("achievement_code"), Instant.parse(row.getString("earned_at"))))
                .list().stream()
                .collect(Collectors.toUnmodifiableMap(Row::code, Row::earnedAt));
    }

    @Override
    public void insertEarned(String code, Instant moment) {
        jdbc.sql("""
                INSERT INTO earned_achievements (achievement_code, profile_id, earned_at)
                VALUES (:code, :profile, :moment)
                """)
                .param("code", code)
                .param("profile", JdbcProfileRepository.PROFILE_ID)
                .param("moment", moment.toString())
                .update();
    }

    @Override
    public int count(AchievementMetric metric) {
        String query = switch (metric) {
            case WORDS -> "SELECT COUNT(*) FROM review_progress WHERE introduced_at IS NOT NULL";
            case MASTERED -> "SELECT COUNT(*) FROM review_progress WHERE mastered_at IS NOT NULL";
            case SESSIONS -> "SELECT COUNT(*) FROM study_sessions WHERE completed_at IS NOT NULL";
            case REVIEWS -> "SELECT COUNT(*) FROM session_answers WHERE answered_at IS NOT NULL";
            case STREAK -> throw new IllegalArgumentException("STREAK is not a simple count");
        };
        return jdbc.sql(query).query(Integer.class).single();
    }
}
