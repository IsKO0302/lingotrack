package com.lingotrack.ui.page;

import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.LearningStatus;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.domain.WordCard;
import com.lingotrack.service.VocabularyService;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import java.time.Clock;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Everything that is known about one word as text. The vocabulary and the visual dictionary show it the same way. */
@Component
class WordFacts {

    private final VocabularyService vocabulary;
    private final StudyViews views;
    private final Clock clock;
    private final Texts texts;

    WordFacts(VocabularyService vocabulary, StudyViews views, Clock clock, Texts texts) {
        this.vocabulary = vocabulary;
        this.views = views;
        this.clock = clock;
        this.texts = texts;
    }

    /** From the word down to its place in the review plan. */
    VBox build(VocabularyEntry entry) {
        ItemDetails details = entry.item().details();
        VBox facts = Ui.column(12, Ui.paragraph(details.term(), "title"));
        if (!details.pronunciation().display().isEmpty()) {
            facts.getChildren().add(Ui.paragraph(details.pronunciation().display(), "soft"));
        }
        facts.getChildren().addAll(Ui.paragraph(details.translation(), "heading"), badges(entry));
        if (!details.example().sentence().isEmpty()) {
            facts.getChildren().add(Ui.column(3,
                    Ui.label(texts.get("word.example"), "field-label"),
                    Ui.paragraph(details.example().withoutMark()),
                    Ui.paragraph(details.example().translation(), "soft", "small")));
        }
        if (!details.notes().isEmpty()) {
            facts.getChildren().add(Ui.column(3, Ui.label(texts.get("word.notes"), "field-label"),
                    Ui.paragraph(details.notes())));
        }
        facts.getChildren().add(progress(entry.item()));
        return facts;
    }

    /** @param changed runs after the word has got or lost its star */
    Button star(LearningItem item, Runnable changed) {
        boolean favorite = item.details().favorite();
        Button star = Ui.iconButton(texts.get(favorite ? "word.unfavorite" : "word.favorite"),
                favorite ? Icon.STAR_FILL : Icon.STAR, () -> {
                    vocabulary.setFavorite(item.id(), !favorite);
                    changed.run();
                });
        if (favorite) {
            star.getStyleClass().add("favorite");
        }
        return star;
    }

    Node statusBadge(LearningItem item) {
        return Ui.label(texts.of(item.status()), "badge", colorOf(item.status()));
    }

    private Node badges(VocabularyEntry entry) {
        FlowPane badges = new FlowPane(6, 6, statusBadge(entry.item()));
        if (entry.category() != null) {
            badges.getChildren().add(views.badge(entry.category()));
        }
        if (entry.item() instanceof WordCard word && word.partOfSpeech() != null) {
            badges.getChildren().add(Ui.label(texts.of(word.partOfSpeech()), "badge", "color-blue"));
        }
        if (entry.item().details().level() != null) {
            badges.getChildren().add(Ui.label(entry.item().details().level().name(), "badge", "color-mint"));
        }
        return badges;
    }

    private static String colorOf(LearningStatus status) {
        return switch (status) {
            case NEW -> "color-violet";
            case LEARNING -> "color-blue";
            case MASTERED -> "color-mint";
            case ARCHIVED -> "color-amber";
        };
    }

    private Node progress(LearningItem item) {
        String next = item.review().isNew()
                ? texts.get("word.notStarted")
                : texts.get("word.nextReview", texts.until(item.review().dueAt(), clock.instant()));
        return Ui.row(12, views.boxScale(item), Ui.label(next, "soft", "small"));
    }
}
