package com.lingotrack.ui.page;

import com.lingotrack.domain.LearningTrack;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.ScreenIllustration;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.SectionPage;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.Ui;
import javafx.scene.Node;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Choosing the words and the side to show before a round of flashcards. */
@Component
class FlashcardsPage implements SectionPage {

    private final LearningTrackService tracks;
    private final WordChooser chooser;
    private final Pictures pictures;
    private final Texts texts;

    FlashcardsPage(LearningTrackService tracks, WordChooser chooser, Pictures pictures, Texts texts) {
        this.tracks = tracks;
        this.chooser = chooser;
        this.pictures = pictures;
        this.texts = texts;
    }

    @Override
    public Section section() {
        return Section.FLASHCARDS;
    }

    @Override
    public Node build(Navigator navigator) {
        LearningTrack track = tracks.findActive().orElseThrow();
        ToggleGroup side = new ToggleGroup();
        HBox sides = Ui.row(8,
                WordChooser.chip(side, PracticeMode.FLASHCARDS, language(track.details().languages().target()), true),
                WordChooser.chip(side, PracticeMode.FLASHCARDS_REVERSED,
                        language(track.details().languages().source()), false),
                WordChooser.chip(side, PracticeMode.PICTURE_CARDS, texts.get("flashcards.sidePicture"), false));
        WordChooser.Choice words = chooser.build(track.id());
        VBox setup = Ui.card(20,
                Ui.field(texts.get("flashcards.side"), sides),
                words.node(),
                Ui.primary(texts.get("flashcards.start"), Icon.PLAY_FILL, () -> navigator.startSession(
                        (PracticeMode) side.getSelectedToggle().getUserData(), words.read())));
        VBox hint = Ui.column(16);
        pictures.find(ScreenIllustration.FLASHCARDS, 460, 345, 24).ifPresent(hint.getChildren()::add);
        hint.getChildren().add(Ui.paragraph(texts.get("flashcards.hint"), "soft"));
        hint.setMaxWidth(460);
        hint.setMinWidth(460);
        return PageLayout.page(
                PageLayout.header(texts.get("section.FLASHCARDS"), texts.get("flashcards.intro")),
                PageLayout.sideBySide(Ui.grow(setup), hint));
    }

    private String language(String code) {
        return texts.get("flashcards.sideOf", texts.language(code));
    }
}
