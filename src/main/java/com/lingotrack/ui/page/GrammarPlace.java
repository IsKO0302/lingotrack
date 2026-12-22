package com.lingotrack.ui.page;

import com.lingotrack.domain.CefrLevel;
import java.util.Optional;

/** Where the user is inside the Grammar Academy. The side menu always leads back to the map. */
sealed interface GrammarPlace {

    /** The course with the lessons of one level; empty means the level the user is at. */
    record Map(Optional<CefrLevel> level) implements GrammarPlace {
    }

    record Lesson(String lessonId) implements GrammarPlace {
    }

    record Practice(String lessonId) implements GrammarPlace {
    }

    record Result(long attemptId) implements GrammarPlace {
    }

    record Placement() implements GrammarPlace {
    }

    GrammarPlace HOME = new Map(Optional.empty());
}
