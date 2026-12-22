package com.lingotrack.grammar;

import com.lingotrack.domain.CefrLevel;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Where a track stands in its grammar course.
 *
 * @param startLevel the level the user chose to begin with
 * @param lastLesson the lesson that was opened last
 * @param nextLesson the recommended next lesson; empty when the course is finished
 */
public record CourseState(long trackId, String courseLanguage, CefrLevel startLevel,
                          Optional<PlacementResult> placement, Optional<String> lastLesson,
                          Optional<String> nextLesson, Instant updatedAt) {

    public CourseState {
        Objects.requireNonNull(courseLanguage, "courseLanguage");
        Objects.requireNonNull(startLevel, "startLevel");
        Objects.requireNonNull(placement, "placement");
        Objects.requireNonNull(lastLesson, "lastLesson");
        Objects.requireNonNull(nextLesson, "nextLesson");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public CourseState startingAt(CefrLevel level, Optional<String> next, Instant now) {
        return new CourseState(trackId, courseLanguage, level, placement, lastLesson, next, now);
    }

    public CourseState withPlacement(PlacementResult result, Instant now) {
        return new CourseState(trackId, courseLanguage, startLevel, Optional.of(result), lastLesson, nextLesson, now);
    }

    public CourseState opened(String lessonId, Instant now) {
        return new CourseState(trackId, courseLanguage, startLevel, placement, Optional.of(lessonId), nextLesson, now);
    }

    public CourseState withNext(Optional<String> next, Instant now) {
        return new CourseState(trackId, courseLanguage, startLevel, placement, lastLesson, next, now);
    }
}
