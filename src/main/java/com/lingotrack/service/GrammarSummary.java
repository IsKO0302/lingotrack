package com.lingotrack.service;

import com.lingotrack.domain.CefrLevel;
import com.lingotrack.grammar.GrammarLesson;
import java.time.Instant;
import java.util.Optional;

/**
 * Grammar of the active track in a few numbers, for the dashboard.
 *
 * @param started    false until the user chose where to begin
 * @param lastActive when the last lesson practice was finished
 */
public record GrammarSummary(String courseLanguage, boolean started, CefrLevel currentLevel, int percent,
                             int completedLessons, int allLessons, Optional<GrammarLesson> next,
                             Optional<Instant> lastActive) {
}
