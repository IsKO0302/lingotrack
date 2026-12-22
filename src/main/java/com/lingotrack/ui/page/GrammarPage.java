package com.lingotrack.ui.page;

import com.lingotrack.domain.LearningTrack;
import com.lingotrack.service.GrammarService;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.SectionPage;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import javafx.scene.Node;
import org.springframework.stereotype.Component;

/**
 * Grammar Academy: one menu item with several screens. The page remembers the screen, so a lesson or an unfinished
 * practice is found again after a look at another page.
 */
@Component
public class GrammarPage implements SectionPage {

    private final LearningTrackService tracks;
    private final GrammarService grammar;
    private final GrammarMap map;
    private final GrammarLessonView lesson;
    private final GrammarPractice practice;
    private final GrammarResult result;
    private final GrammarPlacement placement;
    private final Texts texts;
    private GrammarPlace place = GrammarPlace.HOME;

    GrammarPage(LearningTrackService tracks, GrammarService grammar, GrammarMap map, GrammarLessonView lesson,
                GrammarPractice practice, GrammarResult result, GrammarPlacement placement, Texts texts) {
        this.tracks = tracks;
        this.grammar = grammar;
        this.map = map;
        this.lesson = lesson;
        this.practice = practice;
        this.result = result;
        this.placement = placement;
        this.texts = texts;
    }

    @Override
    public Section section() {
        return Section.GRAMMAR;
    }

    /** The menu item always opens the map of the course. */
    public void showHome() {
        place = GrammarPlace.HOME;
    }

    public void showLesson(String lessonId) {
        place = new GrammarPlace.Lesson(lessonId);
    }

    @Override
    public Node build(Navigator navigator) {
        LearningTrack track = tracks.findActive().orElseThrow();
        if (grammar.courseOf(track.id()).isEmpty()) {
            return noCourse(track);
        }
        GrammarView view = new GrammarView(track, grammar.requireCourse(track.id()),
                grammar.explanationLanguage(track.id()), navigator, next -> {
                    place = next;
                    navigator.reopen();
                });
        if (!isStillThere(view)) {
            place = GrammarPlace.HOME;
        }
        return switch (place) {
            case GrammarPlace.Map shown -> map.build(view, shown.level());
            case GrammarPlace.Lesson shown -> lesson.build(view, shown.lessonId());
            case GrammarPlace.Practice shown -> practice.build(view, shown.lessonId());
            case GrammarPlace.Result shown -> result.build(view, shown.attemptId());
            case GrammarPlace.Placement shown -> placement.build(view);
        };
    }

    /** Another track may have become active since: its course has other lessons. */
    private boolean isStillThere(GrammarView view) {
        return switch (place) {
            case GrammarPlace.Lesson shown -> view.course().lesson(shown.lessonId()).isPresent();
            case GrammarPlace.Practice shown -> view.course().lesson(shown.lessonId()).isPresent();
            case GrammarPlace.Result shown -> grammar.attempt(shown.attemptId()).trackId() == view.trackId();
            default -> true;
        };
    }

    private Node noCourse(LearningTrack track) {
        String language = texts.languageInSentence(track.details().languages().target());
        return PageLayout.page(
                PageLayout.header(texts.get("grammar.title"), texts.get("grammar.subtitle.none", language)),
                PageLayout.section(texts.get("grammar.none.title"),
                        Ui.row(14, Ui.roundIcon(Icon.INFO, "color-blue", 40),
                                Ui.grow(Ui.paragraph(texts.get("grammar.none.text", language), "soft")))));
    }
}
