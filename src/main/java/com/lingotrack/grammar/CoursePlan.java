package com.lingotrack.grammar;

import com.lingotrack.domain.CefrLevel;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The course seen with the progress of one track: what is done, what comes next and what needs repeating.
 * The user may start at any level; the lessons below it are not required, but a lesson warns when a topic it builds on
 * was skipped.
 */
public record CoursePlan(GrammarCourse course, CefrLevel startLevel, Map<String, LessonProgress> progress) {

    /** Done and all lessons of one level. */
    public record LevelProgress(CefrLevel level, int completed, int total) {

        public int percent() {
            return total == 0 ? 0 : (int) Math.round(100.0 * completed / total);
        }
    }

    public CoursePlan {
        Objects.requireNonNull(course, "course");
        Objects.requireNonNull(startLevel, "startLevel");
        progress = Map.copyOf(progress);
    }

    public LessonProgress of(GrammarLesson lesson) {
        return progress.getOrDefault(lesson.id(), LessonProgress.none(lesson.id()));
    }

    /**
     * The first lesson that is not passed, from the chosen level on. When everything from there is passed, the first
     * one that is not passed below it. Empty when the whole course is passed.
     */
    public Optional<GrammarLesson> next() {
        List<GrammarLesson> lessons = course.lessons();
        Stream<GrammarLesson> fromStart = lessons.stream().filter(lesson -> lesson.level().compareTo(startLevel) >= 0);
        Stream<GrammarLesson> belowStart = lessons.stream().filter(lesson -> lesson.level().compareTo(startLevel) < 0);
        return Stream.concat(fromStart, belowStart).filter(lesson -> !of(lesson).isCompleted()).findFirst();
    }

    public LevelProgress levelProgress(CefrLevel level) {
        List<GrammarLesson> lessons = course.lessonsOf(level);
        int done = (int) lessons.stream().filter(lesson -> of(lesson).isCompleted()).count();
        return new LevelProgress(level, done, lessons.size());
    }

    public int percent() {
        long done = course.lessons().stream().filter(lesson -> of(lesson).isCompleted()).count();
        return (int) Math.round(100.0 * done / course.lessons().size());
    }

    /** The level the user works on now: the level of the next lesson, or the last one when all is done. */
    public CefrLevel currentLevel() {
        return next().map(GrammarLesson::level).orElse(course.levels().getLast());
    }

    /** Lessons this one builds on that are not passed yet. */
    public List<GrammarLesson> missingBase(GrammarLesson lesson) {
        return lesson.requires().stream()
                .map(id -> course.lesson(id).orElseThrow())
                .filter(base -> !of(base).isCompleted())
                .toList();
    }

    public List<GrammarLesson> needingReview() {
        return course.lessons().stream().filter(lesson -> of(lesson).needsReview()).toList();
    }
}
