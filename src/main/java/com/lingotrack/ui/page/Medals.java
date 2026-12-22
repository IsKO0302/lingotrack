package com.lingotrack.ui.page;

import com.lingotrack.domain.Achievement;
import com.lingotrack.domain.AchievementMetric;
import com.lingotrack.service.AchievementProgress;
import com.lingotrack.service.AchievementService;
import com.lingotrack.service.ScreenIllustration;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Charts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.Ui;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleFunction;
import javafx.scene.Node;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Achievements as medals: earned ones are bright, the others show how much is left. */
@Component
public class Medals {

    private static final double SMALLEST_MEDAL = 250;
    private static final double PICTURE = 150;

    private final AchievementService achievements;
    private final Pictures pictures;
    private final Texts texts;

    Medals(AchievementService achievements, Pictures pictures, Texts texts) {
        this.achievements = achievements;
        this.pictures = pictures;
        this.texts = texts;
    }

    /** All medals with the number of earned ones. */
    Node all() {
        List<AchievementProgress> all = achievements.findAll();
        long earned = all.stream().filter(AchievementProgress::isEarned).count();
        HBox top = Ui.row(22);
        pictures.find(ScreenIllustration.ACHIEVEMENTS, PICTURE, PICTURE, 24).ifPresent(top.getChildren()::add);
        top.getChildren().add(Ui.grow(Ui.column(8,
                Ui.label(texts.get("medals.title"), "heading"),
                Ui.label(texts.get("medals.count", earned, all.size()), "number"),
                Ui.paragraph(texts.get("medals.intro"), "soft"))));
        List<DoubleFunction<Node>> medals = all.stream()
                .<DoubleFunction<Node>>map(medal -> width -> medal(medal, width))
                .toList();
        return Ui.card(22, top, PageLayout.grid(SMALLEST_MEDAL, medals));
    }

    /** The medal that needs the smallest step now. Empty when everything is earned. */
    Optional<Node> next() {
        return achievements.findAll().stream()
                .filter(medal -> !medal.isEarned())
                .max(Comparator.comparingDouble(AchievementProgress::share))
                .map(medal -> Ui.column(8, Ui.label(texts.get("medals.next"), "soft", "small"), row(medal)));
    }

    /** Medals earned in the round that has just ended. */
    public Optional<Node> newOnes() {
        List<Achievement> earned = achievements.collectNew();
        if (earned.isEmpty()) {
            return Optional.empty();
        }
        VBox card = Ui.card(14, Ui.label(texts.get("medals.new"), "heading"));
        earned.forEach(medal -> card.getChildren().add(Ui.row(14,
                Ui.roundIcon(Icon.MEDAL_FILL, "color-amber", 46),
                Ui.column(2, Ui.label(name(medal), "strong"), Ui.label(condition(medal), "soft", "small")))));
        return Optional.of(card);
    }

    private Node medal(AchievementProgress medal, double width) {
        VBox card = Ui.column(0, row(medal));
        card.getStyleClass().add("medal");
        if (medal.isEarned()) {
            card.getStyleClass().add("earned");
        }
        card.setPrefWidth(width);
        return card;
    }

    private Node row(AchievementProgress medal) {
        VBox words = Ui.column(4, Ui.paragraph(name(medal.achievement()), "strong"),
                Ui.paragraph(condition(medal.achievement()), "soft", "small"));
        if (!medal.isEarned()) {
            ProgressBar bar = Charts.progress(medal.share());
            Ui.hint(bar, texts.get("medals.progress", medal.value(), medal.achievement().threshold()));
            words.getChildren().add(Ui.row(10, Ui.grow(bar),
                    Ui.label(medal.value() + " / " + medal.achievement().threshold(), "soft", "small")));
        }
        Icon icon = medal.isEarned() ? Icon.MEDAL_FILL : iconOf(medal.achievement().metric());
        return Ui.row(14, Ui.roundIcon(icon, medal.isEarned() ? "color-amber" : "color-blue", 46), Ui.grow(words));
    }

    private String name(Achievement medal) {
        return texts.get("medal." + medal.code());
    }

    private String condition(Achievement medal) {
        return texts.get("medal.condition." + medal.metric(), medal.threshold());
    }

    private static Icon iconOf(AchievementMetric metric) {
        return switch (metric) {
            case WORDS -> Icon.BOOK_OPEN;
            case SESSIONS -> Icon.CHECK_CIRCLE;
            case REVIEWS -> Icon.ARROWS_CLOCKWISE;
            case STREAK -> Icon.FIRE;
            case MASTERED -> Icon.GRADUATION_CAP;
        };
    }
}
