package com.lingotrack.ui.page;

import com.lingotrack.domain.CefrLevel;
import com.lingotrack.grammar.CoursePlan;
import com.lingotrack.grammar.CourseState;
import com.lingotrack.grammar.GrammarLesson;
import com.lingotrack.grammar.LessonProgress;
import com.lingotrack.service.GrammarService;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Charts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleFunction;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** The home of the Grammar Academy: where to begin, the levels and the lessons of one level as a path of cards. */
@Component
class GrammarMap {

    private static final double LESSON_WIDTH = 250;
    private static final double RING = 112;

    private final GrammarService grammar;
    private final GrammarLessonCards cards;
    private final Texts texts;

    GrammarMap(GrammarService grammar, GrammarLessonCards cards, Texts texts) {
        this.grammar = grammar;
        this.cards = cards;
        this.texts = texts;
    }

    Node build(GrammarView view, Optional<CefrLevel> chosen) {
        CoursePlan plan = grammar.plan(view.trackId());
        Optional<CourseState> state = grammar.state(view.trackId());
        CefrLevel shown = chosen.orElse(plan.currentLevel());
        VBox page = Ui.column(0);
        page.getChildren().add(header(view));
        state.ifPresentOrElse(started -> page.getChildren().add(overview(view, plan, started)),
                () -> page.getChildren().add(firstVisit(view)));
        page.getChildren().addAll(levels(view, plan, shown), lessons(view, plan, shown));
        if (!plan.needingReview().isEmpty()) {
            page.getChildren().add(review(view, plan));
        }
        return PageLayout.page(page.getChildren().toArray(Node[]::new));
    }

    private Node header(GrammarView view) {
        return PageLayout.header(texts.get("grammar.title"), texts.get("grammar.subtitle",
                texts.languageInSentence(view.course().language()), view.course().lessons().size(),
                texts.languageInSentence(view.language())));
    }

    /** The first visit: the user decides where to begin. The placement test only recommends a level. */
    private Node firstVisit(GrammarView view) {
        GrammarLesson first = view.course().lessons().getFirst();
        Node zero = choice(Icon.PLAY_FILL, "color-mint", "grammar.start.zero", () -> {
            grammar.begin(view.trackId(), CefrLevel.A1);
            view.go().accept(new GrammarPlace.Lesson(first.id()));
        });
        HBox levels = Ui.row(8);
        view.course().levels().forEach(level -> levels.getChildren().add(Ui.secondary(level.name(), null, () -> {
            grammar.begin(view.trackId(), level);
            view.go().accept(new GrammarPlace.Map(Optional.of(level)));
        })));
        VBox level = choiceCard(Icon.STACK, "color-violet", "grammar.start.level");
        level.getChildren().add(levels);
        Node test = choice(Icon.TARGET, "color-amber", "grammar.start.test",
                () -> view.go().accept(new GrammarPlace.Placement()));
        VBox welcome = PageLayout.section(texts.get("grammar.welcome.title"),
                Ui.paragraph(texts.get("grammar.welcome.text"), "soft"), PageLayout.equal(zero, level, test));
        welcome.getStyleClass().add("grammar-welcome");
        return welcome;
    }

    private Node choice(Icon icon, String color, String key, Runnable action) {
        VBox card = choiceCard(icon, color, key);
        card.getChildren().add(Ui.primary(texts.get(key + ".button"), Icon.ARROW_RIGHT, action));
        return card;
    }

    private VBox choiceCard(Icon icon, String color, String key) {
        VBox card = Ui.column(10, Ui.roundIcon(icon, color, 44), Ui.label(texts.get(key), "subheading"),
                Ui.grow(Ui.paragraph(texts.get(key + ".text"), "soft", "small")));
        card.getStyleClass().add("grammar-choice");
        return card;
    }

    private Node overview(GrammarView view, CoursePlan plan, CourseState state) {
        VBox center = Ui.column(0, Ui.label(plan.percent() + " %", "number"),
                Ui.label(texts.get("grammar.course"), "soft", "small"));
        center.setAlignment(Pos.CENTER);
        VBox words = Ui.column(10, Ui.label(texts.get("grammar.level.now", plan.currentLevel().name(),
                texts.get("grammar.level." + plan.currentLevel())), "subheading"));
        Optional<GrammarLesson> next = plan.next();
        next.ifPresentOrElse(lesson -> words.getChildren().add(Ui.paragraph(
                        texts.get("grammar.next", view.text(lesson.title())), "soft")),
                () -> words.getChildren().add(Ui.paragraph(texts.get("grammar.allDone"), "soft")));
        state.lastLesson().flatMap(view.course()::lesson).ifPresent(last -> words.getChildren().add(
                Ui.label(texts.get("grammar.last", view.text(last.title())), "soft", "small")));
        state.placement().ifPresent(result -> words.getChildren().add(Ui.label(texts.get("grammar.placement.saved",
                result.recommended().name(), result.correct(), result.total()), "soft", "small")));
        words.getChildren().add(actions(view, next));
        HBox overview = Ui.row(26, Charts.ring(RING, plan.percent(), 100, center), Ui.grow(words));
        overview.getStyleClass().addAll("card", "grammar-overview");
        return overview;
    }

    private Node actions(GrammarView view, Optional<GrammarLesson> next) {
        HBox actions = Ui.row(10);
        next.ifPresent(lesson -> {
            Button go = Ui.primary(texts.get("grammar.continue"), Icon.PLAY_FILL,
                    () -> view.go().accept(new GrammarPlace.Lesson(lesson.id())));
            go.setDefaultButton(true);
            actions.getChildren().add(go);
        });
        actions.getChildren().addAll(
                Ui.secondary(texts.get("grammar.start.zero"), Icon.ARROW_COUNTER_CLOCKWISE, () -> {
                    grammar.begin(view.trackId(), CefrLevel.A1);
                    view.go().accept(GrammarPlace.HOME);
                }),
                Ui.quiet(texts.get("grammar.start.test"), Icon.TARGET,
                        () -> view.go().accept(new GrammarPlace.Placement())));
        return actions;
    }

    private Node levels(GrammarView view, CoursePlan plan, CefrLevel shown) {
        List<CefrLevel> levels = view.course().levels();
        return PageLayout.equal(levels.stream().map(level -> levelCard(view, plan, level, level == shown))
                .toArray(Node[]::new));
    }

    private Node levelCard(GrammarView view, CoursePlan plan, CefrLevel level, boolean selected) {
        CoursePlan.LevelProgress progress = plan.levelProgress(level);
        VBox content = Ui.column(8,
                Ui.row(8, Ui.label(level.name(), "grammar-level-name"), Ui.spacer(),
                        Ui.label(progress.completed() + "/" + progress.total(), "soft", "small")),
                Ui.label(texts.get("grammar.level." + level), "strong"),
                Charts.progress(progress.percent() / 100.0));
        Button card = new Button("", content);
        card.setAccessibleText(level.name() + " " + texts.get("grammar.level." + level) + ", "
                + texts.get("grammar.level.done", progress.completed(), progress.total()));
        card.getStyleClass().addAll("mode-card", "grammar-level");
        if (selected) {
            card.getStyleClass().add("selected");
        }
        card.setMaxWidth(Double.MAX_VALUE);
        card.setOnAction(event -> view.go().accept(new GrammarPlace.Map(Optional.of(level))));
        return card;
    }

    private Node lessons(GrammarView view, CoursePlan plan, CefrLevel level) {
        List<GrammarLesson> lessons = view.course().lessonsOf(level);
        Optional<String> next = plan.next().map(GrammarLesson::id);
        List<DoubleFunction<Node>> path = lessons.stream()
                .<DoubleFunction<Node>>map(lesson -> width -> cards.card(view, lesson, plan.of(lesson),
                        next.filter(lesson.id()::equals).isPresent(), width))
                .toList();
        return PageLayout.section(texts.get("grammar.map", level.name(), texts.get("grammar.level." + level),
                lessons.size()), lessonGrid(path));
    }

    /** Cards of one row start at the same line, even when one title needs a line more. */
    private static FlowPane lessonGrid(List<DoubleFunction<Node>> path) {
        FlowPane grid = PageLayout.grid(LESSON_WIDTH, path);
        grid.setRowValignment(VPos.TOP);
        return grid;
    }

    private Node review(GrammarView view, CoursePlan plan) {
        VBox list = PageLayout.section(texts.get("grammar.review"),
                Ui.paragraph(texts.get("grammar.review.text"), "soft", "small"));
        for (GrammarLesson lesson : plan.needingReview()) {
            LessonProgress progress = plan.of(lesson);
            list.getChildren().add(Ui.row(12, Ui.label(lesson.level().name(), "badge", "color-amber"),
                    Ui.grow(Ui.label(view.text(lesson.title()), "strong")),
                    Ui.label(texts.get("grammar.last.score", progress.lastCorrect(), progress.lastTotal()), "soft"),
                    Ui.secondary(texts.get("grammar.repeat"), Icon.ARROWS_CLOCKWISE,
                            () -> view.go().accept(new GrammarPlace.Lesson(lesson.id())))));
        }
        return list;
    }
}
