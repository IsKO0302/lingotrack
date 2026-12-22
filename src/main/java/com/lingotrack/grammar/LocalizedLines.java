package com.lingotrack.grammar;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Several paragraphs or steps written in several languages. Every language has the same number of lines. */
public record LocalizedLines(Map<String, List<String>> byLanguage) {

    public LocalizedLines {
        byLanguage = byLanguage.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));
        if (byLanguage.isEmpty() || byLanguage.values().stream()
                .anyMatch(lines -> lines.isEmpty() || lines.stream().anyMatch(String::isBlank))) {
            throw new IllegalArgumentException("Lines need at least one language and no empty line: " + byLanguage);
        }
        if (byLanguage.values().stream().map(List::size).distinct().count() > 1) {
            throw new IllegalArgumentException("Every language needs the same number of lines: " + byLanguage);
        }
    }

    public boolean has(String language) {
        return byLanguage.containsKey(language);
    }

    public List<String> in(String language) {
        List<String> lines = byLanguage.get(language);
        if (lines == null) {
            throw new IllegalArgumentException("No lines in " + language + ": " + byLanguage.keySet());
        }
        return lines;
    }
}
