package com.lingotrack.repository;

import com.lingotrack.domain.AppProfile;
import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcProfileRepository implements ProfileRepository {

    /** The application is local and has one user, so the profile always has this id. */
    static final long PROFILE_ID = 1;

    private static final RowMapper<AppProfile> TO_PROFILE = (row, number) -> new AppProfile(
            new ProfileDetails(
                    row.getString("display_name"),
                    row.getString("native_language_code"),
                    Theme.valueOf(row.getString("theme")),
                    InterfaceLanguage.valueOf(row.getString("interface_language")),
                    row.getBoolean("reduced_motion")),
            Instant.parse(row.getString("created_at")));

    private final JdbcClient jdbc;

    JdbcProfileRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<AppProfile> find() {
        return jdbc.sql("""
                SELECT display_name, native_language_code, theme, interface_language, reduced_motion, created_at
                FROM app_profile
                """)
                .query(TO_PROFILE)
                .optional();
    }

    @Override
    public void insert(AppProfile profile) {
        jdbc.sql("""
                INSERT INTO app_profile (id, display_name, native_language_code, theme, interface_language, reduced_motion,
                                         created_at)
                VALUES (:id, :name, :language, :theme, :interfaceLanguage, :reducedMotion, :createdAt)
                """)
                .param("id", PROFILE_ID)
                .param("name", profile.details().displayName())
                .param("language", profile.details().nativeLanguage())
                .param("theme", profile.details().theme().name())
                .param("interfaceLanguage", profile.details().interfaceLanguage().name())
                .param("reducedMotion", profile.details().reducedMotion())
                .param("createdAt", profile.createdAt().toString())
                .update();
    }

    @Override
    public void update(AppProfile profile) {
        jdbc.sql("""
                UPDATE app_profile
                SET display_name = :name, native_language_code = :language, theme = :theme,
                    interface_language = :interfaceLanguage, reduced_motion = :reducedMotion
                WHERE id = :id
                """)
                .param("name", profile.details().displayName())
                .param("language", profile.details().nativeLanguage())
                .param("theme", profile.details().theme().name())
                .param("interfaceLanguage", profile.details().interfaceLanguage().name())
                .param("reducedMotion", profile.details().reducedMotion())
                .param("id", PROFILE_ID)
                .update();
    }
}
