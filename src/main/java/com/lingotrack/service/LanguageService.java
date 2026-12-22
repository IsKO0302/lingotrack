package com.lingotrack.service;

import com.lingotrack.domain.Language;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.repository.LanguageRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class LanguageService {

    private final LanguageRepository languages;

    LanguageService(LanguageRepository languages) {
        this.languages = languages;
    }

    public List<Language> findAll() {
        return languages.findAll();
    }

    /** Returns the language or reports that the application does not support it. */
    public Language requireSupported(String code) {
        return languages.findByCode(code)
                .orElseThrow(() -> new BusinessRuleException(BusinessError.LANGUAGE_UNKNOWN));
    }
}
