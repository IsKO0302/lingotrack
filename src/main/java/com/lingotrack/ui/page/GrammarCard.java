package com.lingotrack.ui.page;

import com.lingotrack.service.GrammarService;
import com.lingotrack.service.GrammarSummary;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Charts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import java.util.Optional;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Grammar on the dashboard: the level, the share of the course, the next lesson and the way back to it. */
@Component
class GrammarCard {

    private final GrammarService grammar;
    private final Texts texts;

    GrammarCard(GrammarService grammar, Texts texts) {
        this.grammar = grammar;
        this.texts = texts;
    }

    /** Empty when the language of the track has no grammar course. */
    Optional<Node> build(long trackId, Navigator navigator) {
        return grammar.summary(trackId).map(summary -> card(trackId, summary, navigator));
    }

    private Node card(long trackId, GrammarSummary summary, Navigator navigator) {
        String language = grammar.explanationLanguage(trackId);
        VBox words = Ui.column(6, Ui.row(10, Ui.label(summary.currentLevel().name(), "badge", "color-violet"),
                Ui.label(texts.get("grammar.level." + summary.currentLevel()), "strong"), Ui.spacer(),
                Ui.label(texts.get("grammar.card.lessons", summary.completedLessons(), summary.allLessons()),
                        "soft", "small")));
        words.getChildren().add(Charts.progress(summary.percent() / 100.0));
        summary.next().ifPresent(lesson -> words.getChildren().add(Ui.paragraph(
                texts.get("grammar.next", lesson.title().in(language)), "small")));
        words.getChildren().add(Ui.label(summary.lastActive()
                .map(moment -> texts.get("grammar.card.last", texts.moment(moment)))
                .orElse(texts.get(summary.started() ? "grammar.card.noPractice" : "grammar.card.new")),
                "soft", "small"));
        Button go = Ui.primary(texts.get(summary.started() ? "grammar.continue" : "grammar.card.start"),
                Icon.GRADUATION_CAP, () -> summary.next().ifPresentOrElse(
                        lesson -> navigator.openGrammarLesson(lesson.id()), () -> navigator.open(Section.GRAMMAR)));
        HBox content = Ui.row(22, Ui.roundIcon(Icon.GRADUATION_CAP, "color-violet", 52), Ui.grow(words), go);
        return PageLayout.section(texts.get("grammar.card.title"),
                Ui.more(texts.get("grammar.card.map"), () -> navigator.open(Section.GRAMMAR)), content);
    }
}
