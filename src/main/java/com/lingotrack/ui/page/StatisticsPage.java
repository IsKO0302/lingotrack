package com.lingotrack.ui.page;

import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.WordCounts;
import com.lingotrack.learning.SessionOverview;
import com.lingotrack.service.Dashboard;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.ProgressService;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.SectionPage;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import java.util.List;
import java.util.OptionalInt;
import javafx.scene.Node;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Results of learning in numbers, for the active track and for all of them. */
@Component
class StatisticsPage implements SectionPage {

    private static final int HISTORY = 12;

    private final LearningTrackService tracks;
    private final ProgressService progress;
    private final StudyViews views;
    private final Medals medals;
    private final Texts texts;

    StatisticsPage(LearningTrackService tracks, ProgressService progress, StudyViews views, Medals medals,
                   Texts texts) {
        this.tracks = tracks;
        this.progress = progress;
        this.views = views;
        this.medals = medals;
        this.texts = texts;
    }

    @Override
    public Section section() {
        return Section.STATISTICS;
    }

    @Override
    public Node build(Navigator navigator) {
        LearningTrack track = tracks.findActive().orElseThrow();
        Dashboard dashboard = progress.getDashboard(track.id());
        return PageLayout.page(
                PageLayout.header(texts.get("section.STATISTICS"),
                        texts.get("statistics.intro", texts.trackName(track.details()))),
                facts(dashboard),
                PageLayout.equal(
                        PageLayout.section(texts.get("week.title"), views.week(dashboard.week())),
                        PageLayout.section(texts.get("statistics.words"), words(dashboard.overview().words()))),
                medals.all(),
                PageLayout.equal(allTracks(), history(track.id())));
    }

    private Node facts(Dashboard dashboard) {
        OptionalInt accuracy = dashboard.accuracy().percent();
        return PageLayout.equal(
                views.fact(Icon.TARGET, "color-blue",
                        accuracy.isPresent() ? texts.get("number.percent", accuracy.getAsInt()) : "–",
                        texts.get(accuracy.isPresent() ? "statistics.accuracy" : "statistics.accuracyLater")),
                views.fact(Icon.GRADUATION_CAP, "color-mint",
                        String.valueOf(dashboard.overview().words().mastered()), texts.get("statistics.mastered")),
                views.fact(Icon.CHECK_CIRCLE, "color-violet",
                        String.valueOf(dashboard.completedSessions()), texts.get("statistics.sessions")),
                views.fact(Icon.FIRE_FILL, "color-amber",
                        String.valueOf(dashboard.streak()), texts.get("dashboard.streak")));
    }

    private Node words(WordCounts words) {
        return Ui.column(16, Ui.label(texts.get("statistics.total", words.total()), "subheading"),
                views.wordParts(words), Ui.paragraph(texts.get("statistics.masteredHint"), "soft", "small"));
    }

    private VBox allTracks() {
        VBox rows = PageLayout.section(texts.get("statistics.tracks"));
        progress.getTracks().stream()
                .filter(overview -> !overview.track().isArchived())
                .map(overview -> Ui.column(8, Ui.label(texts.trackName(overview.track().details()), "strong"),
                        views.wordParts(overview.words())))
                .forEach(rows.getChildren()::add);
        return rows;
    }

    private VBox history(long trackId) {
        List<SessionOverview> sessions = progress.getHistory(trackId, HISTORY);
        VBox rows = PageLayout.section(texts.get("statistics.history"));
        if (sessions.isEmpty()) {
            rows.getChildren().add(Ui.paragraph(texts.get("dashboard.noSessions"), "soft"));
        }
        sessions.stream().map(views::sessionRow).forEach(rows.getChildren()::add);
        return rows;
    }
}
