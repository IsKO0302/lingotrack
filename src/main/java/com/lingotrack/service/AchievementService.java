package com.lingotrack.service;

import com.lingotrack.domain.Achievement;
import com.lingotrack.domain.AchievementMetric;
import com.lingotrack.learning.StudyStreak;
import com.lingotrack.repository.AchievementRepository;
import com.lingotrack.repository.ProgressRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Rewards for regular work. The conditions are rows of a table, so a new one needs no new class. */
@Service
public class AchievementService {

    private final AchievementRepository achievements;
    private final ProgressRepository progress;
    private final Clock clock;

    AchievementService(AchievementRepository achievements, ProgressRepository progress, Clock clock) {
        this.achievements = achievements;
        this.progress = progress;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<AchievementProgress> findAll() {
        Map<AchievementMetric, Integer> values = countAll();
        Map<String, Instant> earned = achievements.findEarned();
        return achievements.findAll().stream()
                .map(achievement -> new AchievementProgress(
                        achievement, values.get(achievement.metric()), earned.get(achievement.code())))
                .toList();
    }

    /** Saves the achievements reached since the last call and returns only them. */
    @Transactional
    public List<Achievement> collectNew() {
        List<Achievement> reached = findAll().stream()
                .filter(one -> !one.isEarned() && one.achievement().isReachedWith(one.value()))
                .map(AchievementProgress::achievement)
                .toList();
        Instant now = clock.instant();
        reached.forEach(achievement -> achievements.insertEarned(achievement.code(), now));
        return reached;
    }

    private Map<AchievementMetric, Integer> countAll() {
        return Arrays.stream(AchievementMetric.values()).collect(Collectors.toMap(
                Function.identity(), this::count, (first, second) -> first,
                () -> new EnumMap<>(AchievementMetric.class)));
    }

    private int count(AchievementMetric metric) {
        return metric == AchievementMetric.STREAK
                ? StudyStreak.count(progress.findStudyDays(), LocalDate.now(clock))
                : achievements.count(metric);
    }
}
