package com.lingotrack.ui.page;

import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.service.LanguagePackService;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.ProgressService;
import com.lingotrack.service.TrackOverview;
import com.lingotrack.ui.FormDialog;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.SectionPage;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import java.util.Comparator;
import java.util.List;
import java.util.function.DoubleFunction;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Language pairs of the user: numbers, goals and the archive. */
@Component
class TracksPage implements SectionPage {

    private static final double SMALLEST_CARD = 420;

    private final LearningTrackService tracks;
    private final ProgressService progress;
    private final LanguagePackService packs;
    private final TrackFormDialog form;
    private final FormDialog dialogs;
    private final StudyViews views;
    private final Texts texts;

    TracksPage(LearningTrackService tracks, ProgressService progress, LanguagePackService packs,
               TrackFormDialog form, FormDialog dialogs, StudyViews views, Texts texts) {
        this.tracks = tracks;
        this.progress = progress;
        this.packs = packs;
        this.form = form;
        this.dialogs = dialogs;
        this.views = views;
        this.texts = texts;
    }

    @Override
    public Section section() {
        return Section.TRACKS;
    }

    @Override
    public Node build(Navigator navigator) {
        List<TrackOverview> all = progress.getTracks();
        List<DoubleFunction<Node>> cards = all.stream()
                .filter(overview -> !overview.track().isArchived())
                .sorted(Comparator.comparing(overview -> !overview.track().active())) // the one that is studied first
                .<DoubleFunction<Node>>map(overview -> width -> card(overview, width, navigator))
                .toList();
        VBox archive = PageLayout.section(texts.get("track.archive"));
        all.stream().filter(overview -> overview.track().isArchived())
                .map(overview -> archivedRow(overview, navigator))
                .forEach(archive.getChildren()::add);
        archive.setVisible(all.stream().anyMatch(overview -> overview.track().isArchived()));
        return PageLayout.page(
                PageLayout.header(texts.get("section.TRACKS"), texts.get("track.intro"),
                        Ui.primary(texts.get("track.add"), Icon.PLUS, () -> form.add(navigator))),
                PageLayout.grid(SMALLEST_CARD, cards), archive);
    }

    private Node card(TrackOverview overview, double width, Navigator navigator) {
        LearningTrack track = overview.track();
        TrackDetails details = track.details();
        VBox card = Ui.card(16, title(track));
        if (!details.description().isEmpty()) {
            card.getChildren().add(Ui.paragraph(details.description(), "soft"));
        }
        card.getChildren().addAll(
                views.wordParts(overview.words()),
                Ui.label(texts.get("track.today", overview.answeredToday(), details.goals().dailyAnswers(),
                        overview.ready()), "soft", "small"),
                Ui.spacer(),
                actions(track, navigator));
        if (track.active()) {
            card.getStyleClass().add("active-track");
        }
        card.setPrefWidth(width);
        return card;
    }

    private Node title(LearningTrack track) {
        String pair = texts.get("track.pair",
                texts.languageInSentence(track.details().languages().source()),
                texts.languageInSentence(track.details().languages().target()));
        HBox title = Ui.row(12,
                Ui.roundIcon(Icon.TRANSLATE, track.active() ? "color-blue" : "color-violet", 44),
                Ui.grow(Ui.column(2, Ui.label(texts.trackName(track.details()), "heading"), Ui.label(pair, "soft", "small"))));
        if (track.active()) {
            title.getChildren().add(Ui.label(texts.get("track.active"), "badge", "color-mint"));
        }
        return title;
    }

    private Node actions(LearningTrack track, Navigator navigator) {
        boolean empty = tracks.isEmpty(track.id());
        HBox actions = Ui.row(6);
        if (!track.active()) {
            actions.getChildren().add(Ui.secondary(texts.get("track.activate"), Icon.CHECK_CIRCLE, () -> {
                tracks.activate(track.id());
                done(navigator, "track.activated", track);
            }));
        } else if (!empty) {
            actions.getChildren().add(Ui.secondary(texts.get("section.VOCABULARY"), Icon.BOOKS,
                    () -> navigator.open(Section.VOCABULARY)));
        } else if (packs.isAvailableFor(track.details().languages())) {
            actions.getChildren().add(Ui.secondary(texts.get("track.demo"), Icon.SPARKLE, () -> {
                packs.addTo(track.id());
                done(navigator, "track.demoAdded", track);
            }));
        }
        actions.getChildren().addAll(Ui.spacer(),
                Ui.iconButton(texts.get("button.edit"), Icon.PENCIL_SIMPLE, () -> form.edit(navigator, track)),
                Ui.iconButton(texts.get("button.archive"), Icon.ARCHIVE, () -> {
                    tracks.archive(track.id());
                    done(navigator, "track.archived", track);
                }));
        if (empty) {
            actions.getChildren().add(Ui.iconButton(texts.get("button.delete"), Icon.TRASH,
                    () -> askToDelete(track, navigator)));
        }
        return actions;
    }

    private Node archivedRow(TrackOverview overview, Navigator navigator) {
        LearningTrack track = overview.track();
        VBox about = Ui.column(1, Ui.label(texts.trackName(track.details()), "strong"),
                Ui.label(texts.get("track.archivedWords", overview.words().total()), "soft", "small"));
        return Ui.row(12, Ui.roundIcon(Icon.ARCHIVE, "color-amber", 40), Ui.grow(about),
                Ui.secondary(texts.get("button.restore"), Icon.ARROW_COUNTER_CLOCKWISE, () -> {
                    tracks.restore(track.id());
                    done(navigator, "track.restored", track);
                }));
    }

    private void askToDelete(LearningTrack track, Navigator navigator) {
        dialogs.confirm(navigator, texts.get("question.delete", texts.trackName(track.details())),
                texts.get("track.deleteText"), texts.get("button.delete"), () -> {
                    tracks.delete(track.id());
                    done(navigator, "track.deleted", track);
                });
    }

    private void done(Navigator navigator, String message, LearningTrack track) {
        navigator.refresh();
        navigator.notify(texts.get(message, texts.trackName(track.details())));
    }
}
