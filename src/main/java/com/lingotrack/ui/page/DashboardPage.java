package com.lingotrack.ui.page;

import com.lingotrack.domain.LearningStatus;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import com.lingotrack.service.Dashboard;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.ProfileService;
import com.lingotrack.service.ProgressService;
import com.lingotrack.service.ReviewPlan;
import com.lingotrack.service.ScreenIllustration;
import com.lingotrack.service.StartedSession;
import com.lingotrack.service.StudySessionService;
import com.lingotrack.service.TrackOverview;
import com.lingotrack.service.VocabularyService;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.SectionPage;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Charts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.Ui;
import java.time.Clock;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleFunction;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** The first page: where the user stands today and one clear next step. */
@Component
class DashboardPage implements SectionPage {

    private static final int SESSION_SIZE = 20;
    private static final int MORNING = 5;
    private static final int DAY = 12;
    private static final int EVENING = 18;
    private static final int NIGHT = 23;
    private static final double RING = 132;
    private static final double TODAY_WIDTH = 340;
    private static final int WORDS_WITH_PICTURES = 4;
    /** In the order of the daily plan. */
    private static final VocabularyFilter NEXT_NEW_WORDS = VocabularyFilter.ALL.withPicturesOnly(true)
            .withStatus(LearningStatus.NEW).withSort(VocabularyFilter.Sort.NEXT_REVIEW);

    private final LearningTrackService tracks;
    private final ProfileService profiles;
    private final ProgressService progress;
    private final StudySessionService sessions;
    private final VocabularyService vocabulary;
    private final WordFormDialog wordForm;
    private final DictionaryCard wordCard;
    private final StudyViews views;
    private final Medals medals;
    private final GrammarCard grammar;
    private final Pictures pictures;
    private final Clock clock;
    private final Texts texts;

    DashboardPage(LearningTrackService tracks, ProfileService profiles, ProgressService progress,
                  StudySessionService sessions, VocabularyService vocabulary, WordFormDialog wordForm,
                  DictionaryCard wordCard, StudyViews views, Medals medals, GrammarCard grammar, Pictures pictures,
                  Clock clock, Texts texts) {
        this.tracks = tracks;
        this.profiles = profiles;
        this.progress = progress;
        this.sessions = sessions;
        this.vocabulary = vocabulary;
        this.wordForm = wordForm;
        this.wordCard = wordCard;
        this.views = views;
        this.medals = medals;
        this.grammar = grammar;
        this.pictures = pictures;
        this.clock = clock;
        this.texts = texts;
    }

    @Override
    public Section section() {
        return Section.DASHBOARD;
    }

    @Override
    public Node build(Navigator navigator) {
        LearningTrack track = tracks.findActive().orElseThrow();
        Dashboard dashboard = progress.getDashboard(track.id());
        VBox shelf = PageLayout.section(texts.get("dashboard.shelf"), more(Section.REVIEW, navigator), Ui.spacer(),
                views.shelf(progress.getShelf(track.id())), Ui.spacer());
        List<Node> blocks = new ArrayList<>(List.of(
                hero(track, dashboard.overview(), navigator),
                facts(track, dashboard),
                PageLayout.sideBySide(Ui.grow(shelf), today(dashboard)),
                quickActions(navigator)));
        grammar.build(track.id(), navigator).ifPresent(blocks::add);
        blocks.addAll(List.of(nextNewWords(track, navigator),
                PageLayout.equal(week(dashboard), lastSessions(dashboard)),
                activeTracks(navigator)));
        return PageLayout.page(blocks.toArray(Node[]::new));
    }

    private Node hero(LearningTrack track, TrackOverview overview, Navigator navigator) {
        String name = profiles.find().map(profile -> profile.details()).map(ProfileDetails::displayName).orElse("");
        ReviewPlan plan = progress.getReviewPlan(track.id());
        VBox words = Ui.column(12,
                Ui.paragraph(texts.get(greetingKey(), name), "title"),
                Ui.paragraph(summary(overview, plan), "soft"),
                Ui.row(12, mainAction(track, overview, plan, navigator),
                        Ui.quiet(texts.trackName(track.details()), Icon.TRANSLATE, () -> navigator.open(Section.TRACKS))));
        words.setAlignment(Pos.CENTER_LEFT);
        words.setStyle("-fx-padding: 24px 20px 24px 0;");
        HBox hero = Ui.row(10, Ui.grow(words));
        pictures.find(ScreenIllustration.DASHBOARD_HERO, 400, 216, 26)
                .map(picture -> Pictures.joined(picture, Side.LEFT)).ifPresent(hero.getChildren()::add);
        hero.getStyleClass().add("hero");
        return hero;
    }

    private String greetingKey() {
        int hour = LocalTime.now(clock).getHour();
        if (hour < MORNING || hour >= NIGHT) {
            return "greeting.night";
        }
        if (hour < DAY) {
            return "greeting.morning";
        }
        return hour < EVENING ? "greeting.day" : "greeting.evening";
    }

    private String summary(TrackOverview overview, ReviewPlan plan) {
        if (overview.words().total() == 0) {
            return texts.get("dashboard.noWords");
        }
        if (overview.ready() + plan.newWords() == 0) {
            return texts.get("dashboard.allDone");
        }
        if (overview.ready() == 0) {
            return texts.get("dashboard.planNew", plan.newWords(), plan.minutes());
        }
        return texts.get("dashboard.plan", overview.ready(), plan.newWords(), plan.minutes());
    }

    /** Exactly one main button: the most useful thing to do now. */
    private Button mainAction(LearningTrack track, TrackOverview overview, ReviewPlan plan, Navigator navigator) {
        Optional<StartedSession> unfinished = sessions.findUnfinished(track.id());
        if (unfinished.isPresent()) {
            long id = unfinished.get().session().id();
            return Ui.primary(texts.get("dashboard.continue"), Icon.PLAY_FILL, () -> navigator.openSession(id));
        }
        if (overview.words().total() == 0) {
            return Ui.primary(texts.get("word.add"), Icon.PLUS, () -> wordForm.add(navigator, null));
        }
        int waiting = overview.ready() + plan.newWords();
        if (waiting == 0) {
            return Ui.primary(texts.get("dashboard.practice"), Icon.EXAM, () -> navigator.open(Section.PRACTICE));
        }
        WordSelection selection = WordSelection.of(WordSource.TODAY, Math.min(waiting, SESSION_SIZE));
        return Ui.primary(texts.get("dashboard.start", selection.size()), Icon.PLAY_FILL,
                () -> navigator.startSession(PracticeMode.FLASHCARDS, selection));
    }

    /** The state of the track in four numbers. The streak and the goal have their own card. */
    private Node facts(LearningTrack track, Dashboard dashboard) {
        return PageLayout.equal(
                views.fact(Icon.ARROWS_CLOCKWISE, "color-blue",
                        String.valueOf(dashboard.overview().ready()), texts.get("dashboard.ready")),
                views.fact(Icon.SPARKLE, "color-violet",
                        String.valueOf(progress.getReviewPlan(track.id()).newWords()), texts.get("dashboard.newToday")),
                views.fact(Icon.GRADUATION_CAP, "color-mint",
                        String.valueOf(dashboard.overview().words().mastered()), texts.get("statistics.mastered")),
                views.fact(Icon.CHECK_CIRCLE, "color-amber",
                        String.valueOf(dashboard.completedSessions()), texts.get("statistics.sessions")));
    }

    private Button more(Section section, Navigator navigator) {
        return Ui.more(texts.get(section.titleKey()), () -> navigator.open(section));
    }

    private Node today(Dashboard dashboard) {
        TrackOverview overview = dashboard.overview();
        int goal = overview.track().details().goals().dailyAnswers();
        VBox center = Ui.column(0, Ui.label(String.valueOf(overview.answeredToday()), "number"),
                Ui.label(texts.get("dashboard.ofGoal", goal), "soft", "small"));
        center.setAlignment(Pos.CENTER);
        VBox streak = Ui.column(2,
                Ui.row(8, Ui.roundIcon(Icon.FIRE_FILL, "color-amber", 36),
                        Ui.label(String.valueOf(dashboard.streak()), "number")),
                Ui.label(texts.get("dashboard.streak"), "soft", "small"));
        streak.setAlignment(Pos.CENTER_LEFT);
        VBox today = PageLayout.section(texts.get("dashboard.goal"),
                Ui.row(22, Charts.ring(RING, overview.answeredToday(), goal, center), streak),
                Ui.paragraph(texts.get(overview.isGoalReached() ? "dashboard.goalReached" : "dashboard.goalOpen",
                        Math.max(0, goal - overview.answeredToday())), "soft", "small"));
        medals.next().ifPresent(today.getChildren()::add);
        today.setMinWidth(TODAY_WIDTH);
        today.setMaxWidth(TODAY_WIDTH);
        return today;
    }

    private Node quickActions(Navigator navigator) {
        return PageLayout.equal(
                action(texts.get("word.add"), Icon.PLUS, "color-mint", () -> wordForm.add(navigator, null)),
                action(Section.FLASHCARDS, "color-violet", navigator),
                action(Section.PRACTICE, "color-blue", navigator),
                action(Section.DICTIONARY, "color-coral", navigator),
                action(Section.VOCABULARY, "color-amber", navigator));
    }

    private Node action(Section section, String color, Navigator navigator) {
        return action(texts.get(section.titleKey()), section.icon(), color, () -> navigator.open(section));
    }

    private static Node action(String name, Icon icon, String color, Runnable open) {
        VBox content = Ui.column(10, Ui.roundIcon(icon, color, 44), Ui.label(name, "strong"));
        content.setAlignment(Pos.CENTER);
        Button action = new Button("", content);
        action.setAccessibleText(name);
        action.getStyleClass().addAll("action-card", "lift-card");
        action.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        action.setOnAction(event -> open.run());
        return action;
    }

    /** Only new words: a picture of a word that waits for its review would give the answer away. */
    private Node nextNewWords(LearningTrack track, Navigator navigator) {
        List<DoubleFunction<Node>> cards = vocabulary.search(track.id(), NEXT_NEW_WORDS).items().stream()
                .limit(WORDS_WITH_PICTURES)
                .<DoubleFunction<Node>>map(entry -> width -> wordCard.small(entry, width, navigator))
                .toList();
        if (cards.size() < WORDS_WITH_PICTURES) {
            Region nothing = new Region();
            nothing.setManaged(false); // takes no space, not even the gap between two sections
            return nothing;
        }
        return PageLayout.section(texts.get("dashboard.nextWords"), more(Section.DICTIONARY, navigator),
                PageLayout.row(cards));
    }

    private Node week(Dashboard dashboard) {
        return PageLayout.section(texts.get("week.title"), views.week(dashboard.week()));
    }

    private Node lastSessions(Dashboard dashboard) {
        VBox card = PageLayout.section(texts.get("dashboard.lastSessions"));
        if (dashboard.lastSessions().isEmpty()) {
            card.getChildren().add(Ui.paragraph(texts.get("dashboard.noSessions"), "soft"));
        }
        dashboard.lastSessions().stream().map(views::sessionRow).forEach(card.getChildren()::add);
        return card;
    }

    private Node activeTracks(Navigator navigator) {
        VBox rows = PageLayout.section(texts.get("dashboard.tracks"),
                Ui.more(texts.get("sidebar.manageTracks"), () -> navigator.open(Section.TRACKS)));
        progress.getTracks().stream()
                .filter(overview -> !overview.track().isArchived())
                .map(this::trackRow)
                .forEach(rows.getChildren()::add);
        return rows;
    }

    private Node trackRow(TrackOverview overview) {
        VBox about = Ui.column(1,
                Ui.label(texts.trackName(overview.track().details()), "strong"),
                Ui.label(texts.get("track.numbers", overview.words().total(), overview.ready()), "soft", "small"));
        about.setMinWidth(230);
        return Ui.row(18, about, Ui.grow(views.wordParts(overview.words())));
    }
}
