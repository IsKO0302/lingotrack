package com.lingotrack.repository;

import com.lingotrack.domain.Language;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcLanguageRepository implements LanguageRepository {

    private static final RowMapper<Language> TO_LANGUAGE = (row, number) -> new Language(
            row.getString("code"), row.getString("name_tr"), row.getString("native_name"));

    private final JdbcClient jdbc;

    JdbcLanguageRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Language> findAll() {
        return jdbc.sql("SELECT code, name_tr, native_name FROM languages ORDER BY name_tr COLLATE LINGO")
                .query(TO_LANGUAGE)
                .list();
    }

    @Override
    public Optional<Language> findByCode(String code) {
        return jdbc.sql("SELECT code, name_tr, native_name FROM languages WHERE code = :code")
                .param("code", code)
                .query(TO_LANGUAGE)
                .optional();
    }
}
