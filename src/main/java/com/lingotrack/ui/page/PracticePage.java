package com.lingotrack.ui.page;

import com.lingotrack.domain.LearningTrack;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.SessionType;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.ScreenIllustration;
import com.lingotrack.service.StudySessionService;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.SectionPage;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.Ui;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.DoubleFunction;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Choosing a kind of quiz. A kind that has not enough words explains what is missing. */
@Component
class PracticePage implements SectionPage {

    private static final double SMALLEST_CARD = 215;
    private static final double CARD_HEIGHT = 152;

    private final LearningTrackService tracks;
    private final StudySessionService sessions;
    private final WordChooser chooser;
    private final Pictures pictures;
    private final Texts texts;

    PracticePage(LearningTrackService tracks, StudySessionService sessions, WordChooser chooser, Pictures pictures,
                 Texts texts) {
        this.tracks = tracks;
        this.sessions = sessions;
        this.chooser = chooser;
        this.pictures = pictures;
        this.texts = texts;
    }

    @Override
    public Section section() {
        return Section.PRACTICE;
    }

    @Override
    public Node build(Navigator navigator) {
        LearningTrack track = tracks.findActive().orElseThrow();
        Set<PracticeMode> available = sessions.findAvailableModes(track.id());
        List<PracticeMode> quizzes = Arrays.stream(PracticeMode.values())
                .filter(mode -> mode.sessionType() == SessionType.QUIZ)
                .sorted((one, other) -> Boolean.compare(other == PracticeMode.MIXED, one == PracticeMode.MIXED))
                .toList();
        ToggleGroup mode = new ToggleGroup();
        List<ToggleButton> cards = quizzes.stream().map(quiz -> card(mode, quiz, available.contains(quiz))).toList();
        cards.stream().filter(card -> !card.isDisabled()).findFirst().ifPresent(mode::selectToggle);
        FlowPane grid = PageLayout.grid(SMALLEST_CARD, cards.stream()
                .<DoubleFunction<Node>>map(card -> width -> {
                    card.setPrefWidth(width);
                    return card;
                })
                .toList());

        WordChooser.Choice words = chooser.build(track.id());
        Button start = Ui.primary(texts.get("practice.start"), Icon.PLAY_FILL, () -> navigator.startSession(
                (PracticeMode) mode.getSelectedToggle().getUserData(), words.read()));
        start.disableProperty().bind(mode.selectedToggleProperty().isNull());
        VBox setup = Ui.card(20);
        pictures.find(ScreenIllustration.PRACTICE, 336, 220, 18).ifPresent(setup.getChildren()::add);
        start.setMaxWidth(Double.MAX_VALUE);
        setup.getChildren().addAll(words.node(), start);
        setup.setMaxHeight(Region.USE_PREF_SIZE);
        setup.setMinWidth(380);
        setup.setMaxWidth(380);
        return PageLayout.page(
                PageLayout.header(texts.get("section.PRACTICE"), texts.get("practice.intro")),
                PageLayout.sideBySide(Ui.grow(grid), setup));
    }

    private ToggleButton card(ToggleGroup group, PracticeMode mode, boolean available) {
        VBox about = Ui.column(8,
                Ui.roundIcon(iconOf(mode), available ? "color-blue" : "color-amber", 40),
                Ui.label(texts.of(mode), "strong"),
                Ui.paragraph(texts.get(available ? "practice.about." + mode : "practice.unavailable"),
                        "soft", "small"));
        ToggleButton card = new ToggleButton("", about);
        card.getStyleClass().add("mode-card");
        card.setPrefHeight(CARD_HEIGHT);
        card.setUserData(mode);
        card.setToggleGroup(group);
        card.setDisable(!available);
        card.setAccessibleText(texts.of(mode));
        card.setOnAction(event -> card.setSelected(true));
        return card;
    }

    private static Icon iconOf(PracticeMode mode) {
        return switch (mode) {
            case CHOOSE_TRANSLATION -> Icon.LIST_CHECKS;
            case CHOOSE_WORD -> Icon.SWAP;
            case TYPE_TRANSLATION -> Icon.KEYBOARD;
            case FILL_BLANK -> Icon.TEXT_AA;
            case TRUE_FALSE -> Icon.QUESTION;
            case PICTURE_TO_WORD -> Icon.IMAGE;
            case WORD_TO_PICTURE -> Icon.EYE;
            case MIXED -> Icon.SHUFFLE;
            case FLASHCARDS, FLASHCARDS_REVERSED, PICTURE_CARDS, VISUAL_REVIEW -> Icon.CARDS;
        };
    }
}
