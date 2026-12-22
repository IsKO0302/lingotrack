package com.lingotrack.ui.page;

import com.lingotrack.grammar.CoursePlan;
import com.lingotrack.grammar.GrammarExample;
import com.lingotrack.grammar.GrammarLesson;
import com.lingotrack.grammar.GrammarMistake;
import com.lingotrack.grammar.GrammarTable;
import com.lingotrack.service.GrammarService;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** The theory of one lesson, from the goal to the summary, and the way to its practice. */
@Component
class GrammarLessonView {

    private final GrammarService grammar;
    private final Texts texts;

    GrammarLessonView(GrammarService grammar, Texts texts) {
        this.grammar = grammar;
        this.texts = texts;
    }

    Node build(GrammarView view, String lessonId) {
        GrammarLesson lesson = grammar.lesson(view.trackId(), lessonId);
        grammar.markOpened(view.trackId(), lessonId);
        CoursePlan plan = grammar.plan(view.trackId());
        VBox page = Ui.column(0, top(view, lesson));
        List<GrammarLesson> missing = plan.missingBase(lesson);
        if (!missing.isEmpty()) {
            page.getChildren().add(warning(view, missing));
        }
        page.getChildren().addAll(
                PageLayout.section(texts.get("grammar.lesson.explanation"), paragraphs(view.lines(lesson.explanation()))),
                pattern(view, lesson));
        lesson.table().ifPresent(table -> page.getChildren().add(table(view, table)));
        page.getChildren().addAll(examples(view, lesson.examples()), steps(view, lesson),
                mistakes(view, lesson.mistakes()), summary(view, lesson), bottom(view, lesson));
        return PageLayout.page(page.getChildren().toArray(Node[]::new));
    }

    private Node top(GrammarView view, GrammarLesson lesson) {
        int count = view.course().lessonsOf(lesson.level()).size();
        Button back = Ui.iconButton(texts.get("grammar.toMap"), Icon.CARET_LEFT,
                () -> view.go().accept(new GrammarPlace.Map(Optional.of(lesson.level()))));
        VBox words = Ui.column(6,
                Ui.label(texts.get("grammar.lesson.place", lesson.level().name(), lesson.number(), count),
                        "soft", "strong"),
                Ui.paragraph(view.text(lesson.title()), "title"),
                Ui.paragraph(view.text(lesson.goal()), "soft"));
        return Ui.row(14, back, Ui.grow(words));
    }

    private Node warning(GrammarView view, List<GrammarLesson> missing) {
        String names = missing.stream().map(lesson -> view.text(lesson.title())).collect(Collectors.joining(", "));
        VBox words = Ui.column(4, Ui.label(texts.get("grammar.missing.title"), "strong"),
                Ui.paragraph(texts.get("grammar.missing.text", names), "small"));
        HBox warning = Ui.row(14, Ui.roundIcon(Icon.WARNING_CIRCLE, "color-amber", 40), Ui.grow(words),
                Ui.secondary(texts.get("grammar.missing.open"), Icon.ARROW_RIGHT,
                        () -> view.go().accept(new GrammarPlace.Lesson(missing.getFirst().id()))));
        warning.getStyleClass().addAll("card", "grammar-warning");
        return warning;
    }

    private static Node[] paragraphs(List<String> lines) {
        return lines.stream().map(line -> Ui.paragraph(line, "grammar-theory")).toArray(Node[]::new);
    }

    private Node pattern(GrammarView view, GrammarLesson lesson) {
        VBox pattern = Ui.column(8, Ui.label(texts.get("grammar.lesson.pattern"), "soft", "strong"),
                Ui.paragraph(view.text(lesson.pattern()), "grammar-formula"));
        pattern.getStyleClass().add("grammar-pattern");
        return pattern;
    }

    private Node table(GrammarView view, GrammarTable table) {
        GridPane grid = new GridPane(0, 0);
        grid.getStyleClass().add("grammar-table");
        List<String> columns = view.lines(table.columns());
        for (int column = 0; column < columns.size(); column++) {
            grid.add(cell(columns.get(column), "head"), column, 0);
        }
        for (int row = 0; row < table.rows().size(); row++) {
            List<String> cells = table.rows().get(row).stream().map(view::text).toList();
            for (int column = 0; column < cells.size(); column++) {
                grid.add(cell(cells.get(column), row % 2 == 0 ? "even" : "odd"), column, row + 1);
            }
        }
        return PageLayout.section(texts.get("grammar.lesson.table"), grid);
    }

    private static Node cell(String text, String style) {
        VBox cell = Ui.column(0, Ui.paragraph(text, "small"));
        cell.getStyleClass().addAll("cell", style);
        cell.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(cell, Priority.ALWAYS);
        GridPane.setFillWidth(cell, true);
        return cell;
    }

    private Node examples(GrammarView view, List<GrammarExample> examples) {
        VBox list = PageLayout.section(texts.get("grammar.lesson.examples"));
        for (GrammarExample example : examples) {
            VBox one = Ui.column(2, Ui.paragraph(example.text(), "grammar-sentence"),
                    Ui.paragraph(view.text(example.translation()), "soft", "small"));
            one.getStyleClass().add("grammar-example");
            list.getChildren().add(one);
        }
        return list;
    }

    private Node steps(GrammarView view, GrammarLesson lesson) {
        VBox list = PageLayout.section(texts.get("grammar.lesson.steps"));
        List<String> steps = view.lines(lesson.steps());
        for (int i = 0; i < steps.size(); i++) {
            list.getChildren().add(Ui.row(12, Ui.label(String.valueOf(i + 1), "badge", "color-violet"),
                    Ui.grow(Ui.paragraph(steps.get(i), "grammar-theory"))));
        }
        return list;
    }

    private Node mistakes(GrammarView view, List<GrammarMistake> mistakes) {
        VBox list = PageLayout.section(texts.get("grammar.lesson.mistakes"));
        for (GrammarMistake mistake : mistakes) {
            VBox one = Ui.column(6,
                    Ui.row(10, Ui.styled(Icon.X_CIRCLE_FILL.view(18), "bad"), Ui.paragraph(mistake.wrong(), "grammar-wrong")),
                    Ui.row(10, Ui.styled(Icon.CHECK_CIRCLE_FILL.view(18), "good"),
                            Ui.paragraph(mistake.right(), "grammar-right")),
                    Ui.paragraph(view.text(mistake.why()), "soft", "small"));
            one.getStyleClass().add("grammar-mistake");
            list.getChildren().add(one);
        }
        return list;
    }

    private Node summary(GrammarView view, GrammarLesson lesson) {
        VBox summary = PageLayout.section(texts.get("grammar.lesson.summary"),
                Ui.paragraph(view.text(lesson.summary()), "grammar-theory"));
        summary.getStyleClass().add("grammar-summary");
        return summary;
    }

    private Node bottom(GrammarView view, GrammarLesson lesson) {
        String key = grammar.openAttempt(view.trackId(), lesson.id()).isPresent()
                ? "grammar.practice.continue" : "grammar.practice.start";
        Button practise = Ui.primary(texts.get(key, lesson.exercises().size()), Icon.PENCIL_SIMPLE,
                () -> view.go().accept(new GrammarPlace.Practice(lesson.id())));
        practise.setDefaultButton(true);
        HBox bottom = Ui.row(10, practise, Ui.spacer());
        view.course().before(lesson).ifPresent(before -> bottom.getChildren().add(Ui.quiet(
                texts.get("grammar.previous"), Icon.CARET_LEFT,
                () -> view.go().accept(new GrammarPlace.Lesson(before.id())))));
        view.course().after(lesson).ifPresent(after -> bottom.getChildren().add(Ui.quiet(
                texts.get("grammar.following"), Icon.CARET_RIGHT,
                () -> view.go().accept(new GrammarPlace.Lesson(after.id())))));
        return bottom;
    }
}
