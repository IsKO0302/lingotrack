package com.lingotrack.ui.page;

import com.lingotrack.domain.LearningTrack;
import com.lingotrack.grammar.GrammarCourse;
import com.lingotrack.grammar.LocalizedLines;
import com.lingotrack.grammar.LocalizedText;
import com.lingotrack.ui.Navigator;
import java.util.List;
import java.util.function.Consumer;

/**
 * What every grammar screen needs: the course of the active track, the language of the explanations and the way to
 * another place.
 *
 * @param language the language the lessons are explained in, see {@code GrammarService.explanationLanguage}
 */
record GrammarView(LearningTrack track, GrammarCourse course, String language, Navigator navigator,
                   Consumer<GrammarPlace> go) {

    long trackId() {
        return track.id();
    }

    String text(LocalizedText text) {
        return text.in(language);
    }

    List<String> lines(LocalizedLines lines) {
        return lines.in(language);
    }
}
