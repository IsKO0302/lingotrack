package com.lingotrack.repository;

import com.lingotrack.domain.Language;
import java.util.List;
import java.util.Optional;

public interface LanguageRepository {

    /** All languages in Turkish alphabetical order. */
    List<Language> findAll();

    Optional<Language> findByCode(String code);
}
