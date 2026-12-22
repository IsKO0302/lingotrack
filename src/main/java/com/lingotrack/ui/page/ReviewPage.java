package com.lingotrack.ui.page;

import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import com.lingotrack.review.Rating;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.ProgressService;
import com.lingotrack.service.ReviewPlan;
import com.lingotrack.service.ScreenIllustration;
import com.lingotrack.service.VocabularyService;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.SectionPage;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Charts;
import com.lingotrack.ui.component.Charts.Column;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.RatingColor;
import com.lingotrack.ui.component.Ui;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** The Leitner system made visible: boxes, the plan for the next days and the words that come first. */
@Component
class ReviewPage implements SectionPage {

    private static final int SESSION_SIZE = 20;
    private static final int NEXT_WORDS = 6;
    private static final double CHART_HEIGHT = 100;
    private static final VocabularyFilter BY_DATE =
            VocabularyFilter.ALL.withSort(VocabularyFilter.Sort.NEXT_REVIEW);

    private final LearningTrackService tracks;
    private final ProgressService progress;
    private final VocabularyService vocabulary;
    private final StudyViews views;
    private final Pictures pictures;
    private final Clock clock;
    private final Texts texts;

    ReviewPage(LearningTrackService tracks, ProgressService progress, VocabularyService vocabulary, StudyViews views,
               Pictures pictures, Clock clock, Texts texts) {
        this.tracks = tracks;
        this.progress = progress;
        this.vocabulary = vocabulary;
        this.views = views;
        this.pictures = pictures;
        this.clock = clock;
        this.texts = texts;
    }

    @Override
    public Section section() {
        return Section.REVIEW;
    }

    @Override
    public Node build(Navigator navigator) {
        LearningTrack track = tracks.findActive().orElseThrow();
        ReviewPlan plan = progress.getReviewPlan(track.id());
        return PageLayout.page(
                PageLayout.header(texts.get("section.REVIEW"), texts.get("review.intro")),
                queue(plan, navigator),
                PageLayout.section(texts.get("review.boxes"), views.shelf(progress.getShelf(track.id())),
                        Ui.paragraph(texts.get("review.rule"), "soft", "small")),
                PageLayout.equal(PageLayout.section(texts.get("review.nextDays"), nextDays(plan)),
                        PageLayout.section(texts.get("review.nextWords"), nextWords(track.id()))),
                ratings());
    }

    private Node queue(ReviewPlan plan, Navigator navigator) {
        int waiting = plan.schedule().ready() + plan.newWords();
        boolean nothing = waiting == 0;
        VBox words = Ui.column(12,
                Ui.paragraph(nothing
                        ? texts.get("review.nothing")
                        : texts.get("review.waiting", plan.schedule().ready(), plan.newWords()), "heading"),
                Ui.paragraph(texts.get("review.details", plan.schedule().overdue(), plan.schedule().untilTonight(),
                        plan.minutes()), "soft"));
        if (!nothing) {
            WordSelection today = WordSelection.of(WordSource.TODAY, Math.min(waiting, SESSION_SIZE));
            words.getChildren().add(new FlowPane(12, 12,
                    Ui.primary(texts.get("review.cards"), Icon.CARDS,
                            () -> navigator.startSession(PracticeMode.FLASHCARDS, today)),
                    Ui.secondary(texts.get("review.pictures"), Icon.IMAGE,
                            () -> navigator.startSession(PracticeMode.VISUAL_REVIEW, today)),
                    Ui.secondary(texts.get("review.quiz"), Icon.EXAM,
                            () -> navigator.startSession(PracticeMode.MIXED, today))));
        }
        words.setAlignment(Pos.CENTER_LEFT);
        words.setStyle("-fx-padding: 24px 10px 24px 0;");
        HBox queue = Ui.row(10, Ui.grow(words));
        pictures.find(nothing ? ScreenIllustration.REVIEW_EMPTY : ScreenIllustration.REVIEW, 300, 200, 26)
                .map(picture -> Pictures.joined(picture, Side.LEFT)).ifPresent(queue.getChildren()::add);
        queue.getStyleClass().add("hero");
        return queue;
    }

    private Node nextDays(ReviewPlan plan) {
        LocalDate today = LocalDate.now(clock);
        List<Column> columns = new ArrayList<>();
        columns.add(column(texts.get("time.today"), today, plan.schedule().untilTonight(), true));
        for (int i = 0; i < plan.schedule().nextDays().size(); i++) {
            LocalDate day = today.plusDays(i + 1L);
            columns.add(column(texts.format("EEE").format(day), day, plan.schedule().nextDays().get(i), false));
        }
        return Charts.columns(columns, CHART_HEIGHT);
    }

    private Column column(String name, LocalDate day, int words, boolean today) {
        return new Column(name, words, texts.get("review.dayHint", texts.day(day), words), today);
    }

    /** New words have no date yet, so they are not in this list. */
    private Node nextWords(long trackId) {
        List<VocabularyEntry> next = vocabulary.search(trackId, BY_DATE).items().stream()
                .filter(entry -> !entry.item().review().isNew())
                .limit(NEXT_WORDS)
                .toList();
        if (next.isEmpty()) {
            return Ui.paragraph(texts.get("review.noWords"), "soft");
        }
        VBox rows = Ui.column(10);
        for (VocabularyEntry entry : next) {
            rows.getChildren().add(Ui.row(12, pictures.ofWordLater(entry, 38, 38, 10),
                    Ui.grow(Ui.label(entry.item().details().term(), "strong")), views.boxScale(entry.item()),
                    Ui.label(texts.until(entry.item().review().dueAt(), clock.instant()), "soft", "small")));
        }
        return rows;
    }

    private Node ratings() {
        Node[] cards = Arrays.stream(Rating.values())
                .map(rating -> Ui.column(6, Ui.label(texts.of(rating), "badge", RatingColor.of(rating)),
                        Ui.paragraph(texts.get("review.about." + rating), "soft", "small")))
                .toArray(Node[]::new);
        return PageLayout.section(texts.get("review.ratings"), PageLayout.equal(cards));
    }
}
